package br.com.sind.ui.sindico

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.sind.core.designsystem.DashedButton
import br.com.sind.core.designsystem.DotStyle
import br.com.sind.core.designsystem.HLine
import br.com.sind.core.designsystem.SecondaryButton
import br.com.sind.core.designsystem.SindIcons
import br.com.sind.core.designsystem.SindRadius
import br.com.sind.core.designsystem.SindSpace
import br.com.sind.core.designsystem.SindTextField
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.designsystem.StatusDot
import br.com.sind.core.model.PerguntaPendente
import br.com.sind.core.model.ResumoSemana
import br.com.sind.core.validation.RespostaSindico
import br.com.sind.data.EtapaEnvio
import br.com.sind.ui.sindViewModel

/** 10 · Área do síndico. */
@Composable
fun SindicoScreen(onBack: () -> Unit, onDocuments: () -> Unit, onMenu: () -> Unit) {
    val vm = sindViewModel { SindicoViewModel(it.repository, it.pdfInspector) }
    val s by vm.state.collectAsStateWithLifecycle()
    val pendentes by vm.pendentes.collectAsStateWithLifecycle()
    val c = SindTheme.colors
    val t = SindTheme.type
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.onPdfEscolhido(it) }

    Column(Modifier.fillMaxSize()) {
        SindTopBar(title = "Área do síndico", onBack = onBack, onDocuments = onDocuments, onMenu = onMenu)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SindSpace.screen, vertical = SindSpace.gap),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Card {
                Text("Enviar documento", style = t.heading, color = c.ink)
                DashedButton("Escolher PDF", onClick = { picker.launch(arrayOf("application/pdf")) }, icon = SindIcons.Upload)
                Text("Atas, regimento, convenção ou regras de áreas comuns. PDF até 20 MB.", style = t.caption, color = c.secondary)
                s.erroArquivo?.let { erro ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(SindIcons.AlertCircle, null, tint = c.warning, modifier = Modifier.padding(top = 2.dp).height(16.dp))
                        Text(erro, style = t.small, color = c.warning)
                    }
                }
                s.envio?.let { Progresso(it) }
                if (s.envio == null) {
                    Text(
                        "Simular com exemplo",
                        style = t.smallStrong.copy(textDecoration = TextDecoration.Underline),
                        color = c.ink,
                        modifier = Modifier.heightIn(min = 44.dp).clickable(role = Role.Button, onClick = vm::simularEnvio).padding(vertical = 12.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sem resposta", style = t.heading, color = c.ink)
                if (pendentes.isEmpty()) {
                    Text("Nenhuma pergunta pendente.", style = t.small, color = c.secondary)
                }
                pendentes.forEach { p -> PendenteRow(p) { vm.abrirResposta(p) } }
            }

            s.resumo?.let { Resumo(it) }
        }
    }

    s.respondendo?.let { r ->
        AlertDialog(
            onDismissRequest = { if (!r.enviando) vm.fecharResposta() },
            containerColor = c.card,
            title = { Text("Responder morador", style = t.heading, color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("“${r.pendente.texto}”", style = t.italic, color = c.secondary)
                    SindTextField(
                        label = "Sua resposta",
                        state = vm.respostaField,
                        inputTransformation = InputTransformation.maxLengthTrim(RespostaSindico.MAX + 50),
                        placeholder = "Escreva a resposta para os moradores…",
                        error = r.erro,
                        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 6),
                        minHeight = 120.dp,
                        supporting = {
                            Text("${vm.respostaField.text.length}/${RespostaSindico.MAX}", style = t.caption, color = c.secondary)
                        },
                    )
                    Text("Anexar como regra/ata: tela a definir.", style = t.caption, color = c.secondary)
                }
            },
            confirmButton = {
                TextButton(onClick = vm::enviarResposta, enabled = !r.enviando) {
                    Text(if (r.enviando) "Enviando…" else "Enviar", style = t.bodyStrong, color = c.ink)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::fecharResposta, enabled = !r.enviando) {
                    Text("Cancelar", style = t.bodyStrong, color = c.secondary)
                }
            },
        )
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val c = SindTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SindRadius.card))
            .background(c.card)
            .border(1.dp, c.line, RoundedCornerShape(SindRadius.card))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun Progresso(e: Envio) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val etapas = listOf(
        EtapaEnvio.Lendo to "Lendo o PDF (${e.paginas} páginas)",
        EtapaEnvio.Dividindo to "Dividindo em trechos (1 trecho por artigo)",
        EtapaEnvio.Indexado to "Indexado",
    )
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(e.nome, style = t.smallStrong, color = c.ink)
        etapas.forEach { (etapa, rotulo) ->
            val feito = etapa.ordinal < e.etapa.ordinal || e.etapa == EtapaEnvio.Indexado
            val atual = etapa == e.etapa && e.etapa != EtapaEnvio.Indexado
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    feito -> StatusDot(c.success, DotStyle.Filled, 12.dp)
                    atual -> StatusDot(c.highlight, DotStyle.Filled, 12.dp)
                    else -> StatusDot(c.lineStrong, DotStyle.Outline, 12.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(rotulo, style = t.small, color = if (feito || atual) c.ink else c.secondary, modifier = Modifier.weight(1f))
                Text(
                    when { feito -> "feito"; atual -> "em andamento"; else -> "" },
                    style = t.caption, color = c.secondary,
                )
            }
        }
    }
}

@Composable
private fun PendenteRow(p: PerguntaPendente, onResponder: () -> Unit) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.texto, style = t.body, color = c.ink)
                Text(
                    "${p.moradores} ${if (p.moradores == 1) "morador" else "moradores"} · ${p.quando}",
                    style = t.caption, color = c.secondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            SecondaryButton("Responder", onResponder)
        }
        HLine()
    }
}

@Composable
private fun Resumo(r: ResumoSemana) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Últimos 7 dias", style = t.heading, color = c.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(r.perguntas, "perguntas", Modifier.weight(1f))
            Stat(r.comFonte, "com fonte", Modifier.weight(1f))
            Stat(r.semResposta, "sem resposta", Modifier.weight(1f))
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            r.assuntos.forEach { (nome, frac) ->
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "$nome: ${(frac * 100).toInt()}%" },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(nome, style = t.small, color = c.ink)
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.bubble)) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(c.ink))
                    }
                }
            }
        }
        Text("Números fictícios.", style = t.caption, color = c.secondary)
    }
}

@Composable
private fun Stat(n: Int, label: String, modifier: Modifier) {
    val c = SindTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(SindRadius.field))
            .border(1.dp, c.line, RoundedCornerShape(SindRadius.field))
            .padding(12.dp),
    ) {
        Text("$n", style = SindTheme.type.stat, color = c.ink)
        Text(label, style = SindTheme.type.caption, color = c.secondary)
    }
}
