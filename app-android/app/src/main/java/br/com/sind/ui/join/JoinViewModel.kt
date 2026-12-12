package br.com.sind.ui.join

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.sind.core.model.Condominio
import br.com.sind.core.model.Perfil
import br.com.sind.core.model.Unidade
import br.com.sind.core.validation.Apartamento
import br.com.sind.core.validation.CodigoConvite
import br.com.sind.core.validation.Validacao
import br.com.sind.core.validation.mensagemOuNull
import br.com.sind.data.SindRepository
import br.com.sind.data.UserPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StatusCodigo {
    data object Vazio : StatusCodigo
    data object Verificando : StatusCodigo
    data class Valido(val condominio: Condominio, val isSindico: Boolean) : StatusCodigo
    data class Invalido(val mensagem: String) : StatusCodigo
}

data class JoinUiState(
    val codigo: String = "",
    val status: StatusCodigo = StatusCodigo.Vazio,
    val bloco: String? = null,
    val apto: String = "",
    val perfil: Perfil = Perfil.Inquilino,
    /** Erros só aparecem depois de o campo ser tocado ou de tentar entrar. */
    val tentouEntrar: Boolean = false,
    val aptoTocado: Boolean = false,
    val entrando: Boolean = false,
    val aviso: String? = null,
) {
    val blocos: List<String>
        get() = (status as? StatusCodigo.Valido)?.condominio?.blocos?.takeIf { it.isNotEmpty() } ?: listOf("A", "B", "C")

    val erroCodigo: String?
        get() = when {
            status is StatusCodigo.Invalido -> status.mensagem
            tentouEntrar -> CodigoConvite.validar(codigo).mensagemOuNull
                ?: if (status !is StatusCodigo.Valido) "Aguarde a verificação do código." else null
            else -> null
        }

    val erroBloco: String? get() = if (tentouEntrar && bloco == null) "Escolha o bloco." else null

    val erroApto: String?
        get() = if (tentouEntrar || aptoTocado) Apartamento.validar(apto).mensagemOuNull else null

    val podeEntrar: Boolean
        get() = status is StatusCodigo.Valido && bloco != null && Apartamento.validar(apto) is Validacao.Ok && !entrando
}

class JoinViewModel(
    private val repo: SindRepository,
    private val prefs: UserPreferences,
) : ViewModel() {

    /** Estado dos campos de texto (API TextFieldState do Compose). */
    val codigoField = TextFieldState()
    val aptoField = TextFieldState()

    private val _state = MutableStateFlow(JoinUiState())
    val state: StateFlow<JoinUiState> = _state

    init {
        viewModelScope.launch {
            snapshotFlow { codigoField.text.toString() }
                .distinctUntilChanged()
                .collectLatest { codigo -> verificarCodigo(codigo) }
        }
        viewModelScope.launch {
            snapshotFlow { aptoField.text.toString() }
                .distinctUntilChanged()
                .collect { apto -> _state.update { it.copy(apto = apto) } }
        }
    }

    /** collectLatest cancela a verificação anterior se a pessoa continuar digitando. */
    private suspend fun verificarCodigo(codigo: String) {
        _state.update { it.copy(codigo = codigo, status = StatusCodigo.Vazio, aviso = null) }
        if (!CodigoConvite.formatoValido(codigo)) return
        delay(400) // espera a pessoa parar de digitar antes de consultar o servidor
        _state.update { it.copy(status = StatusCodigo.Verificando) }
        val r = repo.validarConvite(codigo)
        _state.update {
            it.copy(
                status = if (r != null) {
                    StatusCodigo.Valido(r.condominio, r.isSindico)
                } else {
                    StatusCodigo.Invalido("Código não encontrado. Confira com o síndico.")
                },
                bloco = if (r != null && it.bloco !in r.condominio.blocos) null else it.bloco,
            )
        }
    }

    fun onQr() {
        // Leitura de QR (CameraX + ML Kit) fica para a próxima etapa.
        _state.update { it.copy(aviso = "Leitura de QR ainda não disponível. Digite o código.") }
    }

    fun onBloco(b: String) = _state.update { it.copy(bloco = b) }

    fun onAptoBlur() = _state.update { if (it.apto.isNotEmpty()) it.copy(aptoTocado = true) else it }

    fun onPerfil(p: Perfil) = _state.update { it.copy(perfil = p) }

    fun entrar(onSuccess: () -> Unit) {
        val s = _state.value
        if (!s.podeEntrar) {
            _state.update { it.copy(tentouEntrar = true) }
            return
        }
        val valido = s.status as StatusCodigo.Valido
        _state.update { it.copy(entrando = true) }
        viewModelScope.launch {
            prefs.salvarUnidade(
                Unidade(valido.condominio, s.bloco!!, s.apto, s.perfil, isSindico = valido.isSindico),
            )
            onSuccess()
        }
    }
}
