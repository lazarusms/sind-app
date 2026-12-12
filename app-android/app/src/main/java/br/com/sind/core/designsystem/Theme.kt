package br.com.sind.core.designsystem

import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Tokens de cor da especificação (página "Cor"). */
@Immutable
data class SindColors(
    val paper: Color,
    val ink: Color,
    val secondary: Color,
    val card: Color,
    val bubble: Color,
    val line: Color,
    /** Já com o ajuste de contraste recomendado na spec (≥ 3:1 para bordas de controle). */
    val lineStrong: Color,
    val success: Color,
    val warning: Color,
    val desk: Color,
    val isDark: Boolean,
) {
    /** Grifo, chip/aba ativos, ponto do logo. Nunca usar como cor de texto. */
    val highlight = Color(0xFFF5D547)
    val onHighlight = Color(0xFF1A1A1A)

    /** A folha do documento é sempre clara, nos dois modos. */
    val docPaper = Color(0xFFFFFEFA)
    val docInk = Color(0xFF1A1A1A)
    val docText2 = Color(0xFF4A4A4A)
    val docSecondary = Color(0xFF6B6B6B)
    val docLine = Color(0xFFE8E6DF)
}

val LightSindColors = SindColors(
    paper = Color(0xFFFAFAF7),
    ink = Color(0xFF1A1A1A),
    secondary = Color(0xFF6B6B6B),
    card = Color(0xFFFFFFFE),
    bubble = Color(0xFFEFEDE6),
    line = Color(0xFFE8E6DF),
    lineStrong = Color(0xFF8F8B80),
    success = Color(0xFF27704F),
    warning = Color(0xFFA4532A),
    desk = Color(0xFFECEAE3),
    isDark = false,
)

val DarkSindColors = SindColors(
    paper = Color(0xFF141414),
    ink = Color(0xFFF3F1EA),
    secondary = Color(0xFF9A9A94),
    card = Color(0xFF1C1C1B),
    bubble = Color(0xFF2A2A28),
    line = Color(0xFF2A2A28),
    lineStrong = Color(0xFF6E6D68),
    success = Color(0xFF4FA67C),
    warning = Color(0xFFD4875C),
    desk = Color(0xFF0E0E0E),
    isDark = true,
)

private val LocalSindColors = staticCompositionLocalOf { LightSindColors }
private val LocalSindType = staticCompositionLocalOf { SindTypography(big = false) }

object SindTheme {
    val colors: SindColors
        @Composable @ReadOnlyComposable get() = LocalSindColors.current
    val type: SindTypography
        @Composable @ReadOnlyComposable get() = LocalSindType.current
}

@Composable
fun SindTheme(
    darkTheme: Boolean,
    largeText: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkSindColors else LightSindColors
    val type = remember(largeText) { SindTypography(big = largeText) }

    // O Material3 entra só para o que não customizamos (ripple, diálogos, cursor).
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.ink, onPrimary = colors.paper,
            background = colors.paper, onBackground = colors.ink,
            surface = colors.card, onSurface = colors.ink,
            surfaceContainerHigh = colors.card,
            outline = colors.lineStrong, error = colors.warning,
        )
    } else {
        lightColorScheme(
            primary = colors.ink, onPrimary = colors.paper,
            background = colors.paper, onBackground = colors.ink,
            surface = colors.card, onSurface = colors.ink,
            surfaceContainerHigh = colors.card,
            outline = colors.lineStrong, error = colors.warning,
        )
    }
    val selection = TextSelectionColors(
        handleColor = colors.ink,
        backgroundColor = colors.highlight.copy(alpha = 0.6f),
    )

    CompositionLocalProvider(
        LocalSindColors provides colors,
        LocalSindType provides type,
        LocalTextSelectionColors provides selection,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
