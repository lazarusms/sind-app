package br.com.sind.ui.documento

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.sind.SindApplication
import br.com.sind.core.designsystem.CenteredMessage
import br.com.sind.core.designsystem.HLine
import br.com.sind.core.designsystem.HighlightedText
import br.com.sind.core.designsystem.SecondaryButton
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.model.BlocoDocumento
import br.com.sind.core.model.DocumentoCompleto

/** Artigo-pai de uma referência: "Art. 14, § 2º" → "Art. 14". */
internal fun artigoPai(ref: String): String = ref.substringBefore(",").trim()

/**
 * Feature 003: quais blocos marcar como "Trecho citado". Referência exata quando existe;
 * senão, todos os blocos do mesmo artigo/item.
 */
internal fun blocosCitados(blocos: List<BlocoDocumento>, artigo: String): Set<Int> {
    val exatos = blocos.indices.filter { blocos[it].ref == artigo }
    if (exatos.isNotEmpty()) return exatos.toSet()
    val pai = artigoPai(artigo)
    return blocos.indices.filter { artigoPai(blocos[it].ref) == pai }.toSet()
}

/** Primeiro bloco do artigo citado (para mostrar o caput junto do parágrafo), ou -1. */
internal fun indiceDeRolagem(blocos: List<BlocoDocumento>, artigo: String): Int {
    val pai = artigoPai(artigo)
    return blocos.indexOfFirst { artigoPai(it.ref) == pai }
}

/** Feature 003: o documento inteiro (folha clara), aberto e rolado no artigo citado. */
@Composable
fun DocumentReaderScreen(
    documentoId: String,
    artigo: String,
    grifo: String,
    onBack: () -> Unit,
    onMenu: () -> Unit,
) {
    val c = SindTheme.colors
    val repo = (LocalContext.current.applicationContext as SindApplication).container.repository
    var tentativa by rememberSaveable { mutableIntStateOf(0) }
    val estado by produceState<Result<DocumentoCompleto?>?>(null, documentoId, tentativa) {
        value = runCatching { repo.documentoCompleto(documentoId) }
    }

    Column(Modifier.fillMaxSize()) {
        SindTopBar(title = "Documento", onBack = onBack, onMenu = onMenu)
        Box(Modifier.weight(1f).fillMaxWidth().background(c.desk)) {
            val r = estado
            val doc = r?.getOrNull()
            when {
                r == null -> CenteredMessage("Abrindo documento…")
                doc == null -> Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CenteredMessage("Não consegui abrir o documento.")
                    SecondaryButton("Tentar de novo", { tentativa++ })
                }
                else -> Folha(doc, artigo, grifo)
            }
        }
    }
}

@Composable
private fun Folha(doc: DocumentoCompleto, artigo: String, grifo: String) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val citados = remember(doc, artigo) { blocosCitados(doc.blocos, artigo) }
    val alvo = remember(doc, artigo) { indiceDeRolagem(doc.blocos, artigo) }
    val lista = rememberLazyListState()
    // +1 pelo cabeçalho do documento.
    LaunchedEffect(doc.id, alvo) { if (alvo >= 0) lista.scrollToItem(alvo + 1) }

    LazyColumn(
        state = lista,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .background(c.docPaper),
    ) {
        item(key = "cabecalho") {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(doc.documento, style = t.headingStrong, color = c.docInk, modifier = Modifier.semantics { heading() })
                Text("${rotuloTipo(doc.tipo)} · ${doc.data}", style = t.caption, color = c.docSecondary)
                HLine(color = c.docLine)
            }
        }
        itemsIndexed(doc.blocos, key = { i, b -> "$i-${b.ref}" }) { i, b ->
            val novaPagina = i == 0 || doc.blocos[i - 1].pagina != b.pagina
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                if (novaPagina) {
                    Text(
                        "Página ${b.pagina}", style = t.caption, color = c.docSecondary,
                        modifier = Modifier.padding(top = if (i == 0) 0.dp else 14.dp, bottom = 8.dp),
                    )
                }
                if (i in citados) BlocoCitado(b, grifo) else BlocoComum(b)
            }
        }
        item(key = "fim") { Box(Modifier.height(32.dp)) }
    }
}

@Composable
private fun BlocoComum(b: BlocoDocumento) {
    Text(
        b.texto, style = SindTheme.type.quote, color = SindTheme.colors.docText2,
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

/** Trecho citado: faixa lateral + rótulo (não depende só da cor) + grifo amarelo. */
@Composable
private fun BlocoCitado(b: BlocoDocumento, grifo: String) {
    val c = SindTheme.colors
    Row(Modifier.padding(vertical = 8.dp).height(IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(c.docInk))
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("TRECHO CITADO", style = SindTheme.type.label, color = c.docSecondary)
            HighlightedText(b.texto, grifo, SindTheme.type.quote, c.docInk)
        }
    }
}

private fun rotuloTipo(tipo: String) = when (tipo) {
    "convencao" -> "Convenção"
    "regimento" -> "Regimento interno"
    "ata" -> "Ata de assembleia"
    else -> tipo
}
