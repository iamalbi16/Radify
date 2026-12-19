package com.dd3boh.outertune.sources

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.ByteString.Companion.decodeBase64
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.Normalizer
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** Data-only provider. The address may contain a private path, so never put it in logs or the UI. */
internal data class Provider(val address: String, val name: String, val enabled: Boolean = true,
                             val quality: String = "") {
    val host get() = address.toHttpUrlOrNull()?.host.orEmpty()
    override fun toString() = "Provider($host)"
}
internal data class Plan(val providers: List<Provider> = emptyList(), val wifi: Boolean = true,
                         val mobile: Boolean = false, val direct: Boolean = true) {
    fun active(metered: Boolean) = if (direct && (if (metered) mobile else wifi))
        providers.filter { it.enabled } else emptyList()

    fun encode(): String {
        val items = JSONArray()
        providers.forEach {
            items.put(JSONObject().put("url",it.address).put("name",it.name)
                .put("enabled",it.enabled).put("quality",it.quality))
        }
        return JSONObject().put("servers",items).put("wifi",wifi).put("mobile",mobile)
            .put("direct",direct).toString()
    }

    companion object {
        const val LIMIT = 6
        fun decode(value: String): Plan {
            val doc = JSONObject(value)
            val list = doc.getJSONArray("servers")
            val providers = (0 until minOf(list.length(), LIMIT)).map { i ->
                val o = list.getJSONObject(i)
                Provider(AddonWire.address(o.getString("url")), o.getString("name").take(60),
                    o.optBoolean("enabled",false), o.optString("quality",""))
            }.distinctBy { it.address }
            return Plan(providers,doc.optBoolean("wifi",true),doc.optBoolean("mobile",false),
                doc.optBoolean("direct",true))
        }
    }
}

internal data class RequestSong(val title: String, val artist: String, val seconds: Int, val album: String?)
internal data class ManifestInfo(val name: String, val params: Map<String,String>, val choices: Map<String,String>) {
    fun quality(picked: String): String {
        if (picked in choices) return picked
        val order = listOf("lossless", "flac", "hires", "hifi", "24bit", "16bit")
        for (word in order) choices.entries.firstOrNull {
            (it.key + " " + it.value).lowercase().replace(Regex("[^a-z0-9]"),"").contains(word)
        }?.let { return it.key }
        return choices.keys.firstOrNull() ?: "LOSSLESS"
    }
}

internal class SourceProblem(val hint: String): IOException(hint)
internal data class FlacInfo(val sampleRate: Int, val bits: Int, val samples: Long) {
    val label get() = "FLAC · $bits-bit · " + (sampleRate / 1000.0).toString().removeSuffix(".0") + " kHz"
}
internal class OpenAudio(val url: HttpUrl, val response: Response, val info: FlacInfo, val total: Long)

