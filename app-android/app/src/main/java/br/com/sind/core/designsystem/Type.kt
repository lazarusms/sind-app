package br.com.sind.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import br.com.sind.R

/*
 * Fraunces e Source Sans 3 são fontes variáveis empacotadas em res/font.
 * A spec pede "opsz automático" (eixo óptico = tamanho do texto). O Android não faz isso
 * sozinho, então cada estilo fixa o opsz próximo do seu tamanho.
 */
object SindFonts {
    private fun fraunces(weight: Int, opsz: Float, italic: Boolean = false) = Font(
        resId = if (italic) R.font.fraunces_italic else R.font.fraunces,
        weight = FontWeight(weight),
        style = if (italic) FontStyle.Italic else FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.Setting("opsz", opsz),
        ),
    )

    private fun sans(weight: Int) = Font(
        resId = R.font.source_sans_3,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

    /** Logo e saudação: hairline em opsz máximo. */
    val FrauncesDisplay = FontFamily(fraunces(100, 144f))
    val FrauncesTitle = FontFamily(fraunces(400, 28f))
    val FrauncesHeading = FontFamily(fraunces(400, 20f), fraunces(500, 20f))
    val FrauncesQuote = FontFamily(fraunces(400, 15f))
    val FrauncesItalic = FontFamily(fraunces(400, 17f, italic = true))
    val FrauncesStat = FontFamily(fraunces(300, 30f))

    val SourceSans = FontFamily(sans(400), sans(600), sans(700))
}

/** Escala tipográfica da spec. [big] = opção "Texto grande" dos Ajustes. */
@Immutable
class SindTypography(val big: Boolean) {
    private fun s(normal: Int, grande: Int) = (if (big) grande else normal).sp

    val logoSplash = TextStyle(
        fontFamily = SindFonts.FrauncesDisplay, fontWeight = FontWeight(100),
        fontSize = 92.sp, lineHeight = 1.0.em, letterSpacing = (-0.02).em,
    )
    val logoBar = logoSplash.copy(fontSize = 30.sp)
    val logoJoin = logoSplash.copy(fontSize = 34.sp)

    val display = TextStyle(
        fontFamily = SindFonts.FrauncesDisplay, fontWeight = FontWeight(100),
        fontSize = s(34, 38), lineHeight = 1.1.em,
    )
    val title = TextStyle(
        fontFamily = SindFonts.FrauncesTitle, fontWeight = FontWeight(400),
        fontSize = s(28, 32), lineHeight = 1.15.em,
    )
    val heading = TextStyle(
        fontFamily = SindFonts.FrauncesHeading, fontWeight = FontWeight(400),
        fontSize = s(20, 24), lineHeight = 1.3.em,
    )
    val headingStrong = heading.copy(fontWeight = FontWeight(500))
    val quote = TextStyle(
        fontFamily = SindFonts.FrauncesQuote, fontWeight = FontWeight(400),
        fontSize = s(15, 18), lineHeight = 1.55.em,
    )
    val italic = TextStyle(
        fontFamily = SindFonts.FrauncesItalic, fontWeight = FontWeight(400),
        fontStyle = FontStyle.Italic, fontSize = s(17, 20), lineHeight = 1.4.em,
    )
    val stat = TextStyle(
        fontFamily = SindFonts.FrauncesStat, fontWeight = FontWeight(300),
        fontSize = 30.sp, lineHeight = 1.1.em,
    )

    val body = TextStyle(
        fontFamily = SindFonts.SourceSans, fontWeight = FontWeight.Normal,
        fontSize = s(17, 20), lineHeight = 1.45.em,
    )
    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)
    val small = body.copy(fontSize = s(15, 18))
    val smallStrong = small.copy(fontWeight = FontWeight.SemiBold)
    val caption = body.copy(fontSize = s(13, 15), lineHeight = 1.4.em)
    val captionStrong = caption.copy(fontWeight = FontWeight.SemiBold)
    /** CAIXA ALTA, letter-spacing 0,1em (FONTE, ASSUNTOS). */
    val label = body.copy(
        fontSize = s(12, 13), fontWeight = FontWeight.Bold,
        lineHeight = 1.2.em, letterSpacing = 0.1.em,
    )
}
