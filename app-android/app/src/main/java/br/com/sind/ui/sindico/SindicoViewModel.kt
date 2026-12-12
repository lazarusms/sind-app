package br.com.sind.ui.sindico

import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.sind.core.model.PerguntaPendente
import br.com.sind.core.model.ResumoSemana
import br.com.sind.core.validation.ArquivoPdf
import br.com.sind.core.validation.RespostaSindico
import br.com.sind.core.validation.Validacao
import br.com.sind.data.EtapaEnvio
import br.com.sind.data.PdfInspector
import br.com.sind.data.SindRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Envio(val nome: String, val paginas: Int, val etapa: EtapaEnvio)

data class Respondendo(val pendente: PerguntaPendente, val erro: String? = null, val enviando: Boolean = false)

data class SindicoUiState(
    val envio: Envio? = null,
    val erroArquivo: String? = null,
    val resumo: ResumoSemana? = null,
    val respondendo: Respondendo? = null,
)

class SindicoViewModel(
    private val repo: SindRepository,
    private val pdf: PdfInspector,
) : ViewModel() {

    val respostaField = TextFieldState()

    private val _state = MutableStateFlow(SindicoUiState())
    val state: StateFlow<SindicoUiState> = _state

    val pendentes: StateFlow<List<PerguntaPendente>> =
        repo.pendentes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { _state.update { it.copy(resumo = repo.resumoSemana()) } }
        viewModelScope.launch {
            snapshotFlow { respostaField.text.toString() }.collect {
                _state.update { s -> s.copy(respondendo = s.respondendo?.copy(erro = null)) }
            }
        }
    }

    fun onPdfEscolhido(uri: Uri?) {
        if (uri == null) return // usuário cancelou
        viewModelScope.launch {
            val info = pdf.inspecionar(uri)
            when (val v = ArquivoPdf.validar(info.mime, info.tamanhoBytes, info.paginas)) {
                is Validacao.Erro -> _state.update { it.copy(erroArquivo = v.mensagem, envio = null) }
                Validacao.Ok -> enviar(info.nome, info.paginas!!)
            }
        }
    }

    /** Simula um envio sem precisar de um PDF no aparelho (útil no emulador / apresentação). */
    fun simularEnvio() = enviar("Ata da AGE de 04/12/2026.pdf", 6)

    private fun enviar(nome: String, paginas: Int) {
        _state.update { it.copy(erroArquivo = null, envio = Envio(nome, paginas, EtapaEnvio.Lendo)) }
        viewModelScope.launch {
            repo.enviarDocumento(nome, paginas).collect { etapa ->
                _state.update { it.copy(envio = it.envio?.copy(etapa = etapa)) }
            }
        }
    }

    fun abrirResposta(p: PerguntaPendente) {
        respostaField.clearText()
        _state.update { it.copy(respondendo = Respondendo(p)) }
    }

    fun fecharResposta() = _state.update { it.copy(respondendo = null) }

    fun enviarResposta() {
        val r = _state.value.respondendo ?: return
        val texto = respostaField.text.toString()
        when (val v = RespostaSindico.validar(texto)) {
            is Validacao.Erro -> _state.update { it.copy(respondendo = r.copy(erro = v.mensagem)) }
            Validacao.Ok -> {
                _state.update { it.copy(respondendo = r.copy(enviando = true)) }
                viewModelScope.launch {
                    repo.responder(r.pendente.id, texto.trim())
                    _state.update { it.copy(respondendo = null) }
                }
            }
        }
    }
}
