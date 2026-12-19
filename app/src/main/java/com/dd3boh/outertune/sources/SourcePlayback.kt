package com.dd3boh.outertune.sources

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.EOFException
import java.io.File
import java.io.IOException
import kotlin.math.min

/** The private server paths stay out of preference exports, device backups and log messages. */
internal object SourceStore {
    val wire by lazy { AddonWire() }
    private var current: Plan? = null
    val lastResult = MutableStateFlow("")
    private fun file(ctx: Context) = AtomicFile(File(ctx.noBackupFilesDir, "radify-sources-v1.json"))

    @Synchronized fun read(ctx: Context): Plan {
        current?.let { return it }
        val file = file(ctx)
        val plan = try {
            Plan.decode(file.readFully().toString(Charsets.UTF_8))
        } catch (_: java.io.FileNotFoundException) { Plan() }
        current = plan
        return plan
    }

    @Synchronized fun save(ctx: Context, plan: Plan) {
        val storage = file(ctx)
        val stream = storage.startWrite()
        try {
            stream.write(plan.encode().toByteArray(Charsets.UTF_8))
            storage.finishWrite(stream)
        } catch (e: Exception) {
            storage.failWrite(stream)
            throw e
        }
        current?.providers?.filter { old -> plan.providers.none { it.address==old.address } }
            ?.forEach { wire.forget(it.address) }
        quiet.clear()
        current = plan
        lastResult.value = ""
    }

    private val quiet = java.util.concurrent.ConcurrentHashMap<String,Long>()
    private val labels = linkedMapOf<String,String>()
    @Synchronized fun label(id: String) = labels[id]
    @Synchronized fun remember(id: String, value: String) {
        labels.remove(id)
        labels[id] = value
        if (labels.size > 32) labels.remove(labels.keys.first())
    }
    @JvmOverloads
    fun first(plan: List<Provider>, song: RequestSong, mediaId: String = ""): OpenAudio? {
        val deadline = System.nanoTime() + 5_000_000_000L
        var reason = "No matching FLAC recording"
        for (provider in plan) {
            if (Thread.currentThread().isInterrupted || deadline - System.nanoTime() <= 0) break
            if ((quiet[provider.address] ?: Long.MIN_VALUE) > System.nanoTime()) continue
            val audio = try {
                wire.find(provider, song, min(deadline, System.nanoTime() + 3_000_000_000L))
            } catch (_: java.net.SocketTimeoutException) {
                quiet[provider.address] = System.nanoTime() + 45_000_000_000L
                reason = "Server timed out"
                null
            } catch (_: java.net.UnknownHostException) {
                quiet[provider.address] = System.nanoTime() + 45_000_000_000L
                reason = "Server unavailable"
                null
            } catch (_: Exception) {
                reason = "No playable FLAC response"
                null
            }
            if (audio != null) {
                lastResult.value = provider.name + " · " + audio.info.label
                if (mediaId.isNotBlank()) remember(mediaId, provider.name + " · " + audio.info.label)
                return audio
            }
        }
        lastResult.value = "$reason. Using the standard player."
        return null
    }
}

/**
 * One decision per progressive media period. Never mix bytes from two encodings on retry or seek.
 * The original resolver and its cache only ever receive ordinary playback requests.
 */
@OptIn(UnstableApi::class)
internal class SourcePlayback(private val ordinary: DataSource, private val choose: (String) -> OpenAudio?) :
    BaseDataSource(true) {
    private var key: String? = null
    private var choice: OpenAudio? = null
    private var response: OpenAudio? = null
    private var fallback = false
    private var left = -1L
    private var cursor = 0L
    private var recovered = false

    override fun open(spec: DataSpec): Long {
        val id = spec.key
        if (id != key) {
            key = id
            choice = null
            fallback = false
        }
        if (!fallback && choice == null && id != null && spec.position == 0L) {
            choice = try { choose(id) } catch (_: Exception) { null }
        }
        val selected = choice
        if (selected == null) {
            fallback = true
            return ordinary.open(spec)
        }
        transferInitializing(spec)
        val audio = try {
            if (selected.response === consumed) {
                SourceStore.wire.open(selected.url,spec.position,selected.info,0)
            } else selected
        } catch (_: Exception) { throw IOException("The FLAC source could not resume.") }
        consumed = audio.response
        choice = audio
        response = audio
        left = when {
            audio.total < 0 -> spec.length
            spec.length < 0 -> (audio.total - spec.position).coerceAtLeast(0L)
            else -> min(spec.length,(audio.total - spec.position).coerceAtLeast(0L))
        }
        cursor = spec.position
        recovered = false
        transferStarted(spec)
        return left
    }

    private var consumed: okhttp3.Response? = null

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (fallback) return ordinary.read(buffer,offset,length)
        if (length == 0) return 0
        if (left == 0L) return -1
        val audio = response ?: throw IOException("No open source.")
        val count = if (left < 0) length else min(left,length.toLong()).toInt()
        val read = try {
            audio.response.body.byteStream().read(buffer,offset,count).also {
                if (it < 0 && left > 0) throw EOFException()
            }
        } catch (_: IOException) {
            // Continue only the same representation, once, without mixing codecs or repeating bytes.
            if (recovered || cursor <= 0 || audio.total < 0 || Thread.currentThread().isInterrupted)
                throw IOException("The FLAC stream was interrupted.")
            recovered = true
            audio.response.close()
            val next = try {
                SourceStore.wire.open(audio.url, cursor, audio.info, 0, System.nanoTime() + 3_000_000_000L, true)
            } catch (_: Exception) { throw IOException("The FLAC source could not resume.") }
            val tag = audio.response.header("ETag")
            if (next.total != audio.total || next.url != audio.url ||
                (tag != null && next.response.header("ETag") != tag)) {
                next.response.close()
                throw IOException("The FLAC recording changed.")
            }
            response = next
            choice = next
            consumed = next.response
            return read(buffer, offset, length)
        }
        if (read > 0) {
            cursor += read
            if (left >= 0) left -= read
            bytesTransferred(read)
        }
        return read
    }

    // Use a stable non-secret identifier in media events and error reports.
    override fun getUri(): Uri? = if (fallback) ordinary.uri else response?.let { Uri.parse("radify:///track.flac") }
    override fun getResponseHeaders(): Map<String,List<String>> =
        if (fallback) ordinary.responseHeaders else mapOf("Content-Type" to listOf("audio/flac"))

    override fun close() {
        if (fallback) { ordinary.close(); return }
        val audio = response ?: return
        response = null
        try { audio.response.close() } finally { transferEnded() }
    }
}
