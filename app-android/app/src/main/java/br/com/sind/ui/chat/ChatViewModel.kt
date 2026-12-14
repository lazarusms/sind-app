package br.com.sind.ui.chat

import android.util.Log
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.sind.core.model.Assunto
import br.com.sind.core.model.DocumentoConsultado
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.LocalProcurado
import br.com.sind.core.model.Resposta
import br.com.sind.core.model.TipoDocumento
import br.com.sind.core.validation.Pergunta
import br.com.sind.core.validation.Validacao
import br.com.sind.core.validation.mensagemOuNull
import br.com.sind.data.SindRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Feedback { Ajudou, NaoAjudou }

sealed interface EstadoTurno {
    data class Consultando(val documentos: List<DocumentoConsultado>) : EstadoTurno
    data class Respondido(val resposta: Resposta, val feedback: Feedback? = null) : EstadoTurno
    data class SemResposta(
        val procurados: List<LocalProcurado>,
        val envio: EnvioSindico = EnvioSindico.NaoEnviado,
    ) : EstadoTurno
    /** Feature 002: o porteiro do backend recusou (motivo do contrato + mensagem fixa). */
    data class Recusado(val motivo: String, val mensagem: String) : EstadoTurno
    data class Erro(val mensagem: String) : EstadoTurno
}

enum class EnvioSindico { NaoEnviado, Enviando, Enviado }

data class Turno(val id: Long, val pergunta: String, val estado: EstadoTurno)

data class ChatUiState(
    val assuntos: List<Assunto> = emptyList(),
    val assuntoAtivo: Int = 0,
    /** Texto atual do campo (espelho do TextFieldState, para validação/contador). */
    val entrada: String = "",
    val erroEntrada: String? = null,
    val turnos: List<Turno> = emptyList(),
    /** Emenda 003 (FR-009): linha de documentos do início, da mesma lista da Biblioteca. */
    val resumoDocumentos: String = "Regimento 2024 · Convenção · atas",
) {
    val ocupado: Boolean get() = turnos.lastOrNull()?.estado is EstadoTurno.Consultando
    val podeEnviar: Boolean get() = !ocupado && Pergunta.podeEnviar(entrada)
    val mostrarContador: Boolean get() = entrada.length >= Pergunta.AVISO
}

class ChatViewModel(private val repo: SindRepository) : ViewModel() {

    val entradaField = TextFieldState()

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

    init {
        viewModelScope.launch {
            snapshotFlow { entradaField.text.toString() }.collect { texto ->
                _state.update { it.copy(entrada = texto, erroEntrada = null) }
            }
        }
        viewModelScope.launch {
            val a = repo.assuntos()
            _state.update { it.copy(assuntos = a) }
        }
        viewModelScope.launch {
            runCatching { repo.documentos() }.onSuccess { docs ->
                val atas = docs.count { it.tipo == TipoDocumento.Ata }
                _state.update { it.copy(resumoDocumentos = "Regimento 2024 · Convenção · $atas atas") }
            }
        }
    }

    fun onAssunto(i: Int) = _state.update { it.copy(assuntoAtivo = i) }

    fun enviar() {
        val s = _state.value
        if (s.ocupado) return
        when (val v = Pergunta.validar(s.entrada)) {
            is Validacao.Erro -> _state.update { it.copy(erroEntrada = v.mensagem) }
            Validacao.Ok -> {
                val texto = s.entrada.trim()
                entradaField.clearText()
                perguntar(texto)
            }
        }
    }

    fun perguntar(texto: String) {
        if (_state.value.ocupado) return
        Pergunta.validar(texto).mensagemOuNull?.let { erro ->
            _state.update { it.copy(erroEntrada = erro) }
            return
        }
        val id = System.nanoTime()
        _state.update { it.copy(turnos = it.turnos + Turno(id, texto, EstadoTurno.Consultando(emptyList()))) }
        viewModelScope.launch {
            repo.perguntar(texto)
                .catch { e ->
                    Log.w("Sind", "Falha ao consultar: ${e.javaClass.simpleName}: ${e.message}", e.cause)
                    atualizar(id) { EstadoTurno.Erro("Não consegui consultar agora. Verifique a conexão e tente de novo.") } }
                .collect { ev ->
                    atualizar(id) {
                        when (ev) {
                            is EventoPergunta.Consultando -> EstadoTurno.Consultando(ev.documentos)
                            is EventoPergunta.Respondida ->
                                // Regra da spec: sem trecho-fonte não há resposta.
                                if (ev.resposta.fontes.isEmpty()) EstadoTurno.SemResposta(emptyList())
                                else EstadoTurno.Respondido(ev.resposta)
                            is EventoPergunta.SemResposta -> EstadoTurno.SemResposta(ev.procurados)
                            is EventoPergunta.Recusada -> EstadoTurno.Recusado(ev.motivo, ev.mensagem)
                        }
                    }
                }
        }
    }

    /** Feature 003: limpa a conversa e volta à saudação, assuntos e sugestões. */
    fun voltarAoInicio() = _state.update { it.copy(turnos = emptyList(), erroEntrada = null) }

    fun tentarDeNovo(turno: Turno) {
        _state.update { s -> s.copy(turnos = s.turnos.filterNot { it.id == turno.id }) }
        perguntar(turno.pergunta)
    }

    fun feedback(turno: Turno, f: Feedback) {
        val estado = turno.estado as? EstadoTurno.Respondido ?: return
        if (estado.feedback == f) return
        atualizar(turno.id) { estado.copy(feedback = f) }
        viewModelScope.launch { repo.registrarFeedback(turno.pergunta, ajudou = f == Feedback.Ajudou) }
    }

    fun enviarAoSindico(turno: Turno) {
        val estado = turno.estado as? EstadoTurno.SemResposta ?: return
        if (estado.envio != EnvioSindico.NaoEnviado) return
        atualizar(turno.id) { estado.copy(envio = EnvioSindico.Enviando) }
        viewModelScope.launch {
            repo.enviarAoSindico(turno.pergunta)
            atualizar(turno.id) { estado.copy(envio = EnvioSindico.Enviado) }
        }
    }

    private fun atualizar(id: Long, f: (EstadoTurno) -> EstadoTurno) = _state.update { s ->
        s.copy(turnos = s.turnos.map { if (it.id == id) it.copy(estado = f(it.estado)) else it })
    }
}
