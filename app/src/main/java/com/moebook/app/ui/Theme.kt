package com.moebook.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.moebook.app.data.AppSettings

data class ThemePalette(
    val key: String,
    val label: String,
    val swatch: Color,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
)

val themePalettes = listOf(
    ThemePalette(
        "bamboo", "竹青", Color(0xFF2F6A57),
        Color(0xFF2F6A57), Color(0xFFDCECE3), Color(0xFF173E32),
        Color(0xFF79C1A3), Color(0xFF23382E), Color(0xFFC0E8D5),
    ),
    ThemePalette(
        "persimmon", "柿橙", Color(0xFFB45D32),
        Color(0xFFB45D32), Color(0xFFF6DFD1), Color(0xFF4B2414),
        Color(0xFFE2A17D), Color(0xFF3F2C22), Color(0xFFFFD7BF),
    ),
    ThemePalette(
        "indigo", "靛蓝", Color(0xFF3F5F94),
        Color(0xFF3F5F94), Color(0xFFDEE5F2), Color(0xFF253754),
        Color(0xFFA8BEE8), Color(0xFF2A374F), Color(0xFFDCE5FF),
    ),
    ThemePalette(
        "plum", "梅子", Color(0xFF8A5470),
        Color(0xFF8A5470), Color(0xFFF0E0EB), Color(0xFF442336),
        Color(0xFFD9A8C2), Color(0xFF3E2B37), Color(0xFFF7D8E9),
    ),
    ThemePalette(
        "graphite", "石墨", Color(0xFF3F413C),
        Color(0xFF3F413C), Color(0xFFE5E2D9), Color(0xFF2A2B27),
        Color(0xFFBFC3B8), Color(0xFF353732), Color(0xFFE1E3DA),
    ),
)

fun paletteFor(key: String): ThemePalette = themePalettes.firstOrNull { it.key == key } ?: themePalettes.first()

data class ReaderPalette(
    val key: String,
    val label: String,
    val background: Color,
    val text: Color,
    val muted: Color,
)

val readerPalettes = listOf(
    ReaderPalette("paper", "纸白", Color(0xFFFAF6ED), Color(0xFF2E291F), Color(0xFF7B705E)),
    ReaderPalette("cream", "米黄", Color(0xFFF4EAD7), Color(0xFF2E291F), Color(0xFF7B705E)),
    ReaderPalette("green", "护眼绿", Color(0xFFDFEAD8), Color(0xFF263325), Color(0xFF5F6C5C)),
    ReaderPalette("dusk", "暮蓝", Color(0xFFDCE5EC), Color(0xFF21303A), Color(0xFF5E6E78)),
    ReaderPalette("ink", "夜墨", Color(0xFF1C201D), Color(0xFFD9D2C4), Color(0xFF9C978B)),
)

fun readerPaletteFor(key: String): ReaderPalette = readerPalettes.firstOrNull { it.key == key } ?: readerPalettes[1]

data class CollectionTone(
    val key: String,
    val label: String,
    val color: Color,
    val soft: Color,
    val ink: Color,
    val darkColor: Color,
    val softDark: Color,
    val inkDark: Color,
)

val collectionTones = listOf(
    CollectionTone(
        "rust", "柿橙", Color(0xFFB25E34), Color(0xFFFBEEE5), Color(0xFF5A2B17),
        Color(0xFFB86B42), Color(0xFF3B241A), Color(0xFFF6D5C2),
    ),
    CollectionTone(
        "teal", "竹青", Color(0xFF2F6A57), Color(0xFFEBF4EF), Color(0xFF1C4438),
        Color(0xFF4A8B74), Color(0xFF1F352D), Color(0xFFCBE8DD),
    ),
    CollectionTone(
        "ochre", "麦黄", Color(0xFF9A7229), Color(0xFFF8EFD9), Color(0xFF59411B),
        Color(0xFFA7823D), Color(0xFF3A2F19), Color(0xFFF1DDB5),
    ),
    CollectionTone(
        "blue", "靛蓝", Color(0xFF3C5F94), Color(0xFFE9EFF8), Color(0xFF203451),
        Color(0xFF5B7CB4), Color(0xFF1F2D44), Color(0xFFD8E4FA),
    ),
    CollectionTone(
        "plum", "梅子", Color(0xFF8A5470), Color(0xFFF3E8EF), Color(0xFF482538),
        Color(0xFFA56B88), Color(0xFF382430), Color(0xFFF0D4E4),
    ),
)

