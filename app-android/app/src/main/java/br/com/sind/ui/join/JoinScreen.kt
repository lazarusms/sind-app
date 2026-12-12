package br.com.sind.ui.join

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.sind.core.designsystem.BlockButtons
import br.com.sind.core.designsystem.Segmented
import br.com.sind.core.designsystem.PrimaryButton
import br.com.sind.core.designsystem.SindIcons
import br.com.sind.core.designsystem.SindLogo
import br.com.sind.core.designsystem.SindSpace
import br.com.sind.core.designsystem.SindTextField
import br.com.sind.core.designsystem.SindTheme
import br.com.sind.core.model.Perfil
import br.com.sind.core.validation.ApartamentoFilter
import br.com.sind.core.validation.CodigoConviteFilter
import br.com.sind.ui.sindViewModel

/** 02 · Entrar no condomínio. */
@Composable
fun JoinScreen(onJoined: () -> Unit) {
    val vm = sindViewModel { JoinViewModel(it.repository, it.preferences) }
    val s by vm.state.collectAsStateWithLifecycle()
    val c = SindTheme.colors
    val t = SindTheme.type

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = SindSpace.screenJoin)
                .padding(top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(SindSpace.gap),
        ) {
            SindLogo(t.logoJoin)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Entrar no condomínio", style = t.title, color = c.ink, modifier = Modifier.semantics { heading() })
                Text("Use o código ou o QR code que o síndico enviou.", style = t.small, color = c.secondary)
            }

            SindTextField(
                label = "Código de convite",
                state = vm.codigoField,
                inputTransformation = CodigoConviteFilter,
                placeholder = "Ex.: PALM-7K2Q",
                error = s.erroCodigo,
                textStyle = t.body.copy(letterSpacing = 0.06.em),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
                trailing = {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.card)
                            .border(1.dp, c.lineStrong, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClickLabel = "Ler QR code", onClick = vm::onQr),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(SindIcons.QrCode, "Ler QR code", tint = c.ink, modifier = Modifier.size(22.dp))
                    }
                },
                supporting = {
                    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        when (val st = s.status) {
                            is StatusCodigo.Verificando ->
                                Text("Verificando código…", style = t.small, color = c.secondary)
                            is StatusCodigo.Valido -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(SindIcons.Check, null, tint = c.success, modifier = Modifier.size(16.dp))
                                Text(st.condominio.nome, style = t.smallStrong, color = c.success)
                            }
                            else -> s.aviso?.let { Text(it, style = t.small, color = c.secondary) }
                                ?: Text("Teste: PALM-7K2Q (morador) ou PALM-ADM1 (síndico)", style = t.caption, color = c.secondary)
                        }
                    }
                },
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Bloco", style = t.smallStrong, color = c.ink)
                BlockButtons(s.blocos, s.bloco, vm::onBloco)
                s.erroBloco?.let { Text(it, style = t.small, color = c.warning) }
            }

            SindTextField(
                label = "Apartamento",
                state = vm.aptoField,
                inputTransformation = ApartamentoFilter,
                placeholder = "Ex.: 302",
                error = s.erroApto,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.onFocusChanged { if (!it.hasFocus) vm.onAptoBlur() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Você é", style = t.smallStrong, color = c.ink)
                Segmented(
                    options = Perfil.entries.map { it.rotulo },
                    selected = s.perfil.ordinal,
                    onSelect = { vm.onPerfil(Perfil.entries[it]) },
                )
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = SindSpace.screenJoin, vertical = 16.dp),
        ) {
            // Fica habilitado para que tocar mostre o que falta; o visual indica quando está pronto.
            PrimaryButton(
                text = if (s.entrando) "Entrando…" else "Entrar",
                onClick = { vm.entrar(onJoined) },
                enabled = !s.entrando,
                modifier = Modifier,
            )
        }
        Spacer(Modifier.height(0.dp))
    }
}
