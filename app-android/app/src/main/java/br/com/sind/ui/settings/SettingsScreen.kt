package br.com.sind.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import br.com.sind.core.designsystem.LinkRow
import br.com.sind.core.designsystem.SindRadius
import br.com.sind.core.designsystem.SindSpace
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.designsystem.SindTopBar
import br.com.sind.core.designsystem.SwitchRow
import br.com.sind.data.AppSettings

/** 09 · Ajustes (menu). */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onDocuments: () -> Unit,
    onLargeText: (Boolean) -> Unit,
    onDarkMode: (Boolean) -> Unit,
    onSindico: () -> Unit,
    onLeave: () -> Unit,
) {
    val c = SindTheme.colors
    val t = SindTheme.type
    val u = settings.unidade
    var confirmarSaida by rememberSaveable { mutableStateOf(false) }
    val dark = settings.darkMode ?: isSystemInDarkTheme()

    Column(Modifier.fillMaxSize()) {
        SindTopBar(title = "Ajustes", onBack = onBack, onDocuments = onDocuments)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SindSpace.screen, vertical = SindSpace.gap),
            verticalArrangement = Arrangement.spacedBy(SindSpace.gap),
        ) {
            if (u != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(SindRadius.card))
                        .background(c.card)
                        .border(1.dp, c.line, RoundedCornerShape(SindRadius.card))
                        .padding(16.dp),
                ) {
                    Text(u.condominio.nome, style = t.bodyStrong, color = c.ink)
                    Text(
                        "Bloco ${u.bloco} · Apto ${u.apto} · ${u.perfil.rotulo}" + if (u.isSindico) " · Síndico" else "",
                        style = t.small, color = c.secondary,
                    )
                }
            }
            Column {
                SwitchRow("Texto grande", "Letras maiores em todo o app", settings.largeText, onLargeText)
                SwitchRow(
                    "Modo escuro",
                    if (settings.darkMode == null) "Seguindo o sistema" else "Papel escuro, o grifo continua",
                    dark, onDarkMode,
                )
                LinkRow("Documentos do condomínio", onDocuments)
                // Só síndico/administradora vê a Área do síndico.
                if (u?.isSindico == true) LinkRow("Área do síndico", onSindico)
                LinkRow("Sair do condomínio", { confirmarSaida = true }, color = c.warning)
            }
        }
    }

    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            containerColor = c.card,
            title = { Text("Sair do condomínio?", style = t.heading, color = c.ink) },
            text = { Text("Para voltar, você vai precisar do código de convite de novo.", style = t.body, color = c.ink) },
            confirmButton = {
                TextButton(onClick = { confirmarSaida = false; onLeave() }) {
                    Text("Sair", style = t.bodyStrong, color = c.warning)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSaida = false }) {
                    Text("Cancelar", style = t.bodyStrong, color = c.ink)
                }
            },
        )
    }
}
