package br.com.sind.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.sind.core.designsystem.DotStyle
import br.com.sind.core.designsystem.FeedbackPill
import br.com.sind.core.designsystem.PrimaryButton
import br.com.sind.core.designsystem.QuoteWithRule
import br.com.sind.core.designsystem.SecondaryButton
import br.com.sind.core.designsystem.SectionLabel
import br.com.sind.core.designsystem.SindIcons
import br.com.sind.core.designsystem.SindRadius
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.StatusDot
import br.com.sind.core.designsystem.dashedBorder
import br.com.sind.core.model.DocumentoConsultado
import br.com.sind.core.model.EstadoLeitura
import br.com.sind.core.model.Fonte
import br.com.sind.core.model.Resposta

/** Bolha do morador: à direita, máx. 85%, raio 16 16 4 16. */
@Composable
fun UserBubble(text: String, maxWidth: androidx.compose.ui.unit.Dp) {
    val c = SindTheme.colors
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text,
            style = SindTheme.type.body,
            color = c.ink,
            modifier = Modifier
                .widthIn(max = maxWidth * 0.85f)
                .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                .background(c.bubble)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/** 04 · Consultando documentos (região viva para leitor de tela). */
@Composable
fun ConsultingBlock(documentos: List<DocumentoConsultado>) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(
        Modifier
            .fillMaxWidth()
            .dashedBorder(c.lineStrong, SindRadius.card)
            .padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Consultando documentos…", style = t.italic, color = c.ink)
        if (documentos.isEmpty()) {
            Text("Procurando os trechos mais relevantes…", style = t.caption, color = c.secondary)
        }
        documentos.forEach { d ->
            val (cor, estilo, rotulo) = when (d.estado) {
                EstadoLeitura.Lido -> Triple(c.success, DotStyle.Filled, "lido")
                EstadoLeitura.Lendo -> Triple(c.highlight, DotStyle.Filled, "lendo…")
                EstadoLeitura.NaFila -> Triple(c.lineStrong, DotStyle.Outline, "na fila")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(cor, estilo, size = 10.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    d.nome, style = t.small,
                    color = if (d.estado == EstadoLeitura.NaFila) c.secondary else c.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(rotulo, style = t.caption, color = c.secondary)
            }
        }
    }
}

/** 05 · Resposta com fonte. */
@Composable
fun AnswerBlock(
    resposta: Resposta,
    feedback: Feedback?,
    onOpenSource: (Fonte) -> Unit,
    onFeedback: (Feedback) -> Unit,
) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(resposta.abertura, style = t.headingStrong, color = c.ink)
            Text(resposta.frase, style = t.body, color = c.ink)
        }
        resposta.fontes.forEach { SourceCard(it, onOpenSource) }

        resposta.alteracao?.let { alt ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SindIcons.AlertCircle, null, tint = c.warning, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Text(
                    "Regra alterada pela ${alt.ata}. Antes: ${alt.antes}.",
                    style = t.small, color = c.warning,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeedbackPill("Ajudou", feedback == Feedback.Ajudou) { onFeedback(Feedback.Ajudou) }
                FeedbackPill("Não ajudou", feedback == Feedback.NaoAjudou) { onFeedback(Feedback.NaoAjudou) }
            }
            when (feedback) {
                Feedback.NaoAjudou -> Text("Vou avisar o síndico.", style = t.small, color = c.secondary)
                Feedback.Ajudou -> Text("Obrigado pelo retorno.", style = t.small, color = c.secondary)
                null -> Unit
            }
        }
    }
}

