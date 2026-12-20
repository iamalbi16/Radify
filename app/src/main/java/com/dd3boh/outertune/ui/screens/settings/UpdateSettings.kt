package com.dd3boh.outertune.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import java.security.MessageDigest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dd3boh.outertune.BuildConfig
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.RadifyRepoKey
import com.dd3boh.outertune.ui.component.ColumnWithContentPadding
import com.dd3boh.outertune.ui.component.FloatingTopBar
import com.dd3boh.outertune.utils.rememberPreference
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import org.json.JSONObject

private const val OFFICIAL_REPO = "iamalbi16/Radify"
private const val MAX_APK = 512L * 1024 * 1024
private const val APK_TYPE = "application/vnd.android.package-archive"
private data class Release(val version: String, val url: String, val digest: String, val size: Long)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(navController: NavController, scrollBehavior: TopAppBarScrollBehavior) {
    val ctx = LocalContext.current
    val handler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var saved by rememberPreference(RadifyRepoKey, "")
    var source by rememberSaveable { mutableStateOf(saved.ifBlank { OFFICIAL_REPO }) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var offer by remember { mutableStateOf<Release?>(null) }
    var ready by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableIntStateOf(0) }

    fun runCheck(check: () -> Pair<String, Release?>) {
        if (busy) return
        busy = true
        offer = null
        ready = null
        result = "Checking…"
        scope.launch {
            try {
                val (message, release) = withContext(Dispatchers.IO) { check() }
                result = message
                offer = release
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                result = "Could not complete the check. Check your connection or APK and try again."
            } finally { busy = false }
        }
    }
    fun install(file: File) {
        try {
            if (!file.isFile) {
                ready = null
                result = "The cached APK expired. Download it again."
                return
            }
            if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
                result = "Allow installs from Radify in Android settings, then return and tap Install update."
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)))
                return
            }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".FileProvider", file)
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (_: Exception) {
            result = "Android could not open the installer. You can use the GitHub release page."
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCheck { checkArchive(ctx, uri) to null }
    }
    ColumnWithContentPadding(modifier = Modifier.fillMaxHeight(), columnModifier = Modifier.padding(horizontal = 20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(12.dp))
            Icon(Icons.Rounded.Update, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Radify Compact", style = MaterialTheme.typography.headlineMedium)
            Text("Installed version " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")")
            Text("GitHub · $source")
            Button(modifier = Modifier.fillMaxWidth().settingRow(R.string.check_for_update),
                enabled = !busy && validRepository(source), onClick = {
                    val repo = source
                    saved = repo
                    runCheck { checkRepository(repo) }
                }) { Text("Check for updates") }
            if (result.isNotEmpty()) Text(result, color = MaterialTheme.colorScheme.primary)
            offer?.let { release ->
                if (busy) {
                    LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("$progress%")
                } else {
                    val file = ready
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        if (file != null) install(file) else {
                            busy = true
                            progress = 0
                            result = "Downloading Radify " + release.version
                            scope.launch {
                                try {
                                    ready = withContext(Dispatchers.IO) {
                                        downloadUpdate(ctx, release) { percent ->
                                            withContext(Dispatchers.Main) { progress = percent }
                                        }
                                    }
                                    result = "Verified download, package, version and signing certificate. Confirm installation in Android."
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    result = "Download or verification failed. Nothing was installed. Check for updates again."
                                } finally { busy = false }
                            }
                        }
                    }) { Text(if (file == null) "Download update" else "Install update") }
                }
            }
            TextButton(enabled = !busy && validRepository(source), onClick = {
                runCatching { handler.openUri("https://github.com/$source/releases/latest") }
                    .onFailure { result = "Could not open the release page." }
            }) { Text("View release on GitHub") }
            HorizontalDivider()
            Text("Check a local APK or choose a different release source. GitHub checks run only when requested.")
            FilledTonalButton(enabled = !busy, onClick = {
                picker.launch(arrayOf(APK_TYPE, "application/octet-stream"))
            }) { Text("Check an APK") }
            TextButton(enabled = !busy, onClick = { custom = !custom }) {
                Text(if (custom) "Hide source settings" else "Change source")
            }
            if (custom) {
                OutlinedTextField(source, {
                    source = it.trim().removePrefix("https://github.com/").trimEnd('/').take(150)
                    offer = null
                    ready = null
                    result = ""
                }, label = { Text("Owner/repository") }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                TextButton(enabled = !busy, onClick = {
                    saved = OFFICIAL_REPO
                    source = OFFICIAL_REPO
                    offer = null
                    ready = null
                    result = ""
                    custom = false
                }) { Text("Use official Radify releases") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    FloatingTopBar(title = stringResource(R.string.check_for_update), navController = navController)
}

internal fun validRepository(value: String) =
    Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_-][A-Za-z0-9_.-]{0,99}").matches(value)

internal fun releaseNumber(tag: String): List<Int>? {
    val parts = tag.removePrefix("v").removePrefix("Radify-").removeSuffix("-Compact").split('.')
    if (parts.size != 3) return null
    return parts.map { piece ->
        if (piece.isEmpty() || !piece.all { it in '0'..'9' }) return null
        piece.toIntOrNull() ?: return null
    }
}

private fun checkRepository(repo: String): Pair<String, Release?> {
    require(validRepository(repo))
    val conn = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
    val json = try {
        conn.useCaches = false
        conn.connectTimeout = 10000
        conn.readTimeout = 12000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "Radify-Compact")
        if (conn.responseCode != 200) return "No public release found or GitHub unavailable (HTTP ${conn.responseCode})." to null
        JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    } finally { conn.disconnect() }
    if (json.optBoolean("draft") || json.optBoolean("prerelease")) return "No stable release found." to null
    val tag = json.getString("tag_name")
    val remote = releaseNumber(tag) ?: return "Unsupported release tag. Expected v1.2.3." to null
    val installed = releaseNumber(BuildConfig.VERSION_NAME) ?: return "Unknown installed version." to null
    val newer = remote.indices.firstOrNull { remote[it] != installed[it] }?.let { remote[it] > installed[it] } == true
    if (!newer) return "No newer version in $repo. Latest release: $tag." to null
    val version = remote.joinToString(".")
    val name = "Radify-$version-Compact.apk"
    val files = json.optJSONArray("assets")
    val asset = (0 until (files?.length() ?: 0)).mapNotNull { files?.optJSONObject(it) }
        .singleOrNull { it.optString("name") == name && it.optString("state") == "uploaded" }
        ?: return "No Radify Compact APK attached to that release." to null
    val digest = asset.optString("digest")
    val size = asset.optLong("size")
    if (!Regex("sha256:[0-9a-f]{64}").matches(digest) || size !in 1..MAX_APK)
        return "Release verification data unavailable. Check the release page." to null
    val url = "https://github.com/$repo/releases/download/$tag/$name"
    return "New release $tag available." to Release(version, url, digest, size)
}

