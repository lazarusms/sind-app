package br.com.sind.data

import br.com.sind.core.model.Artigo
import br.com.sind.core.model.Assunto
import br.com.sind.core.model.Condominio
import br.com.sind.core.model.Documento
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.PerguntaPendente
import br.com.sind.core.model.ResumoSemana
import kotlinx.coroutines.flow.Flow

/**
 * Tudo que o app precisa do backend. Hoje a implementação é [FakeSindRepository]
 * (dados fictícios em memória). Quando a API existir, basta criar um
 * `RemoteSindRepository` que implemente esta interface e trocar no [AppContainer].
 *
 * Endpoints previstos entre parênteses.
 */
interface SindRepository {

    /** (POST /convites/validar) Devolve o condomínio ou null se o código não existir. */
    suspend fun validarConvite(codigo: String): ConviteValidado?

    /** Assuntos e perguntas sugeridas do Início (GET /condominios/{id}/assuntos). */
    suspend fun assuntos(): List<Assunto>

    /**
     * (POST /perguntas, resposta em streaming/SSE) Emite os eventos do RAG:
     * consultando (busca e leitura dos trechos) → respondida ou sem resposta.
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