fun toneFor(key: String): CollectionTone = collectionTones.firstOrNull { it.key == key } ?: collectionTones.first()

@Composable
fun CollectionTone.adaptive(): CollectionTone {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) copy(color = darkColor, soft = softDark, ink = inkDark) else this
}

private fun lightScheme(p: ThemePalette): ColorScheme = lightColorScheme(
    primary = p.lightPrimary,
    onPrimary = Color(0xFFFFFDF8),
    primaryContainer = p.lightContainer,
    onPrimaryContainer = p.lightOnContainer,
    inversePrimary = p.darkPrimary,
    secondary = Color(0xFFB45D32),
    onSecondary = Color(0xFFFFFDF8),
    secondaryContainer = Color(0xFFF6DFD1),
    onSecondaryContainer = Color(0xFF4B2414),
    tertiary = Color(0xFF8A5470),
    background = Color(0xFFF6F1E7),
    onBackground = Color(0xFF25231E),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF25231E),
    surfaceVariant = Color(0xFFEFE8DC),
    onSurfaceVariant = Color(0xFF666055),
    outline = Color(0xFFCFC5B4),
    outlineVariant = Color(0xFFE3DACB),
    scrim = Color(0xFF141814),
    surfaceBright = Color(0xFFFFFDF8),
    surfaceDim = Color(0xFFE8E1D5),
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = Color(0xFFFBF7EF),
    surfaceContainer = Color(0xFFF4EEE4),
    surfaceContainerHigh = Color(0xFFEEE7DB),
    surfaceContainerHighest = Color(0xFFE8E1D5),
    surfaceTint = p.lightPrimary,
)

private fun darkScheme(p: ThemePalette): ColorScheme = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = Color(0xFF10261E),
    primaryContainer = p.darkContainer,
    onPrimaryContainer = p.darkOnContainer,
    inversePrimary = p.lightPrimary,
    secondary = Color(0xFFE2A17D),
    onSecondary = Color(0xFF3F2C22),
    secondaryContainer = Color(0xFF3F2C22),
    onSecondaryContainer = Color(0xFFFFD7BF),
    tertiary = Color(0xFFD9A8C2),
    background = Color(0xFF151816),
    onBackground = Color(0xFFEDE9DE),
    surface = Color(0xFF1D221E),
    onSurface = Color(0xFFEDE9DE),
    surfaceVariant = Color(0xFF252B26),
    onSurfaceVariant = Color(0xFFA6A399),
    outline = Color(0xFF5A6058),
    outlineVariant = Color(0xFF323A33),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A302B),
    surfaceDim = Color(0xFF0E110F),
    surfaceContainerLowest = Color(0xFF0F1210),
    surfaceContainerLow = Color(0xFF171A18),
    surfaceContainer = Color(0xFF1D221E),
    surfaceContainerHigh = Color(0xFF252B26),
    surfaceContainerHighest = Color(0xFF2D342F),
    surfaceTint = p.darkPrimary,
)

fun schemeFor(settings: AppSettings): ColorScheme {
    val p = paletteFor(settings.themeKey)
    return if (settings.darkMode) darkScheme(p) else lightScheme(p)
}

@Composable
fun MoebookTheme(settings: AppSettings, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schemeFor(settings), content = content)
}

/** 业务语义色（不随主题色变化，但随深色模式变化）。 */
object MoebookColors {
    val success: Color
        @Composable get() = if (isDark()) Color(0xFF8AC59C) else Color(0xFF3F7654)
    val successSoft: Color
        @Composable get() = if (isDark()) Color(0xFF24382B) else Color(0xFFDCEBDD)
    val warning: Color
        @Composable get() = if (isDark()) Color(0xFFDBB86E) else Color(0xFF7A5719)
    val warningSoft: Color
        @Composable get() = if (isDark()) Color(0xFF392F1D) else Color(0xFFF4E6C8)
    val danger: Color
        @Composable get() = if (isDark()) Color(0xFFEF938A) else Color(0xFFAD4138)
    val dangerSoft: Color
        @Composable get() = if (isDark()) Color(0xFF402522) else Color(0xFFF6DEDB)
    val muted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val glass: Color
        @Composable get() = if (isDark()) Color(0xE61C211D) else Color(0xE6FFFDF8)
    val glassStrong: Color
        @Composable get() = if (isDark()) Color(0xF21C211D) else Color(0xF5FFFAF2)
    val glassBorder: Color
        @Composable get() = if (isDark()) Color(0x1AFFFFFF) else Color(0x99FFFFFF)

    @Composable
    private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
}
