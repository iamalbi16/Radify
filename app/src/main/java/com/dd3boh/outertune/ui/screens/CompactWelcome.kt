package com.dd3boh.outertune.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.*
import com.dd3boh.outertune.utils.rememberPreference
import kotlin.math.*

@Composable
internal fun CompactWelcome(
    page: Int, signedIn: Boolean, account: String, enabled: Boolean,
    onBack: () -> Unit, onNext: () -> Unit, onSkip: () -> Unit, onReview: () -> Unit,
    onRestore: () -> Unit, onImport: () -> Unit, onLogin: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var black by rememberPreference(PureBlackKey, true)
    var paused by rememberPreference(PauseListenHistoryKey, false)
    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val artHeight = (maxHeight * .31f).coerceIn(124.dp, 250.dp)
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 480.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(52.dp)) {
                    if (page > 0) FilledTonalIconButton(onClick = onBack, enabled = enabled) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                    } else Icon(Icons.Rounded.GraphicEq, null, tint = colors.primary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Radify", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    repeat(3) { i ->
                        Box(Modifier.padding(2.dp).size(23.dp, 6.dp).background(
                            if (i <= page) colors.primary else colors.surfaceContainerHighest, CircleShape))
                    }
                }
                Crossfade(page, label = "Welcome") { step ->
                    Column {
                        WelcomeArt(step, Modifier.fillMaxWidth().height(artHeight))
                        Spacer(Modifier.height(16.dp))
                        Text(when (step) {
                            0 -> "Welcome to Radify"
                            1 -> "Bring your library"
                            else -> "Make it yours"
                        }, style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(when (step) {
                            0 -> "Stream music, play files on your phone or download songs for later."
                            1 -> if (signedIn) "Signed in" + account.takeIf { it.isNotBlank() }?.let { " as $it" }.orEmpty()
                                 else stringResource(R.string.setup_sign_in_body)
                            else -> "Choose how Radify looks and what it saves. Change these in Settings anytime."
                        }, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(24.dp))
                        when (step) {
                            0 -> {
                                WelcomeItem(Icons.Rounded.Backup, "Restore a backup", "Use a saved Radify backup", enabled, true, null, onRestore)
                                WelcomeItem(Icons.Rounded.LibraryMusic, "Import playlists", "From another music app", enabled, false, null, onImport)
                            }
                            1 -> Surface(shape = RoundedCornerShape(24.dp), color = colors.primaryContainer) {
                                Column(Modifier.padding(18.dp).fillMaxWidth()) {
                                    Text("Before you sign in", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(R.string.account_notice_body), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            else -> {
                                WelcomeItem(Icons.Rounded.DarkMode, "Pure black", "Use black in dark mode", enabled, true, black) { black = !black }
                                WelcomeItem(Icons.Rounded.History, "Listening history", "Save plays on this device", enabled, false, !paused) { paused = !paused }
                                Text("Check for updates anytime in Settings.", Modifier.padding(vertical = 12.dp),
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(18.dp))
                Button(onClick = onNext, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                    Text(when (page) {
                        0 -> "Get started"
                        1 -> if (signedIn) "Continue" else "Continue without signing in"
                        else -> "Start listening"
                    })
                }
                TextButton(onClick = when (page) { 0 -> onSkip; 1 -> onLogin; else -> onReview },
                    enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(when (page) {
                        0 -> "Skip setup"
                        1 -> if (signedIn) stringResource(R.string.setup_other_account) else "Sign in to YouTube Music"
                        else -> "Review setup"
                    })
                }
            }
        }
    }
}

@Composable
private fun WelcomeItem(icon: ImageVector, title: String, help: String, enabled: Boolean,
                        first: Boolean, state: Boolean?, action: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val large = 22.dp
    val small = 4.dp
    Surface(onClick = action, enabled = enabled, color = colors.surfaceContainer,
        shape = if (first) RoundedCornerShape(large, large, small, small) else RoundedCornerShape(small, small, large, large),
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        Row(Modifier.heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = if (first) colors.onPrimary else colors.surface,
                modifier = Modifier.background(if (first) colors.primary else colors.onSurface, CircleShape).padding(10.dp).size(21.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(help, fontSize = 12.sp, lineHeight = 16.sp, color = colors.onSurfaceVariant)
            }
            if (state == null) Icon(Icons.Rounded.ChevronRight, null)
            else Switch(checked = state, enabled = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun WelcomeArt(page: Int, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val violet = colors.primaryContainer
    val light = colors.onSurface
    Canvas(modifier) {
        val unit = min(size.width / 290f, size.height / 224f)
        withTransform({ translate(center.x, center.y); scale(unit, unit, Offset.Zero) }) {
            fun flower(r: Float, n: Int, color: Color) {
                val path = Path()
                for (k in 0..240) {
                    val a = k * PI / 120
                    val radius = r * (.95 + .05 * cos(n * a))
                    val x = (radius * cos(a)).toFloat()
                    val y = (radius * sin(a)).toFloat()
                    if (k == 0) path.moveTo(x,y) else path.lineTo(x,y)
                }
                path.close()
                drawPath(path, color)
            }
            fun pill(x: Float, y: Float, w: Float, h: Float, r: Float, col: Color) =
                drawRoundRect(col, Offset(x,y), Size(w,h), CornerRadius(r,r))
            if (page == 0) {
                flower(104f,12,accent)
                drawCircle(violet,72f,Offset.Zero)
                repeat(7) { drawCircle(light.copy(alpha = .25f),32f+it*6,Offset.Zero,style = Stroke(1f)) }
                drawCircle(light,29f,Offset.Zero)
                drawCircle(violet,6f,Offset.Zero)
                rotate(20f, Offset(55f,-66f)) {
                    pill(49f,-66f,12f,66f,6f,light)
                    pill(45f,-19f,20f,32f,7f,light)
                }
            } else if (page == 1) {
                for (i in listOf(-1,1,0)) rotate(i*16f,Offset(i*67f,0f)) {
                    pill(i*67f-62f,if(i==0) -80f else -64f,124f,146f,22f,if(i==0) violet else light)
                    if(i!=0) repeat(4) { drawCircle(violet.copy(alpha=.6f),14f+it*10,Offset(i*67f,8f),style=Stroke(2f)) }
                }
                flower(53f,9,accent)
                drawCircle(colors.onPrimary,10f,Offset(-12f,13f))
                drawLine(colors.onPrimary, Offset(-3f,13f), Offset(-3f,-24f),5f)
                drawLine(colors.onPrimary, Offset(-5f,-23f), Offset(15f,-11f),5f)
            } else {
                flower(106f,8,light)
                listOf(12f,-38f,29f).forEachIndexed { i,x ->
                    val y = (i-1)*47f
                    pill(-75f,y-19f,150f,38f,19f,violet)
                    pill(-75f,y-19f,94f+x,38f,19f,accent)
                    drawCircle(violet,14f,Offset(x,y))
                    drawCircle(light,5f,Offset(x,y))
                }
            }
            for (i in listOf(-1,1)) translate(i*119f,i*52f) {
                rotate(45f,Offset.Zero) { pill(-10f,-10f,20f,20f,4f,if(i<0) light else accent) }
            }
        }
    }
}
