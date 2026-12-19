package com.dd3boh.outertune.ui.screens.settings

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(navController: NavController, scrollBehavior: TopAppBarScrollBehavior) {
    val ctx = LocalContext.current
    val handler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var saved by rememberPreference(RadifyRepoKey, "")
    var source by rememberSaveable { mutableStateOf(saved) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }

    fun runCheck(check: () -> Pair<String,String>) {
        if (busy) return
        busy = true
        link = ""
        result = "Checking…"
        scope.launch {
            try {
                val (message, url) = withContext(Dispatchers.IO) { check() }
                result = message
                link = url
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                result = "Could not complete the check. Verify the file or repository and retry."
            } finally {
                busy = false
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCheck { checkArchive(ctx, uri) to "" }
    }
    ColumnWithContentPadding(modifier = Modifier.fillMaxHeight(), columnModifier = Modifier.padding(horizontal = 20.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(12.dp))
            Icon(Icons.Rounded.Update, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Radify Compact", style = MaterialTheme.typography.headlineMedium)
            Text("Installed version " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")")
            Text("Choose a downloaded Radify APK to compare its package, signing certificate and version. Nothing is installed automatically.")
            Button(modifier = Modifier.fillMaxWidth().settingRow(R.string.check_for_update),
                enabled = !busy, onClick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream")) }) {
                Text("Check an APK")
            }
            if (result.isNotEmpty()) Text(result, color = MaterialTheme.colorScheme.primary)
            if (link.isNotEmpty()) TextButton(onClick = {
                runCatching { handler.openUri(link) }.onFailure { result = "Could not open the release page." }
            }) { Text("View release on GitHub") }
            HorizontalDivider()
            Text("Online updates", style = MaterialTheme.typography.titleMedium)
            Text("Optional. Enter a trusted public Radify repository on GitHub. Only a manual check contacts GitHub.")
            OutlinedTextField(source, {
                source = it.trim().removePrefix("https://github.com/").trimEnd('/').take(150)
                link = ""
                result = ""
                if (source.isBlank()) saved = ""
            }, label = { Text("Owner/repository") }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            FilledTonalButton(enabled = !busy && validRepository(source), onClick = {
                val repo = source
                saved = repo
                runCheck { checkRepository(repo) }
            }, modifier = Modifier.fillMaxWidth()) { Text("Check for updates") }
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

private fun checkRepository(repo: String): Pair<String,String> {
    require(validRepository(repo))
    val conn = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
    val json = try {
        conn.connectTimeout = 10000
        conn.readTimeout = 12000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "Radify-Compact")
        if (conn.responseCode != 200) return "No public release found or GitHub unavailable (HTTP ${conn.responseCode})." to ""
        JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    } finally { conn.disconnect() }
    val tag = json.getString("tag_name")
    val remote = releaseNumber(tag) ?: return "Unsupported release tag. Expected v1.2.3." to ""
    val installed = releaseNumber(BuildConfig.VERSION_NAME) ?: return "Unknown installed version." to ""
    val files = json.optJSONArray("assets")
    if (files == null || (0 until files.length()).none {
        val name = files.getJSONObject(it).optString("name")
        name.startsWith("Radify-", true) && name.endsWith("-Compact.apk", true)
    }) return "No Radify Compact APK attached to that release." to ""
    val newer = remote.indices.firstOrNull { remote[it] != installed[it] }?.let { remote[it] > installed[it] } == true
    return if (newer) "New release $tag. Download the APK and check it here before installing." to "https://github.com/$repo/releases/latest"
    else "No newer version in $repo. Latest release: $tag." to ""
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
        val pm = ctx.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val apk = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return "This is not a readable signed APK."
        if (apk.packageName != ctx.packageName) return "Different app. Choose a Radify Compact APK."
        val local = pm.getPackageInfo(ctx.packageName, flags)
        fun signatures(info: android.content.pm.PackageInfo) =
            if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners?.toSet()
            else info.signatures?.toSet()
        val keys = signatures(apk)
        if (keys.isNullOrEmpty() || keys != signatures(local)) return "Signing certificate mismatch. Do not install this APK."
        val code = if (Build.VERSION.SDK_INT >= 28) apk.longVersionCode else apk.versionCode.toLong()
        return when {
            code > BuildConfig.VERSION_CODE -> "Newer Radify build ($code). Package and signing certificate match."
            code == BuildConfig.VERSION_CODE.toLong() -> "This build is already installed."
            else -> "This APK is older than the installed version."
        }
    } finally { file.delete() }
}
