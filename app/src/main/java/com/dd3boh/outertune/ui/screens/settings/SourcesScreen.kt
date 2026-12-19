package com.dd3boh.outertune.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.navigation.NavController
import com.dd3boh.outertune.R
import com.dd3boh.outertune.sources.*
import com.dd3boh.outertune.ui.component.ColumnWithContentPadding
import com.dd3boh.outertune.ui.component.FloatingTopBar
import com.dd3boh.outertune.ui.component.PreferenceEntry
import kotlinx.coroutines.*

@Composable
internal fun SourcesEntry(nav: NavController) {
    PreferenceEntry(
        modifier = Modifier.settingRow(R.string.radify_sources),
        title = { Text(stringResource(R.string.radify_sources)) },
        icon = { Icon(Icons.Rounded.Extension, null) },
        content = { Hint(stringResource(R.string.radify_sources_summary)) },
        trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
        onClick = { nav.navigate("settings/player/sources") }
    )
}

@Composable
private fun Hint(line: String) {
    Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Option(title: String, detail: String, on: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = change)
        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Hint(detail)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = on, enabled = enabled, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourcesScreen(nav: NavController) {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var plan by remember { mutableStateOf<Plan?>(null) }
    var saving by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    var add by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<Provider?>(null) }
    var remove by remember { mutableStateOf<Provider?>(null) }
    val recent by SourceStore.lastResult.collectAsState()
    LaunchedEffect(ctx) {
        try { plan = withContext(Dispatchers.IO) { SourceStore.read(ctx) } }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { problem = "Could not read saved sources. Standard playback is still available." }
    }
    fun save(p: Plan) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { SourceStore.save(ctx,p) }
                plan = p
                problem = ""
                add = false
                edit = null
                remove = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { problem = "Could not save sources. Check available storage." }
            finally { saving = false }
        }
    }
    ColumnWithContentPadding(modifier = Modifier.fillMaxHeight(), columnModifier = Modifier.padding(horizontal = 16.dp)) {
        if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error)
        val p = plan
        if (p != null) {
            val list = p.providers
            fun adjust(i: Int, provider: Provider) = save(p.copy(providers = list.toMutableList().apply { set(i,provider) }))
            fun move(i: Int, to: Int) = save(p.copy(providers = list.toMutableList().apply { add(to,removeAt(i)) }))
            Text("Streaming quality", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) {
                Option("Direct source stream", "Try enabled add-ons for a FLAC stream.", p.direct,!saving) {
                    save(p.copy(direct=it))
                }
                HorizontalDivider()
                Option("Wi-Fi", if (p.wifi) "Prefer lossless on unmetered networks" else "Use standard playback",
                    p.wifi,p.direct && !saving) { save(p.copy(wifi=it)) }
                Option("Mobile data", if (p.mobile) "Prefer lossless on metered networks" else "Save data with standard playback",
                    p.mobile,p.direct && !saving) { save(p.copy(mobile=it)) }
            }
            Spacer(Modifier.height(20.dp))
            Text("Sources, tried in this order", style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth()) {
                list.forEachIndexed { i, provider ->
                    Row(Modifier.padding(start=16.dp,end=16.dp,top=10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text((i+1).toString(),color=MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(provider.name, style=MaterialTheme.typography.titleMedium, maxLines=2, overflow=TextOverflow.Ellipsis)
                            Hint(provider.host + " · " + provider.quality.ifBlank { "Auto" })
                        }
                        Switch(provider.enabled, { adjust(i,provider.copy(enabled=it)) }, enabled = !saving)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        IconButton({ move(i,i-1) }, enabled = !saving && i>0) {
                            Icon(Icons.Rounded.ArrowUpward,"Move up")
                        }
                        IconButton({ move(i,i+1) },enabled = !saving && i<list.lastIndex) {
                            Icon(Icons.Rounded.ArrowDownward,"Move down")
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton({ edit=provider; add=true },enabled= !saving) { Text("Manage") }
                        IconButton({ remove=provider },enabled= !saving) { Icon(Icons.Rounded.Delete,"Remove") }
                    }
                    HorizontalDivider()
                }
                Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text((list.size+1).toString())
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("YouTube Music", style=MaterialTheme.typography.titleMedium)
                        Hint("Standard quality · Fallback")
                    }
                    Hint("Always on")
                }
                if (list.size < Plan.LIMIT) TextButton({ edit=null; add=true }, Modifier.fillMaxWidth(),enabled= !saving) {
                    Icon(Icons.Rounded.Add,null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add an add-on")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (recent.isNotEmpty()) {
                Text("Last source check",style=MaterialTheme.typography.labelLarge)
                Hint(recent)
                Spacer(Modifier.height(10.dp))
            }
            Hint("Local files and downloads play first. Changes apply to new streams. FLAC uses more data and depends on the recording your server offers. Audio output also depends on your device.")
            Spacer(Modifier.height(10.dp))
            Hint("Only add servers you trust. Enabled add-ons receive song titles and artists. Private links stay on this device and are excluded from backups.")
            Spacer(Modifier.height(24.dp))
            if (add) ProviderDialog(edit,list,saving,onDismiss={ add=false; edit=null },onSave={ item ->
                val i = list.indexOf(edit)
                if (i >= 0) adjust(i,item) else save(p.copy(providers=list+item))
            })
            remove?.let { target ->
                AlertDialog(onDismissRequest={ remove=null }, title={ Text("Remove add-on?") },
                    text={ Text(target.name + " will no longer receive playback requests.") },
                    confirmButton={ TextButton({save(p.copy(providers=list-target))},enabled= !saving){Text("Remove")} },
                    dismissButton={ TextButton({ remove=null }){Text("Cancel")} })
            }
        }
    }
    FloatingTopBar(title=stringResource(R.string.radify_sources),navController=nav)
}

