package br.com.sind.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/* ---------------------------------------------------------------------------
 * Componentes da especificação (página "Componentes").
 * Interface plana: separação por borda e cor, sem sombras.
 * ------------------------------------------------------------------------- */

// ---------- Logo ----------

/** Logotipo "Sind." — o ponto amarelo tem 0,17em e fica 0,04em após o "d", apoiado na linha de base. */
@Composable
fun SindLogo(style: TextStyle, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    val density = LocalDensity.current
    val fontSize: TextUnit = style.fontSize
    val dot: Dp = with(density) { (fontSize * 0.17f).toDp() }
    val gap: Dp = with(density) { (fontSize * 0.04f).toDp() }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "Sind" },
    ) {
        Text("Sind", style = style, color = c.ink, modifier = Modifier.alignByBaseline())
        Spacer(Modifier.width(gap))
        Box(
            Modifier
                .alignBy { it.measuredHeight }
                .size(dot)
                .clip(CircleShape)
                .background(c.highlight),
        )
    }
}

// ---------- Barra superior ----------

@Composable
fun SindTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    onDocuments: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    backDescription: String = "Voltar",
) {
    val c = SindTheme.colors
    Column(modifier.fillMaxWidth().background(c.paper)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                .heightIn(min = SindSpace.touch),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null && title == null) {
                // Feature 003: voltar + logo (conversa com perguntas).
                IconButton44(SindIcons.ChevronLeft, backDescription, onBack)
                SindLogo(SindTheme.type.logoBar, Modifier.padding(start = 4.dp).weight(1f))
            } else if (onBack != null) {
                IconButton44(SindIcons.ChevronLeft, backDescription, onBack)
                Text(
                    title.orEmpty(), style = SindTheme.type.heading, color = c.ink,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    maxLines = 1,
                )
            } else {
                SindLogo(SindTheme.type.logoBar, Modifier.padding(start = 12.dp).weight(1f))
            }
            if (onDocuments != null) IconButton44(SindIcons.FileText, "Documentos", onDocuments)
            if (onMenu != null) IconButton44(SindIcons.Menu, "Menu", onMenu)
        }
        HLine()
    }
}

@Composable
fun IconButton44(icon: ImageVector, description: String, onClick: () -> Unit, size: Dp = 22.dp) {
    Box(
        Modifier
            .size(SindSpace.touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = SindTheme.colors.ink, modifier = Modifier.size(size))
    }
}

@Composable
fun HLine(modifier: Modifier = Modifier, color: Color = SindTheme.colors.line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

// ---------- Botões ----------

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = SindTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .fillMaxWidth()
            .height(SindSpace.buttonH)
            .alpha(if (!enabled) 0.4f else if (pressed) 0.85f else 1f)
            .clip(RoundedCornerShape(SindRadius.button))
            .background(c.ink)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = SindTheme.type.bodyStrong, color = c.paper)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    Box(
        modifier
            .heightIn(min = SindSpace.touch)
            .clip(RoundedCornerShape(SindRadius.small))
            .border(1.dp, c.lineStrong, RoundedCornerShape(SindRadius.small))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = SindTheme.type.smallStrong, color = c.ink)
    }
}

/** Botão de borda tracejada ("Escolher PDF"). */
@Composable
fun DashedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = SindTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(SindSpace.buttonH)
            .dashedBorder(c.lineStrong, SindRadius.field)
            .clip(RoundedCornerShape(SindRadius.field))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = SindTheme.type.bodyStrong, color = c.ink)
    }
}

fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}

// ---------- Campo ----------

@Composable
fun SindTextField(
    label: String,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    inputTransformation: InputTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    textStyle: TextStyle = SindTheme.type.body,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    minHeight: Dp = SindSpace.fieldH,
    trailing: (@Composable () -> Unit)? = null,
    supporting: (@Composable () -> Unit)? = null,
) {
    val c = SindTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        error != null -> c.warning
        focused -> c.ink
        else -> c.lineStrong
    }
    val borderWidth = if (focused || error != null) 1.5.dp else 1.dp
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Rótulo sempre visível acima do campo (não usar só placeholder).
        Text(label, style = SindTheme.type.smallStrong, color = c.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = minHeight)
                    .clip(RoundedCornerShape(SindRadius.field))
                    .background(c.card)
                    .border(borderWidth, borderColor, RoundedCornerShape(SindRadius.field))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    state = state,
                    inputTransformation = inputTransformation,
                    textStyle = textStyle.copy(color = c.ink),
                    lineLimits = lineLimits,
                    keyboardOptions = keyboardOptions,
                    onKeyboardAction = onKeyboardAction,
                    cursorBrush = SolidColor(c.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .semantics {
                            contentDescription = label
                            if (error != null) error(error)
                        },
                    decorator = { inner ->
                        if (state.text.isEmpty() && placeholder != null) {
                            Text(placeholder, style = textStyle, color = c.secondary)
                        }
                        inner()
                    },
                )
            }
            trailing?.invoke()
        }
        if (error != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(SindIcons.AlertCircle, null, tint = c.warning, modifier = Modifier.size(16.dp))
                Text(error, style = SindTheme.type.small, color = c.warning)
            }
        } else {
            supporting?.invoke()
        }
    }
}

