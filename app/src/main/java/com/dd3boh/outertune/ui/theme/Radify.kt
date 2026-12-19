package com.dd3boh.outertune.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.dd3boh.outertune.constants.RadifyThemeKey
import com.dd3boh.outertune.utils.rememberPreference

enum class RadifyPalette(val accent: Long, val dock: Long, val card: Long, val ink: Long) {
    Volt(0xFFD0FF00, 0xFF8116E0, 0xFF18181C, 0xFFFEFFFC),
    Ember(0xFFF3701E, 0xFF4B607F, 0xFF232529, 0xFFE8D8C9),
    Moss(0xFFABB962, 0xFF701E28, 0xFF29311D, 0xFFF1EAD5),
    Fig(0xFF9FA764, 0xFF613C4E, 0xFF433B2C, 0xFFD9D8D0),
    Plum(0xFFD0CDD6, 0xFF534D59, 0xFF443944, 0xFFF3EFF4),
    Dusk(0xFFC8C793, 0xFF35369C, 0xFF3F2548, 0xFFF6F2EF),
    System(0, 0, 0, 0);

    fun colors(black: Boolean) = darkColorScheme(
        primary = Color(accent), onPrimary = Color(0xFF101010),
        primaryContainer = Color(dock), onPrimaryContainer = Color.White,
        secondary = Color(accent), onSecondary = Color.Black,
        secondaryContainer = Color(dock), onSecondaryContainer = Color.White,
        tertiary = Color(ink), onTertiary = Color.Black,
        tertiaryContainer = Color(card), onTertiaryContainer = Color(ink),
        surface = if (black) Color.Black else Color(0xFF19191D),
        background = if (black) Color.Black else Color(0xFF19191D),
        onSurface = Color(ink), onBackground = Color(ink),
        surfaceVariant = Color(card), onSurfaceVariant = Color(0xFFD2CED5),
        surfaceContainerLowest = if (black) Color.Black else Color(0xFF101014),
        surfaceContainerLow = if (!black && this == Volt) Color(0xFF29292F) else Color(card),
        surfaceContainer = if (!black && this == Volt) Color(0xFF29292F) else Color(card),
        surfaceContainerHigh = Color(card), surfaceContainerHighest = Color(0xFF36343B),
        surfaceDim = if (black) Color.Black else Color(0xFF19191D),
        surfaceBright = Color(0xFF39393F), surfaceTint = Color.Transparent,
        outline = Color(0xFF99969F), outlineVariant = Color(0xFF48464F),
        inverseSurface = Color(ink), inverseOnSurface = Color.Black, inversePrimary = Color(dock)
    )
}
val LocalRadifyPalette = staticCompositionLocalOf<RadifyPalette?> { null }
@Composable
fun radifyPalette(): RadifyPalette {
    val name by rememberPreference(RadifyThemeKey, "Volt")
    return RadifyPalette.entries.firstOrNull { it.name == name } ?: RadifyPalette.Volt
}