/** Cartão de fonte. Leitor de tela: "Fonte: Regimento Interno 2024, Artigo 14, parágrafo 2º. Trecho: …". */
@Composable
fun SourceCard(fonte: Fonte, onOpenSource: (Fonte) -> Unit) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SindRadius.card))
            .background(c.card)
            .border(1.dp, c.line, RoundedCornerShape(SindRadius.card))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.clearAndSetSemantics { contentDescription = descricaoFalada(fonte) }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Fonte", Modifier.weight(1f), color = c.secondary)
                Text("Atualizado em ${fonte.atualizadoEm}", style = t.caption, color = c.secondary)
            }
            Column {
                Text(fonte.documento, style = t.bodyStrong, color = c.ink)
                Text("${fonte.artigo} · Página ${fonte.pagina}", style = t.small, color = c.secondary)
            }
            QuoteWithRule(fonte.trecho, fonte.grifo)
        }
        Text(
            "Ver no documento",
            style = t.smallStrong.copy(textDecoration = TextDecoration.Underline),
            color = c.ink,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(role = Role.Button) { onOpenSource(fonte) }
                .padding(vertical = 10.dp),
        )
    }
}

private fun descricaoFalada(f: Fonte): String {
    val artigo = f.artigo
        .replace("Art.", "Artigo")
        .replace("§", "parágrafo ")
    return "Fonte: ${f.documento}, $artigo, página ${f.pagina}. Trecho: ${f.trecho}"
}

/** 06 · Sem resposta. */
@Composable
fun NoAnswerBlock(
    estado: EstadoTurno.SemResposta,
    onSend: () -> Unit,
) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Não encontrei isso nos documentos do condomínio.", style = t.headingStrong, color = c.ink)
        Text(
            "Prefiro não adivinhar. O síndico pode responder e, se virar regra, ela entra aqui com a fonte.",
            style = t.body, color = c.ink,
        )
        if (estado.procurados.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SindRadius.card))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(SindRadius.card))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionLabel("Onde procurei", color = c.secondary)
                estado.procurados.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(SindIcons.Check, null, tint = c.secondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(p.nome, style = t.small, color = c.ink, modifier = Modifier.weight(1f))
                        Text(p.detalhe, style = t.caption, color = c.secondary)
                    }
                }
            }
        }
        when (estado.envio) {
            EnvioSindico.NaoEnviado -> PrimaryButton("Enviar pergunta ao síndico", onSend)
            EnvioSindico.Enviando -> PrimaryButton("Enviando…", onSend, enabled = false)
            EnvioSindico.Enviado -> Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SindRadius.card))
                    .border(1.5.dp, c.success, RoundedCornerShape(SindRadius.card))
                    .padding(14.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(SindIcons.Check, null, tint = c.success, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Text(
                    "Enviada ao síndico. A resposta chega aqui, nesta conversa.",
                    style = t.small, color = c.ink,
                )
            }
        }
    }
}

/** Título curto por motivo de recusa (spec 002 › Clarifications). */
fun tituloRecusa(motivo: String): String = when (motivo) {
    "fora_de_escopo" -> "Esse assunto fica fora das regras do condomínio."
    "dado_de_terceiro" -> "Informações de outros moradores ficam protegidas."
    "manipulacao" -> "Aqui eu só falo das regras do condomínio."
    else -> "Não posso responder isso."
}

/**
 * Pergunta recusada pelo porteiro do backend (feature 002). Título em Fraunces 20 +
 * a mensagem do backend; sem botão de enviar ao síndico. Região viva para o leitor de tela.
 */
@Composable
fun RefusalBlock(motivo: String, mensagem: String) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(tituloRecusa(motivo), style = t.headingStrong, color = c.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(SindIcons.AlertCircle, null, tint = c.secondary, modifier = Modifier.padding(top = 2.dp).size(18.dp))
            Text(mensagem, style = t.body, color = c.ink)
        }
    }
}

@Composable
fun ErrorBlock(mensagem: String, onRetry: () -> Unit) {
    val c = SindTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(SindIcons.AlertCircle, null, tint = c.warning, modifier = Modifier.padding(top = 2.dp).size(18.dp))
            Text(mensagem, style = SindTheme.type.body, color = c.ink)
        }
        SecondaryButton("Tentar de novo", onRetry)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicChips(nomes: List<String>, ativo: Int, onSelect: (Int) -> Unit, chip: @Composable (String, Boolean, () -> Unit) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        nomes.forEachIndexed { i, n -> chip(n, i == ativo) { onSelect(i) } }
    }
}

@Composable
fun FillBox(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) { content() }