// ---------- Seleção ----------

/** Controle segmentado: fundo bubble, opção ativa fundo card. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.bubble)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = SindSpace.touch)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) c.card else Color.Transparent)
                    .then(if (active) Modifier.border(1.dp, c.lineStrong, RoundedCornerShape(9.dp)) else Modifier)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(i) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = SindTheme.type.smallStrong, color = if (active) c.ink else c.secondary)
            }
        }
    }
}

/** Botões de bloco (A/B/C): selecionado = grifo + borda ink (não depender só do amarelo). */
@Composable
fun BlockButtons(options: List<String>, selected: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { b ->
            val active = b == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(SindRadius.field))
                    .background(if (active) c.highlight else c.card)
                    .border(if (active) 1.5.dp else 1.dp, if (active) c.onHighlight else c.lineStrong, RoundedCornerShape(SindRadius.field))
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(b) })
                    .semantics { contentDescription = "Bloco $b" },
                contentAlignment = Alignment.Center,
            ) {
                Text(b, style = SindTheme.type.bodyStrong, color = if (active) c.onHighlight else c.ink)
            }
        }
    }
}

/** Chip de assunto. Ativo = grifo + borda ink 1,5 + check (ajuste de contraste da spec). */
@Composable
fun TopicChip(text: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = SindTheme.colors
    Row(
        modifier
            .heightIn(min = SindSpace.touch)
            .clip(CircleShape)
            .background(if (active) c.highlight else c.card)
            .border(if (active) 1.5.dp else 1.dp, if (active) c.onHighlight else c.lineStrong, CircleShape)
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (active) Icon(SindIcons.Check, null, tint = c.onHighlight, modifier = Modifier.size(16.dp))
        Text(text, style = SindTheme.type.smallStrong, color = if (active) c.onHighlight else c.ink)
    }
}

/** Pílula de feedback (Ajudou / Não ajudou). */
@Composable
fun FeedbackPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = SindTheme.colors
    Box(
        Modifier
            .heightIn(min = SindSpace.touch)
            .clip(CircleShape)
            .background(if (selected) c.highlight else Color.Transparent)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) c.onHighlight else c.lineStrong, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = SindTheme.type.smallStrong, color = if (selected) c.onHighlight else c.ink)
    }
}

/** Linha de sugestão: 56, texto 17, chevron, divisória; pressionado = fundo bubble. */
@Composable
fun SuggestionRow(text: String, onClick: () -> Unit) {
    val c = SindTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(if (pressed) c.bubble else Color.Transparent)
                .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = SindTheme.type.body, color = c.ink, modifier = Modifier.weight(1f))
            Icon(SindIcons.ChevronRight, null, tint = c.secondary, modifier = Modifier.size(18.dp))
        }
        HLine()
    }
}

/** Linha com switch (60). A linha inteira é tocável. */
@Composable
fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = SindTheme.colors
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = SindTheme.type.bodyStrong, color = c.ink)
                Text(description, style = SindTheme.type.caption, color = c.secondary)
            }
            Spacer(Modifier.width(12.dp))
            SindSwitch(checked)
        }
        HLine()
    }
}

@Composable
private fun SindSwitch(checked: Boolean) {
    val c = SindTheme.colors
    Box(
        Modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .background(if (checked) c.highlight else c.bubble)
            .border(1.dp, if (checked) c.onHighlight else c.lineStrong, CircleShape)
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(if (checked) c.onHighlight else c.ink))
    }
}

/** Linha de link simples (Ajustes). */
@Composable
fun LinkRow(text: String, onClick: () -> Unit, color: Color = SindTheme.colors.ink) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = SindTheme.type.bodyStrong, color = color, modifier = Modifier.weight(1f))
        }
        HLine()
    }
}

// ---------- Rótulos e status ----------

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = SindTheme.colors.ink) {
    Text(text.uppercase(), style = SindTheme.type.label, color = color, modifier = modifier.semantics { heading() })
}

/** Selo pequeno (ex.: FICTÍCIO). */
@Composable
fun Badge(text: String) {
    val c = SindTheme.colors
    Text(
        text.uppercase(),
        style = SindTheme.type.label.copy(fontSize = SindTheme.type.caption.fontSize * 0.85f),
        color = c.secondary,
        modifier = Modifier
            .border(1.dp, c.lineStrong, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

enum class DotStyle { Filled, Outline }

@Composable
fun StatusDot(color: Color, style: DotStyle, size: Dp = 8.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (style == DotStyle.Filled) Modifier.background(color)
                else Modifier.border(1.5.dp, color, CircleShape),
            ),
    )
}

@Composable
fun CenteredMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = SindTheme.type.body, color = SindTheme.colors.secondary, textAlign = TextAlign.Center)
    }
}
