package br.com.sind.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp

/**
 * Texto com o grifo de marca-texto da spec: fundo #F5D547, padding 1×3,
 * raio assimétrico 2/6/3/6 ("à mão") e quebra de linha clonando a decoração
 * (equivalente ao box-decoration-break: clone do CSS).
 */
@Composable
fun HighlightedText(
    text: String,
    highlight: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val c = SindTheme.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val start = if (highlight.isNotEmpty()) text.indexOf(highlight) else -1
    val end = if (start >= 0) start + highlight.length else -1
    val annotated = remember(text, start, end, c.onHighlight) {
        buildAnnotatedString {
            append(text)
            if (start >= 0) addStyle(SpanStyle(color = c.onHighlight), start, end)
        }
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val l = layout ?: return@drawBehind
            if (start >= 0) drawGrifo(l, start, end, c.highlight, style.fontSize.toPx())
        },
    )
}

private fun DrawScope.drawGrifo(l: TextLayoutResult, start: Int, end: Int, color: Color, fontPx: Float) {
    val padH = 3.dp.toPx()
    val padV = 1.dp.toPx()
    val tl = CornerRadius(2.dp.toPx())
    val tr = CornerRadius(6.dp.toPx())
    val br = CornerRadius(3.dp.toPx())
    val bl = CornerRadius(6.dp.toPx())
    val firstLine = l.getLineForOffset(start)
    val lastLine = l.getLineForOffset((end - 1).coerceAtLeast(start))
    for (line in firstLine..lastLine) {
        val s = maxOf(start, l.getLineStart(line))
        var e = minOf(end, l.getLineEnd(line, visibleEnd = true))
        // Não grifar espaço solto no fim da linha.
        while (e > s && l.layoutInput.text[e - 1].isWhitespace()) e--
        if (e <= s) continue
        val left = l.getBoundingBox(s).left
        val right = l.getBoundingBox(e - 1).right
        val top = l.getLineTop(line)
        val bottom = l.getLineBottom(line)
        // A altura de linha (1,45–1,55) inclui entrelinha; o grifo cobre só ~1,25em.
        val inset = ((bottom - top) - fontPx * 1.25f).coerceAtLeast(0f) / 2f
        val rect = Rect(left - padH, top + inset - padV, right + padH, bottom - inset + padV)
        val path = Path().apply { addRoundRect(RoundRect(rect, tl, tr, br, bl)) }
        drawPath(path, color)
    }
}

/** Citação com filete de 2 px à esquerda e padding-left 10 (cartão de fonte). */
@Composable
fun QuoteWithRule(text: String, highlight: String, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    Row(modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(c.ink))
        Spacer(Modifier.width(10.dp))
        HighlightedText(text, highlight, SindTheme.type.quote, c.ink)
    }
}
