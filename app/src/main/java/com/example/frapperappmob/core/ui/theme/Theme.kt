package com.example.frapperappmob.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.frapperappmob.phrases.domain.Lang

/** Colors outside the Material scheme (tokens: design artifact, "Tokens"). */
@Immutable
data class FrapperColors(
    val topBar: Color,
    val onTopBar: Color,
    val highlight: Color,
    val onHighlight: Color,
    val highlightEdge: Color,
    val success: Color,
    val successContainer: Color,
)

private val LocalFrapperColors = staticCompositionLocalOf<FrapperColors> {
    error("FrapperTheme is missing")
}

object FrapperTheme {
    val colors: FrapperColors
        @Composable @ReadOnlyComposable
        get() = LocalFrapperColors.current
}

private fun lightScheme(primary: Color, container: Color, onContainer: Color) = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = primary,
    secondaryContainer = container,
    onSecondaryContainer = onContainer,
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFF7F8FA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE9ECF1),
    onBackground = Color(0xFF1C1F26),
    onSurface = Color(0xFF1C1F26),
    onSurfaceVariant = Color(0xFF545B6B),
    outline = Color(0xFF7D8494),
    outlineVariant = Color(0xFFE3E6EC),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFCE9E7),
    scrim = Color(0xFF12141C),
)

private fun darkScheme(
    primary: Color,
    onPrimary: Color,
    container: Color,
    onContainer: Color,
) = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = container,
    onPrimaryContainer = onContainer,
    secondary = primary,
    secondaryContainer = container,
    onSecondaryContainer = onContainer,
    background = Color(0xFF121316),
    surface = Color(0xFF121316),
    surfaceContainerLowest = Color(0xFF1B1D22),
    surfaceContainerLow = Color(0xFF1B1D22),
    surfaceContainer = Color(0xFF1B1D22),
    surfaceContainerHigh = Color(0xFF1B1D22),
    surfaceContainerHighest = Color(0xFF262A31),
    onBackground = Color(0xFFE7E9EE),
    onSurface = Color(0xFFE7E9EE),
    onSurfaceVariant = Color(0xFFA7ADBB),
    outline = Color(0xFF8A90A0),
    outlineVariant = Color(0xFF2B2E36),
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF4A1F1D),
    scrim = Color(0xFF12141C),
)

private val PlLight = lightScheme(Color(0xFF5E598A), Color(0xFFE8E6F3), Color(0xFF3B3763))
private val EnLight = lightScheme(Color(0xFF46769F), Color(0xFFE1ECF6), Color(0xFF274F73))
private val PlDark = darkScheme(Color(0xFFBDB8EA), Color(0xFF25214A), Color(0xFF3A3660), Color(0xFFE3E0FB))
private val EnDark = darkScheme(Color(0xFF9CC4EA), Color(0xFF14324D), Color(0xFF2B4A66), Color(0xFFDCECFA))

private fun frapperColors(lang: Lang, dark: Boolean) = if (dark) {
    FrapperColors(
        topBar = if (lang == Lang.PL) Color(0xFF34305A) else Color(0xFF294866),
        onTopBar = Color.White,
        highlight = Color(0xFF6B5516),
        onHighlight = Color(0xFFFFF1C4),
        highlightEdge = Color(0xFFC9A227),
        success = Color(0xFF9BD6B2),
        successContainer = Color(0xFF17382A),
    )
} else {
    FrapperColors(
        topBar = if (lang == Lang.PL) Color(0xFF5E598A) else Color(0xFF46769F),
        onTopBar = Color.White,
        highlight = Color(0xFFFDE08A),
        onHighlight = Color(0xFF1C1F26),
        highlightEdge = Color(0xFFB88A00),
        success = Color(0xFF1D6B45),
        successContainer = Color(0xFFE3F3EA),
    )
}

/** Accent follows the language: PL dusty violet, EN azure. */
@Composable
fun FrapperTheme(
    lang: Lang,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme: ColorScheme = when (lang) {
        Lang.PL -> if (darkTheme) PlDark else PlLight
        Lang.EN -> if (darkTheme) EnDark else EnLight
    }
    CompositionLocalProvider(LocalFrapperColors provides frapperColors(lang, darkTheme)) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