private suspend fun downloadUpdate(ctx: Context, release: Release, onProgress: suspend (Int) -> Unit): File {
    val dir = File(ctx.cacheDir, "radify-updates").apply { mkdirs() }
    val file = File(dir, release.digest.removePrefix("sha256:") + ".apk")
    if (file.isFile && file.length() == release.size) {
        val cached = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val bytes = ByteArray(65536)
            while (true) {
                val n = input.read(bytes)
                if (n < 0) break
                cached.update(bytes, 0, n)
            }
        }
        if (cached.digest().joinToString("", "sha256:") { "%02x".format(it) } == release.digest &&
            verifyArchive(ctx, file, release.version).second) return file
    }
    val tmp = File.createTempFile("download-", ".apk", dir)
    try {
        val conn = URL(release.url).openConnection() as HttpURLConnection
        val sha = MessageDigest.getInstance("SHA-256")
        var count = 0L
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Accept-Encoding", "identity")
            conn.setRequestProperty("User-Agent", "Radify-Compact")
            check(conn.responseCode == 200 && conn.url.protocol == "https")
            conn.inputStream.use { input ->
                tmp.outputStream().use { output ->
                    val buffer = ByteArray(65536)
                    var last = -1
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        count += n
                        check(count <= release.size)
                        sha.update(buffer, 0, n)
                        output.write(buffer, 0, n)
                        val percent = (count * 100 / release.size).toInt()
                        if (percent != last) { onProgress(percent); last = percent }
                    }
                }
            }
        } finally { conn.disconnect() }
        check(count == release.size && sha.digest().joinToString("", "sha256:") { "%02x".format(it) } == release.digest)
        check(verifyArchive(ctx, tmp, release.version).second)
        check(tmp.renameTo(file))
        dir.listFiles()?.filter { it != file && it.name.matches(Regex("[0-9a-f]{64}[.]apk")) }?.forEach { it.delete() }
        return file
    } finally { tmp.delete() }
}

@Suppress("DEPRECATION")
private fun checkArchive(ctx: Context, uri: Uri): String {
    if (uri.scheme != "content") return "Choose an APK from the file picker."
    val file = File.createTempFile("radify-check-", ".apk", ctx.cacheDir)
    try {
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(65536)
                var size = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    size += n
                    if (size > 512L * 1024 * 1024) return "File too large. Choose a Radify Compact APK."
                    output.write(buffer, 0, n)
                }
            }
        } ?: return "Could not read this file."
        return verifyArchive(ctx, file, null).first
    } finally { file.delete() }
}

@Suppress("DEPRECATION")
private fun verifyArchive(ctx: Context, file: File, version: String?): Pair<String, Boolean> {
    val pm = ctx.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val apk = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return "This is not a readable signed APK." to false
    if (apk.packageName != ctx.packageName) return "Different app. Choose a Radify Compact APK." to false
    if (version != null && apk.versionName != version) return "Unexpected version." to false
    val local = pm.getPackageInfo(ctx.packageName, flags)
    fun signatures(info: android.content.pm.PackageInfo) =
        if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners?.toSet()
        else info.signatures?.toSet()
    val keys = signatures(apk)
    if (keys.isNullOrEmpty() || keys != signatures(local)) return "Signing certificate mismatch. Do not install this APK." to false
    val code = if (Build.VERSION.SDK_INT >= 28) apk.longVersionCode else apk.versionCode.toLong()
    val message = when {
        code > BuildConfig.VERSION_CODE -> "Newer Radify build ($code). Package and signing certificate match."
        code == BuildConfig.VERSION_CODE.toLong() -> "This build is already installed."
        else -> "This APK is older than the installed version."
    }
    return message to (code > BuildConfig.VERSION_CODE)
}