/** Keep all addon traffic separate from signed-in YouTube requests and the normal song cache. */
internal class AddonWire(private val transport: OkHttpClient = OkHttpClient.Builder()
    .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
    .connectTimeout(4,TimeUnit.SECONDS).readTimeout(7,TimeUnit.SECONDS).build()) {

    private val documents = transport.newBuilder().callTimeout(6,TimeUnit.SECONDS).build()
    private val cached = object: LinkedHashMap<String,Pair<Long, ManifestInfo>>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String,Pair<Long, ManifestInfo>>?) =
            size > Plan.LIMIT
    }
    // Limit discovery and the FLAC header only. A playing stream has no total time limit.
    private fun guard(call: okhttp3.Call, deadline: Long?): okio.AsyncTimeout? {
        if (deadline == null) return null
        if (deadline - System.nanoTime() <= 0) throw java.net.SocketTimeoutException()
        return object : okio.AsyncTimeout() {
            override fun timedOut() = call.cancel()
        }.apply { deadlineNanoTime(deadline); enter() }
    }

    private fun document(url: HttpUrl, deadline: Long?): JSONObject {
        val request = Request.Builder().url(url).header("Accept","application/json")
            .header("User-Agent","Radify/0.14.0").build()
        val call = documents.newCall(request)
        val timer = guard(call, deadline)
        try {
            call.execute().use { r ->
                if (r.code == 401 || r.code == 403) throw SourceProblem("Access denied. Check your server link or token.")
                if (!r.isSuccessful) throw SourceProblem("The server returned HTTP " + r.code + ". Check the add-on link.")
                val bytes = r.peekBody(524289L).bytes()
                if (bytes.size > 524288) throw SourceProblem("The server response is too large.")
                return JSONObject(String(bytes, Charsets.UTF_8))
            }
        } finally {
            if (timer?.exit() == true) throw java.net.SocketTimeoutException()
        }
    }

    @JvmOverloads fun manifest(address: String, refresh: Boolean, deadline: Long? = null): ManifestInfo {
        if (!refresh) synchronized(cached) {
            cached[address]?.let { if (System.nanoTime()-it.first < 600_000_000_000L) return it.second }
        }
        val base = https(address)
        val json = document(base.newBuilder().addPathSegment("manifest.json").build(), deadline)
        val id = json.text("id")
        if (id.isBlank()) throw SourceProblem("No add-on ID in manifest.json.")
        if (json.flag("bitchordAuth")) throw SourceProblem("This server requires the official BitChord app.")
        if (json.flag("checkValidLossless")) throw SourceProblem("This server requires audio output verification that Radify cannot provide.")
        val resources = json.optJSONArray("resources") ?: JSONArray()
        if (resources.length() > 0 && (0 until resources.length()).none { resources.optString(it).equals("search",true) })
            throw SourceProblem("This add-on does not offer music search.")
        val params = linkedMapOf<String,String>()
        val choices = linkedMapOf<String,String>()
        json.optJSONArray("settings").each(32) { item ->
            val key = item.text("key")
            if (!key.matches(Regex("[A-Za-z0-9_-]{1,48}")) || key in listOf("q","title","artist")) return@each
            val value = item.text("default")
            if (value.isNotBlank() && value.length <= 160) params[key] = value
            if (key == "quality") item.optJSONArray("options").each(24) { opt ->
                val v = opt.text("value")
                if (v.isNotBlank() && v.length <= 80) choices[v] = opt.text("label").ifBlank { v }.take(64)
            }
        }
        val name = json.text("name").ifBlank { base.host }.replace(Regex("[\\p{C}]"),"").take(60)
        val info = ManifestInfo(name,params,choices)
        synchronized(cached) { cached[address] = System.nanoTime() to info }
        return info
    }

    fun forget(address: String) { synchronized(cached) { cached.remove(address) } }

    @JvmOverloads fun find(provider: Provider, song: RequestSong, deadline: Long? = null): OpenAudio? {
        if (song.title.isBlank() || song.artist.isBlank()) return null
        val base = https(provider.address)
        val spec = manifest(provider.address, false, deadline)
        val settings = spec.params + ("quality" to spec.quality(provider.quality))
        fun endpoint(vararg parts: String) = base.newBuilder().apply {
            parts.forEach { addPathSegment(it) }
            settings.forEach { (key,value) -> addQueryParameter(key,value) }
        }
        val search = endpoint("search").addQueryParameter("q",song.title+" "+song.artist)
            .addQueryParameter("title",song.title).addQueryParameter("artist",song.artist).build()
        val rows = document(search, deadline).optJSONArray("tracks") ?: return null
        val chosen = match(song,rows) ?: return null
        val id = chosen.text("id")
        val direct = chosen.text("streamURL")
        val result = if (id.isBlank() || id == "." || id == ".." || id.length > 512) null else try {
            document(endpoint("stream",id).build(), deadline)
        } catch (e: Exception) {
            if (direct.isEmpty()) throw e
            null
        }
        if (result != null && (result.flag("encrypted") || result.text("error").isNotEmpty())) return null
        val target = result?.text("url").orEmpty().ifBlank { direct }
        if (target.isBlank()) return null
        val url = base.resolve(target) ?: return null
        return open(https(url.toString()),0L,null,song.seconds,deadline)
    }

    /** GET once. Inspect the prefix without consuming it, then give that same response to Media3. */
    @JvmOverloads fun open(start: HttpUrl, position: Long, original: FlacInfo?, seconds: Int, deadline: Long? = null, resume: Boolean = false): OpenAudio {
        var url = start
        repeat(4) {
            val request = Request.Builder().url(url).header("Accept-Encoding","identity")
                .header("User-Agent","Radify/0.14.0").apply {
                    if (position > 0) header("Range","bytes=$position-")
                }.build()
            val call = transport.newCall(request)
            val timer = guard(call, deadline)
            val r = try { call.execute() } catch (e: Throwable) {
                if (timer?.exit() == true) throw java.net.SocketTimeoutException()
                throw e
            }
            var accepted = false
            try {
                if (r.isRedirect) {
                    val location = r.header("Location") ?: throw IOException()
                    url = https(url.resolve(location)?.toString().orEmpty())
                } else {
                    if (resume && r.code != 206) throw IOException()
                    if (r.code != 200 && r.code != 206) throw IOException()
                    if (r.code == 206 && r.header("Content-Range")?.startsWith("bytes $position-") != true) throw IOException()
                    val info = if (position == 0L || r.code == 200) {
                        val current = flac(r.peekBody(44).bytes()) ?: throw SourceProblem("No native FLAC stream.")
                        if (original != null && original != current) throw IOException()
                        if (seconds > 0 && current.samples > 0 && abs(current.samples.toDouble()/current.sampleRate - seconds) > 6) throw IOException()
                        current
                    } else original ?: throw IOException()
                    if (position > 0 && r.code == 200) r.body.source().skip(position)
                    val length = r.body.contentLength()
                    val total = if (length < 0) -1L else length + if (r.code==206) position else 0L
                    accepted = true
                    return OpenAudio(url,r,info,total)
                }
            } finally {
                val expired = timer?.exit() == true
                if (!accepted || expired) r.close()
                if (expired) throw java.net.SocketTimeoutException()
            }
        }
        throw IOException()
    }

    companion object {
        private fun https(value: String): HttpUrl {
            val url = value.toHttpUrlOrNull()
            if (url == null || !url.isHttps || url.username.isNotEmpty() || url.password.isNotEmpty() || url.fragment != null)
                throw SourceProblem("Use an HTTPS link without a username, password or fragment.")
            return url
        }
        fun address(raw: String): String {
            if (raw.length !in 1..4096) throw SourceProblem("Enter an add-on address.")
            var value = raw.trim()
            if (value.startsWith("bitchord",true) && "://" in value) {
                value = value.substringAfter("://").substringAfterLast('#')
                if ('?' in value) value = value.substringAfter('=')
            }
            if ("://" !in value && !value.startsWith("{")) value = value.decodeBase64()?.utf8()?.trim() ?: value
            if (value.startsWith("{")) {
                val wrapper = JSONObject(value)
                value = wrapper.text("url").ifBlank { wrapper.text("baseUrl") }
            }
            val url = https(value)
            if (url.query != null) throw SourceProblem("Use a base link or manifest.json. Put a private token in the path.")
            return url.toString().trimEnd('/').removeSuffix("/manifest.json").trimEnd('/')
        }
        private fun JSONObject.text(key: String) = if (isNull(key)) "" else optString(key,"").trim()
        private fun JSONObject.flag(key: String) = text(key).lowercase() !in listOf("","no","false","none","0")
        private inline fun JSONArray?.each(limit: Int, f: (JSONObject) -> Unit) {
            if (this != null) for (i in 0 until minOf(length(),limit)) optJSONObject(i)?.let(f)
        }
        private fun normalized(text: String) = Normalizer.normalize(text.take(512), Normalizer.Form.NFKC)
            .lowercase().replace(Regex("[^\\p{L}\\p{N}\\p{M}]+")," ").trim()

        fun match(song: RequestSong, tracks: JSONArray): JSONObject? {
            val name = normalized(song.title)
            val artist = normalized(song.artist)
            if (name.isBlank() || artist.isBlank()) return null
            var best: JSONObject? = null
            var distance = Int.MAX_VALUE
            tracks.each(48) { row ->
                if (normalized(row.text("title")) != name) return@each
                val credit = row.text("artist")
                if (normalized(credit) != artist && credit.split(',', '&',';').none { normalized(it) == artist }) return@each
                val length = row.optDouble("duration",0.0)
                val diff = if (length > 0 && song.seconds > 0) abs(length - song.seconds).toInt() else 6
                if (diff > 6) return@each
                val rank = diff + if (song.album != null && normalized(song.album) == normalized(row.text("album"))) 0 else 3
                if (rank < distance) { distance = rank; best = row }
            }
            return best
        }

        fun flac(b: ByteArray): FlacInfo? {
            if (b.size < 44 || String(b,0,4,Charsets.US_ASCII) != "fLaC") return null
            fun n(i:Int) = b[i].toInt() and 255
            if (n(4) and 127 != 0 || n(5)+n(6)!=0 || n(7)!=34) return null
            val rate = (n(18) shl 12) or (n(19) shl 4) or (n(20) shr 4)
            val bits = (((n(20) and 1) shl 4) or (n(21) shr 4)) + 1
            if (rate !in 8000..384000 || bits !in 8..32 || (n(8) shl 8) + n(9) < 16) return null
            var count = (n(21) and 15).toLong()
            for (i in 22..25) count = (count shl 8) or n(i).toLong()
            return FlacInfo(rate,bits,count)
        }
    }
}
