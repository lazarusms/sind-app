package br.com.sind.data

import br.com.sind.core.model.Artigo
import br.com.sind.core.model.Assunto
import br.com.sind.core.model.Condominio
import br.com.sind.core.model.Documento
import br.com.sind.core.model.DocumentoCompleto
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.PerguntaPendente
import br.com.sind.core.model.ResumoSemana
import kotlinx.coroutines.flow.Flow

/**
 * Tudo que o app precisa do backend. Hoje a implementação é [FakeSindRepository]
 * (dados fictícios em memória) ou `RemoteSindRepository` (perguntas no backend do Sind,
 * o resto ainda fictício), escolhido no [AppContainer] por BuildConfig.
 *
 * Endpoints previstos entre parênteses.
 */
interface SindRepository {

    /** (POST /convites/validar) Devolve o condomínio ou null se o código não existir. */
    suspend fun validarConvite(codigo: String): ConviteValidado?

    /** Assuntos e perguntas sugeridas do Início (GET /condominios/{id}/assuntos). */
    suspend fun assuntos(): List<Assunto>

    /**
     * (POST /perguntas, contrato em specs/001-perguntas-rag/contracts/perguntas.openapi.yaml)
     * Emite consultando → respondida, sem resposta ou recusada. Sem SSE: no remoto, o
     * "consultando" é uma animação local enquanto a resposta não chega. Falhas terminam o
     * fluxo com exceção (o chat mostra o bloco de erro).
     */
    fun perguntar(texto: String): Flow<EventoPergunta>

    /** (POST /perguntas/{id}/feedback) */
    suspend fun registrarFeedback(pergunta: String, ajudou: Boolean)

    /** (POST /perguntas/sem-resposta) Coloca a pergunta na fila do síndico. */
    suspend fun enviarAoSindico(pergunta: String)

    /** (GET /condominios/{id}/documentos) */
    suspend fun documentos(): List<Documento>

    /** (GET /fontes/{id}) Artigo completo para o visualizador. */
    suspend fun artigo(fonteId: String): Artigo?

    /**
     * (GET /documentos/{id}) Feature 003: documento inteiro em blocos. null = não disponível
     * (modo fictício); falha de rede lança exceção.
     */
    suspend fun documentoCompleto(documentoId: String): DocumentoCompleto? = null

    // ----- Área do síndico -----

    /** (GET /sindico/pendentes) */
    val pendentes: Flow<List<PerguntaPendente>>

    /** (POST /sindico/pendentes/{id}/resposta) */
    suspend fun responder(pendenteId: String, resposta: String)

    /** (GET /sindico/resumo?dias=7) */
    suspend fun resumoSemana(): ResumoSemana

    /** (POST /documentos, depois eventos de processamento) */
    fun enviarDocumento(nome: String, paginas: Int): Flow<EtapaEnvio>
}

data class ConviteValidado(
    val condominio: Condominio,
    /** Convites de síndico/administradora liberam a Área do síndico. */
    val isSindico: Boolean,
)

/** Etapas do processamento de um PDF no backend (ingestão do RAG). */
enum class EtapaEnvio { Lendo, Dividindo, Indexado }
