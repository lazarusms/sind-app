package br.com.sind.data.remote

import br.com.sind.core.model.Artigo
import br.com.sind.core.model.Documento
import br.com.sind.core.model.DocumentoCompleto
import br.com.sind.core.model.DocumentoConsultado
import br.com.sind.core.model.EstadoLeitura
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.Fonte
import br.com.sind.data.SindRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Feature 002: as perguntas vão ao backend do Sind (POST /perguntas); todo o resto
 * (convite, assuntos, documentos, feedback, síndico) continua no [fake] até existirem endpoints.
 */
class RemoteSindRepository(
    private val baseUrl: String,
    private val fake: SindRepository,
    private val transporte: TransporteHttp = HttpUrlConnectionTransporte(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val passoAnimacaoMs: Long = 600,
) : SindRepository by fake {

    /** Fontes das respostas desta sessão, para o visualizador (research R6). */
    private val fontes = ConcurrentHashMap<String, Fonte>()

    override fun perguntar(texto: String): Flow<EventoPergunta> = channelFlow {
        val chamada = async(io) { chamar(texto) }

        // Sem SSE: animação local com os documentos do catálogo enquanto a resposta não chega.
        val estados = DOCUMENTOS.map { DocumentoConsultado(it, EstadoLeitura.NaFila) }.toMutableList()
        send(EventoPergunta.Consultando(estados.toList()))
        for (i in estados.indices) {
            if (chamada.isCompleted) break
            estados[i] = estados[i].copy(estado = EstadoLeitura.Lendo)
            send(EventoPergunta.Consultando(estados.toList()))
            delay(passoAnimacaoMs)
            if (i < estados.lastIndex || chamada.isCompleted) {
                estados[i] = estados[i].copy(estado = EstadoLeitura.Lido)
                send(EventoPergunta.Consultando(estados.toList()))
            }
        }

        val evento = chamada.await()
        send(EventoPergunta.Consultando(estados.map { it.copy(estado = EstadoLeitura.Lido) }))
        if (evento is EventoPergunta.Respondida) evento.resposta.fontes.forEach { fontes[it.id] = it }
        send(evento)
    }

    private suspend fun chamar(texto: String): EventoPergunta = withContext(io) {
        val resposta = try {
            transporte.postJson("${baseUrl.trimEnd('/')}/perguntas", PerguntasApi.corpo(texto))
        } catch (e: IOException) {
            throw SindApiException("Backend inacessível: ${e.javaClass.simpleName}", cause = e)
        }
        if (resposta.codigo != 200) {
            throw SindApiException("HTTP ${resposta.codigo}", httpStatus = resposta.codigo)
        }
        PerguntasApi.decodificar(resposta.corpo)
    }

    /** Emenda 003: Biblioteca com os documentos reais do backend (GET /documentos). */
    override suspend fun documentos(): List<Documento> = withContext(io) {
        val r = try {
            transporte.get("${baseUrl.trimEnd('/')}/documentos")
        } catch (e: IOException) {
            throw SindApiException("Backend inacessível: ${e.javaClass.simpleName}", cause = e)
        }
        if (r.codigo != 200) throw SindApiException("HTTP ${r.codigo}", httpStatus = r.codigo)
        PerguntasApi.decodificarBiblioteca(r.corpo)
    }

    /** Feature 003: GET /documentos/{id}. 404 → null; rede/5xx → SindApiException. */
    override suspend fun documentoCompleto(documentoId: String): DocumentoCompleto? = withContext(io) {
        if (documentoId.isBlank()) return@withContext null
        val r = try {
            transporte.get("${baseUrl.trimEnd('/')}/documentos/$documentoId")
        } catch (e: IOException) {
            throw SindApiException("Backend inacessível: ${e.javaClass.simpleName}", cause = e)
        }
        when (r.codigo) {
            200 -> PerguntasApi.decodificarDocumento(r.corpo)
            404 -> null
            else -> throw SindApiException("HTTP ${r.codigo}", httpStatus = r.codigo)
        }
    }

    override suspend fun artigo(fonteId: String): Artigo? {
        val f = fontes[fonteId] ?: return fake.artigo(fonteId)
        return Artigo(
            fonteId = f.id,
            documento = f.documento,
            pagina = f.pagina,
            titulo = f.artigo,
            contexto = emptyList(),
            citado = f.trecho,
            grifo = f.grifo,
            rodapeArtigo = f.artigo,
            atualizadoEm = f.atualizadoEm,
            versaoAnterior = null,
        )
    }

    companion object {
        /** Os grupos de documentos indexados pelo backend (catálogo da 001). */
        val DOCUMENTOS = listOf("Regimento Interno 2024", "Convenção do Condomínio", "Atas de assembleia")
    }
}
