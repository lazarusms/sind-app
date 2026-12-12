package br.com.sind.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.sind.SindApplication
import br.com.sind.core.designsystem.CenteredMessage
import br.com.sind.core.designsystem.DotStyle
import br.com.sind.core.designsystem.HLine
import br.com.sind.core.designsystem.SindSpace
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.designsystem.StatusDot
import br.com.sind.core.model.Documento
import br.com.sind.core.model.StatusDocumento
import br.com.sind.core.model.TipoDocumento

/** Ordem da spec: convenção, regimento, atas da mais nova à mais antiga. */
fun ordenarDocumentos(docs: List<Documento>): List<Documento> =
    docs.sortedWith(
        compareBy<Documento> {
            when (it.tipo) {
                TipoDocumento.Convencao -> 0
                TipoDocumento.Regimento -> 1
                TipoDocumento.Ata -> 2
            }
        }.thenByDescending { it.data },
    )

/** 08 · Biblioteca de documentos. */
@Composable
fun LibraryScreen(onBack: () -> Unit, onMenu: () -> Unit) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val container = (LocalContext.current.applicationContext as SindApplication).container
    val docs by produceState<List<Documento>?>(null) { value = ordenarDocumentos(container.repository.documentos()) }

    Column(Modifier.fillMaxSize()) {
        SindTopBar(title = "Documentos", onBack = onBack, onMenu = onMenu)
        val lista = docs
        if (lista == null) {
            CenteredMessage("Carregando documentos…")
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = SindSpace.screen, vertical = 14.dp)) {
            item {
                Text(
                    "Residencial Jardim das Palmeiras (fictício) · ${lista.size} documentos",
                    style = t.caption, color = c.secondary,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            items(lista, key = { it.id }) { d -> DocumentRow(d) }
        }
    }
}

@Composable
private fun DocumentRow(d: Documento) {
    val c = SindTheme.colors
    val t = SindTheme.type
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                // Abrir o PDF na 1ª página: não implementado (precisa do backend).
                .clickable(role = Role.Button, enabled = d.status != StatusDocumento.Processando) {}
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(d.nome, style = t.bodyStrong, color = c.ink)
                Text(d.descricao, style = t.caption, color = c.secondary)
            }
            Spacer(Modifier.width(12.dp))
            StatusLabel(d.status)
        }
        HLine()
    }
}

/** Vigente é discreto (é o normal); só as exceções chamam atenção. */
@Composable
private fun StatusLabel(s: StatusDocumento) {
    val c = SindTheme.colors
    val (cor, estilo, texto, corTexto) = when (s) {
        StatusDocumento.Vigente -> Quad(c.success, DotStyle.Filled, "Vigente", c.secondary)
        StatusDocumento.RevogadoEmParte -> Quad(c.warning, DotStyle.Outline, "Revogado em parte", c.warning)
        StatusDocumento.Processando -> Quad(c.secondary, DotStyle.Outline, "Processando", c.secondary)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StatusDot(cor, estilo)
        Text(texto, style = t(), color = corTexto)
    }
}

@Composable
private fun t() = SindTheme.type.captionStrong

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
