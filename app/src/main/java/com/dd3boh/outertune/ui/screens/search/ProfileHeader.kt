package com.dd3boh.outertune.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dd3boh.outertune.utils.dataStore
import com.dd3boh.outertune.constants.AccountEmailKey
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.dd3boh.outertune.LocalPlayerAwareWindowInsets
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.AccountNameKey
import com.dd3boh.outertune.constants.AppBarHeight
import com.dd3boh.outertune.constants.InnerTubeCookieKey
import com.dd3boh.outertune.ui.screens.isAccountCookie
import com.dd3boh.outertune.ui.screens.walkthrough.Tour
import com.dd3boh.outertune.ui.screens.walkthrough.tourTarget
import com.dd3boh.outertune.utils.rememberPreference
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt

@Composable
private fun profileName(): String {
    val name by rememberPreference(AccountNameKey, "")
    val cookie by rememberPreference(InnerTubeCookieKey, "")
    return if (remember(cookie) { isAccountCookie(cookie) }) name.trim() else ""
}

// Keep a small local copy. Picker access can expire when the app closes.
@Composable
private fun photoKey(name: String): androidx.datastore.preferences.core.Preferences.Key<String> {
    val email by rememberPreference(AccountEmailKey, "")
    val owner = if (name.isEmpty()) "guest" else "account/" + email.ifBlank { name }
    return remember(owner) {
        stringPreferencesKey("profilePicture_" + java.util.UUID.nameUUIDFromBytes(owner.toByteArray()))
    }
}

@Composable
internal fun ProfileIdentity(onViewProfile: (() -> Unit)? = null) {
    val context = LocalContext.current
    val name = profileName()
    val key = photoKey(name)
    val path by androidx.compose.runtime.key(key) { rememberPreference(key, "") }
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            saving = true
            try {
                withContext(Dispatchers.IO) {
                    val request = ImageRequest.Builder(context).data(uri).size(384, 384)
                        .allowHardware(false).build()
                    val bitmap = checkNotNull(context.imageLoader.execute(request).image).toBitmap()
                    val output = File.createTempFile("avatar_", ".png", context.noBackupFilesDir)
                    output.outputStream().use {
                        check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
                    }
                    var previous: String? = null
                    context.dataStore.edit {
                        previous = it[key]
                        it[key] = output.name
                    }
                    photoFile(context, previous.orEmpty())?.delete()
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, R.string.profile_photo_error, android.widget.Toast.LENGTH_SHORT).show()
            } finally {
                saving = false
            }
        }
    }
    val label = stringResource(if (path.isBlank()) R.string.profile_photo_add else R.string.profile_photo_change)
    val pickPhoto: () -> Unit = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(enabled = !saving, onClick = pickPhoto,
            modifier = Modifier.size(50.dp).semantics { contentDescription = label }) {
            Avatar(name)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).then(
            if (onViewProfile != null) Modifier.clickable(onClick = onViewProfile) else Modifier
        ).padding(vertical = 6.dp)) {
            Text(name.ifBlank { stringResource(R.string.not_logged_in) },
                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(if (onViewProfile != null) R.string.view_profile else R.string.grp_account_sync),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(enabled = !saving, onClick = pickPhoto) { Text(label) }
        if (path.isNotBlank()) TextButton(enabled = !saving, onClick = {
            scope.launch(Dispatchers.IO) {
                var previous: String? = null
                context.dataStore.edit { previous = it.remove(key) }
                photoFile(context, previous.orEmpty())?.delete()
            }
        }) { Text(stringResource(R.string.profile_photo_remove)) }
    }
}

private fun photoFile(context: android.content.Context, name: String): File? =
    name.takeIf { it.matches(Regex("avatar_[0-9-]+[.]png")) }?.let { File(context.noBackupFilesDir, it) }

@Composable
private fun Avatar(name: String, small: Boolean = false) {
    val owner = photoKey(name)
    val path by key(owner) { rememberPreference(owner, "") }
    val photo = photoFile(LocalContext.current, path)
    var failed by remember(path) { mutableStateOf(false) }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(if (small) 40.dp else 50.dp)) {
        Box(contentAlignment = Alignment.Center) {
            if (photo != null && !failed) AsyncImage(
                model = photo, contentDescription = null, contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            ) else if (name.isEmpty()) Icon(Icons.Outlined.Person, null)
            else Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun MenuLink(icon: ImageVector, label: Int, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = action).heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null)
        Spacer(Modifier.width(16.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileHeader(nav: NavController, update: Boolean, scroll: TopAppBarScrollBehavior) {
    var open by rememberSaveable { mutableStateOf(false) }
    val name = profileName()
    val menuLabel = stringResource(R.string.view_profile)
    val bars = WindowInsets.safeDrawing.union(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Start))
    val limit = with(LocalDensity.current) { -(AppBarHeight.toPx() + bars.getTop(this)) }
    SideEffect { scroll.state.heightOffsetLimit = limit }
    Row(Modifier.fillMaxWidth().offset { IntOffset(0, scroll.state.heightOffset.roundToInt()) }
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        .height(AppBarHeight).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { open = true }, modifier = Modifier.tourTarget(Tour.SETTINGS)
            .then(Modifier.semantics { contentDescription = menuLabel })) {
            BadgedBox(badge = { if (update) Badge() }) { Avatar(name, true) }
        }
        val hour by produceState(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            while (true) {
                value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                delay(60_000L - System.currentTimeMillis() % 60_000L)
            }
        }
        val greeting = stringResource(when (hour) {
            in 5..11 -> R.string.radify_morning
            in 12..16 -> R.string.radify_afternoon
            else -> R.string.radify_evening
        })
        Column(Modifier.padding(start = 10.dp).clickable { open = true }) {
            Text(if (name.isEmpty()) greeting else "$greeting,", maxLines = 1,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(name.substringBefore(' ').ifBlank { "Radify" }, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
    if (!open) return
    fun go(route: String) {
        open = false
        nav.navigate(route) { launchSingleTop = true }
    }
    Dialog(onDismissRequest = { open = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().clickable { open = false })
            Surface(Modifier.widthIn(max = 420.dp).fillMaxWidth(.9f).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(10.dp)) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column {
                            ProfileIdentity { go(Tour.ROUTE_ACCOUNT) }
                            if (name.isBlank()) {
                                HorizontalDivider()
                                MenuLink(Icons.Outlined.Add, R.string.add_account) { go(Tour.ROUTE_ACCOUNT) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    MenuLink(Icons.Outlined.BarChart, R.string.listening_stats) { go("stats") }
                    MenuLink(Icons.Outlined.History, R.string.recents) { go("history") }
                    MenuLink(Icons.Outlined.Campaign, R.string.your_updates) { go("settings/updates") }
                    MenuLink(Icons.Outlined.Settings, R.string.settings_and_privacy) { go("settings") }
                }
            }
        }
    }
}
