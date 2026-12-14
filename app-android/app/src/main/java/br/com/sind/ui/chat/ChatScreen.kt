package br.com.sind.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.sind.core.designsystem.Badge
import br.com.sind.core.designsystem.HLine
import br.com.sind.core.designsystem.SectionLabel
import br.com.sind.core.designsystem.SindIcons
import br.com.sind.core.designsystem.SindRadius
import br.com.sind.core.designsystem.SindSpace
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.designsystem.SuggestionRow
import br.com.sind.core.designsystem.TopicChip
import br.com.sind.core.model.Fonte
import br.com.sind.core.model.Unidade
import br.com.sind.core.validation.Pergunta
import br.com.sind.core.validation.SemQuebraDeLinha
import br.com.sind.ui.sindViewModel
import java.time.LocalTime

/** 03 · Início (chat vazio) + conversa (04, 05 e 06 aparecem como turnos). */
@Composable
fun ChatScreen(
    unidade: Unidade?,
    onOpenSource: (Fonte) -> Unit,
    onDocuments: () -> Unit,
    onMenu: () -> Unit,
) {
    val vm = sindViewModel { ChatViewModel(it.repository) }
    val s by vm.state.collectAsStateWithLifecycle()
    val c = SindTheme.colors
    val listState = rememberLazyListState()

    // Rola até o fim quando chega pergunta nova ou o turno muda de estado.
    val ultimo = s.turnos.lastOrNull()
    LaunchedEffect(s.turnos.size, ultimo?.estado?.let { it::class }) {
        if (s.turnos.isNotEmpty()) listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // Feature 003: com perguntas na conversa, "Voltar ao início" (botão e voltar do Android).
        val temConversa = s.turnos.isNotEmpty()
        BackHandler(enabled = temConversa) { vm.voltarAoInicio() }
        SindTopBar(
            onBack = if (temConversa) vm::voltarAoInicio else null,
            backDescription = "Voltar ao início",
            onDocuments = onDocuments,
            onMenu = onMenu,
        )

        BoxWithConstraints(Modifier.weight(1f)) {
            val largura = maxWidth
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = SindSpace.screen, vertical = SindSpace.gap),
                verticalArrangement = Arrangement.spacedBy(SindSpace.gap),
            ) {
                if (s.turnos.isEmpty()) {
                    item(key = "home") {
                        HomeContent(
                            unidade = unidade,
                            state = s,
                            onAssunto = vm::onAssunto,
                            onPergunta = vm::perguntar,
                            onDocuments = onDocuments,
                        )
                    }
                } else {
                    item(key = "contexto") { CondoLine(unidade) }
                }
                items(s.turnos, key = { it.id }) { turno ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        UserBubble(turno.pergunta, largura - SindSpace.screen * 2)
                        when (val e = turno.estado) {
                            is EstadoTurno.Consultando -> ConsultingBlock(e.documentos)
                            is EstadoTurno.Respondido -> AnswerBlock(
                                resposta = e.resposta,
                                feedback = e.feedback,
                                onOpenSource = onOpenSource,
                                onFeedback = { vm.feedback(turno, it) },
                            )
                            is EstadoTurno.SemResposta -> NoAnswerBlock(e) { vm.enviarAoSindico(turno) }
                            is EstadoTurno.Recusado -> RefusalBlock(e.motivo, e.mensagem)
                            is EstadoTurno.Erro -> ErrorBlock(e.mensagem) { vm.tentarDeNovo(turno) }
                        }
                    }
                }
            }
        }

        AskBar(
            state = vm.entradaField,
            value = s.entrada,
            onSend = vm::enviar,
            canSend = s.podeEnviar,
            busy = s.ocupado,
            error = s.erroEntrada,
            showCounter = s.mostrarContador,
        )
    }
}

@Composable
private fun CondoLine(unidade: Unidade?) {
    val c = SindTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            unidade?.condominio?.nome ?: "Residencial Jardim das Palmeiras",
            style = SindTheme.type.caption, color = c.secondary,
        )
        Badge("Fictício")
    }
}