@Composable
private fun ProviderDialog(existing: Provider?, list: List<Provider>, saving: Boolean,
                           onDismiss: () -> Unit, onSave: (Provider) -> Unit) {
    var value by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf<ManifestInfo?>(null) }
    var address by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf(existing?.quality.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val parsed = remember(value) {
        if (value.isEmpty()) existing?.address else runCatching { AddonWire.address(value) }.getOrNull()
    }
    fun check() {
        if (busy) return
        busy = true
        message = ""
        scope.launch {
            try {
                val base = if (value.isEmpty() && existing != null) existing.address else AddonWire.address(value)
                if (list.any { it != existing && it.address == base }) throw SourceProblem("This add-on is already in your list.")
                val info = withContext(Dispatchers.IO) { SourceStore.wire.manifest(base,true) }
                address = base
                checked = info
                quality = info.quality(quality)
            } catch(e: CancellationException) { throw e }
            catch(e: SourceProblem) { message=e.hint }
            catch(_: Exception) { message="Cannot read the manifest. Check the HTTPS address and your connection." }
            finally { busy=false }
        }
    }
    AlertDialog(onDismissRequest=onDismiss,
        title={ Text(if (existing == null) "Add an add-on" else "Manage add-on") },
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Hint("Paste an HTTPS server, manifest.json link or compatible BitChord code. Use a server you trust and have permission to stream from.")
                OutlinedTextField(value, { value=it.trim().take(4097); checked=null; message="" },
                    label={Text(if(existing==null) "Server link" else "Replace link (optional)")},
                    visualTransformation=PasswordVisualTransformation(),singleLine=true,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),
                    enabled= !busy && !saving,modifier=Modifier.fillMaxWidth())
                parsed?.let { Hint("Server · " + Provider(it,"").host) }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (message.isNotEmpty()) Text(message,color=MaterialTheme.colorScheme.error)
                checked?.let { info ->
                    Text(info.name,style=MaterialTheme.typography.titleMedium)
                    Hint("Manifest verified. Only playable FLAC recordings will be used.")
                    if (info.choices.size>1) {
                        Text("Requested quality",style=MaterialTheme.typography.labelLarge)
                        info.choices.forEach { (key,label) ->
                            Row(Modifier.fillMaxWidth().toggleable(quality==key,role=Role.RadioButton) {quality=key}
                                .padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                                RadioButton(selected=quality==key,onClick=null)
                                Spacer(Modifier.width(8.dp))
                                Text(label)
                            }
                        }
                    }
                }
            }
        },
        confirmButton={
            TextButton({
                val info = checked
                if (info == null) check() else onSave(Provider(address,info.name,existing?.enabled ?: true,quality))
            },enabled= !saving && !busy && (existing!=null || value.isNotEmpty())) {
                Text(if(checked==null) "Check server" else if(existing==null) "Add" else "Save")
            }
        },
        dismissButton={ TextButton(onDismiss){Text("Cancel")} }
    )
}

/** Show the selected Media3 track format, never the server's marketing label. */
@Composable
internal fun FlacLabel(player: Player, songId: String) {
    var label by remember(player,songId) { mutableStateOf("") }
    DisposableEffect(player,songId) {
        fun refresh() {
            label = ""
            if (player.currentMediaItem?.mediaId != songId) return
            for (group in player.currentTracks.groups) for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val f = group.getTrackFormat(i)
                val mime = f.sampleMimeType ?: continue
                if (!mime.startsWith("audio/")) continue
                val codec = when (mime) {
                    "audio/mp4a-latm" -> "AAC"
                    "audio/mpeg" -> "MP3"
                    "audio/raw" -> "PCM"
                    else -> mime.substringAfter('/').uppercase()
                }
                val source = SourceStore.label(songId)
                val rate = if (f.sampleRate > 0) (f.sampleRate / 1000.0).toString().removeSuffix(".0") + " kHz" else null
                val bitrate = f.averageBitrate.takeIf { it > 0 }?.let { (it/1000).toString()+" kbps" }
                label = if (mime == "audio/flac" && source?.contains(" · FLAC · ") == true) source
                    else listOfNotNull(source?.takeUnless { it.contains(" · FLAC · ") },codec, bitrate, rate).joinToString(" · ")
                return
            }
        }
        val listener = object: Player.Listener {
            override fun onTracksChanged(tracks: Tracks) = refresh()
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = refresh()
        }
        player.addListener(listener)
        refresh()
        onDispose { player.removeListener(listener) }
    }
    if (label.isNotEmpty()) Text(label, style=MaterialTheme.typography.labelSmall, maxLines=1, overflow=TextOverflow.Ellipsis,
        color=MaterialTheme.colorScheme.primary)
}
