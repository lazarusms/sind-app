package br.com.sind.ui.source

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import br.com.sind.SindApplication
import br.com.sind.core.designsystem.CenteredMessage
import br.com.sind.core.designsystem.HLine
import br.com.sind.core.designsystem.HighlightedText
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.model.Artigo
import androidx.compose.ui.platform.LocalContext

/** 07 · Visualizador de fonte: o artigo em "papel", com o trecho grifado. */
@Composable
fun SourceViewerScreen(
    fonteId: String,
    grifo: String,
    onBack: () -> Unit,
    onDocuments: () -> Unit,
    onMenu: () -> Unit,
) {
    val c = SindTheme.colors
    val repo = (LocalContext.current.applicationContext as SindApplication).container.repository
    val artigo by produceState<Result<Artigo?>?>(null, fonteId) { value = runCatching { repo.artigo(fonteId)?.let { a -> if (grifo in a.citado) a.copy(grifo = grifo) else a } } }
    var aba by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        SindTopBar(title = "Documento", onBack = onBack, onDocuments = onDocuments, onMenu = onMenu)
        Tabs(aba) { aba = it }
        Box(Modifier.weight(1f).fillMaxWidth().background(c.desk)) {
            when (val r = artigo) {
                null -> CenteredMessage("Abrindo documento…")
                else -> {
                    val a = r.getOrNull()
                    if (a == null) {
                        CenteredMessage("Não consegui abrir este trecho.")
                    } else {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                            Sheet(a, anterior = aba == 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    val c = SindTheme.colors
    Row(Modifier.fillMaxWidth().background(c.paper).selectableGroup()) {
        listOf("Texto vigente", "Texto anterior").forEachIndexed { i, label ->
            val active = i == selected
            Column(
                Modifier
                    .weight(1f)
                    .selectable(active, role = Role.Tab) { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().heightIn(min = 41.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = SindTheme.type.smallStrong, color = if (active) c.ink else c.secondary)
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(if (active) c.highlight else Color.Transparent))
            }
        }
    }
    HLine()
}

/** Folha sempre clara (docPaper), raio 2, sombra 0 1 3 /12% + 0 8 24 /6%. */
@Composable
private fun Sheet(a: Artigo, anterior: Boolean) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val shape = RoundedCornerShape(2.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .dropShadow(shape, Shadow(radius = 3.dp, offset = DpOffset(0.dp, 1.dp), color = Color.Black.copy(alpha = 0.12f)))
            .dropShadow(shape, Shadow(radius = 24.dp, offset = DpOffset(0.dp, 8.dp), color = Color.Black.copy(alpha = 0.06f)))
            .background(c.docPaper, shape)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text(a.documento, style = t.caption, color = c.docSecondary, modifier = Modifier.weight(1f))
                Text("Página ${a.pagina}", style = t.caption, color = c.docSecondary)
            }
            HLine(color = c.docLine)
        }
        Text(a.titulo, style = t.headingStrong, color = c.docInk)
        a.contexto.forEach { Text(it, style = t.quote, color = c.docText2) }

        if (!anterior) {
            HighlightedText(a.citado, a.grifo, t.quote, c.docInk)
        } else {
            val v = a.versaoAnterior
            if (v == null) {
                Text(
                    "Este trecho não tem versão anterior: está igual desde a aprovação.",
                    style = t.small, color = c.docText2,
                )
            } else {
                Text(
                    v.texto,
                    style = t.quote.copy(textDecoration = TextDecoration.LineThrough),
                    // Sempre o warning do modo claro: a folha é clara nos dois modos.
                    color = Color(0xFFA4532A),
                )
                Text(v.nota, style = t.caption, color = c.docSecondary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HLine(color = c.docLine)
            Row {
                Text(a.rodapeArtigo, style = t.caption, color = c.docSecondary, modifier = Modifier.weight(1f))
                Text("Atualizado em ${a.atualizadoEm}", style = t.caption, color = c.docSecondary)
            }
        }
    }
}