@Composable
private fun HomeContent(
    unidade: Unidade?,
    state: ChatUiState,
    onAssunto: (Int) -> Unit,
    onPergunta: (String) -> Unit,
    onDocuments: () -> Unit,
) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val saudacao = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Bom dia"
            in 12..17 -> "Boa tarde"
            else -> "Boa noite"
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(SindSpace.gap)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CondoLine(unidade)
            Text("$saudacao, apto ${unidade?.apto ?: "302"}.", style = t.display, color = c.ink)
            Text("Pergunte sobre as regras do prédio. Eu respondo com a fonte.", style = t.small, color = c.secondary)
        }

        // Linha de documentos carregados.
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(SindRadius.field))
                .border(1.dp, c.line, RoundedCornerShape(SindRadius.field))
                .clickable(role = Role.Button, onClickLabel = "Ver documentos", onClick = onDocuments)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(SindIcons.Check, null, tint = c.success, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Regimento 2024 · Convenção · 6 atas", style = t.small, color = c.ink, modifier = Modifier.weight(1f))
            Text("ver", style = t.smallStrong, color = c.secondary)
        }

        if (state.assuntos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Assuntos", color = c.secondary)
                TopicChips(state.assuntos.map { it.nome }, state.assuntoAtivo, onAssunto) { nome, ativo, onClick ->
                    TopicChip(nome, ativo, onClick)
                }
            }
            Column {
                HLine()
                state.assuntos.getOrNull(state.assuntoAtivo)?.sugestoes?.forEach { q ->
                    SuggestionRow(q) { onPergunta(q) }
                }
            }
        }
    }
}

/** Barra de pergunta fixa na base (sobe com o teclado). */
@Composable
private fun AskBar(
    state: TextFieldState,
    value: String,
    onSend: () -> Unit,
    canSend: Boolean,
    busy: Boolean,
    error: String?,
    showCounter: Boolean,
) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(Modifier.fillMaxWidth().background(c.paper)) {
        HLine()
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = SindSpace.inputH)
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.card)
                        .border(if (error != null) 1.5.dp else 1.dp, if (error != null) c.warning else c.lineStrong, RoundedCornerShape(24.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        state = state,
                        // Deixa passar um pouco do limite para o contador mostrar o excesso.
                        inputTransformation = SemQuebraDeLinha.then(InputTransformation.maxLengthTrim(Pergunta.MAX + 50)),
                        textStyle = t.body.copy(color = c.ink),
                        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                        cursorBrush = SolidColor(c.ink),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send,
                        ),
                        onKeyboardAction = { onSend() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "Pergunte sobre uma regra"
                                if (error != null) error(error)
                            },
                        decorator = { inner ->
                            if (value.isEmpty()) Text("Pergunte sobre uma regra…", style = t.body, color = c.secondary)
                            inner()
                        },
                    )
                }
                Box(
                    Modifier
                        .size(SindSpace.inputH)
                        .alpha(if (canSend) 1f else 0.4f)
                        .clip(CircleShape)
                        .background(c.ink)
                        .clickable(enabled = !busy, role = Role.Button, onClickLabel = "Enviar pergunta", onClick = onSend),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SindIcons.ArrowUp, "Enviar pergunta", tint = c.paper, modifier = Modifier.size(20.dp))
                }
            }
            if (error != null || showCounter) {
                Row(Modifier.padding(horizontal = 6.dp)) {
                    Text(error.orEmpty(), style = t.caption, color = c.warning, modifier = Modifier.weight(1f))
                    if (showCounter) {
                        val excedeu = value.length > Pergunta.MAX
                        Text(
                            "${value.length}/${Pergunta.MAX}", style = t.caption,
                            color = if (excedeu) c.warning else c.secondary,
                        )
                    }
                }
            }
        }
    }
}
