package br.com.sind.core.model

/*
 * Modelos de domínio do app. São o "contrato" que o backend vai precisar cumprir:
 * hoje vêm do FakeSindRepository, depois virão da API (JSON → estas classes).
 */

data class Condominio(
    val id: String,
    val nome: String,
    val ficticio: Boolean,
    val blocos: List<String>,
)

enum class Perfil(val rotulo: String) {
    Inquilino("Inquilino"),
    Proprietario("Proprietário"),
}

data class Unidade(
    val condominio: Condominio,
    val bloco: String,
    val apto: String,
    val perfil: Perfil,
    /** Só síndico/administradora vê a "Área do síndico". */
    val isSindico: Boolean,
)

/** Um trecho de documento que sustenta a resposta. Toda resposta tem pelo menos um. */
data class Fonte(
    val id: String,
    val documento: String,
    /** Ex.: "Art. 14, §2º" */
    val artigo: String,
    val pagina: Int,
    /** Ex.: "12/03/2025" */
    val atualizadoEm: String,
    val trecho: String,
    /** Parte do [trecho] que responde à pergunta (recebe o grifo). */
    val grifo: String,
    /** Feature 003: id do documento no backend (vazio no modo fictício). */
    val documentoId: String = "",
)

/** Feature 003: um bloco do documento completo (artigo, parágrafo, item…) com a página. */
data class BlocoDocumento(val ref: String, val pagina: Int, val texto: String)

/** Feature 003: o documento inteiro, para ler no app a partir da fonte citada. */
data class DocumentoCompleto(
    val id: String,
    val documento: String,
    val tipo: String,
    /** DD/MM/AAAA */
    val data: String,
    val blocos: List<BlocoDocumento>,
)

/** Quando uma ata posterior mudou o artigo citado. */
data class Alteracao(
    /** Ex.: "AGE de 12/03/2025" */
    val ata: String,
    val antes: String,
)

data class Resposta(
    /** "Sim." / "Não." / "Até 48 horas antes." */
    val abertura: String,
    val frase: String,
    val fontes: List<Fonte>,
    val alteracao: Alteracao? = null,
)

enum class EstadoLeitura { NaFila, Lendo, Lido }

data class DocumentoConsultado(
    val nome: String,
    val estado: EstadoLeitura,
)

data class LocalProcurado(
    val nome: String,
    /** Ex.: "48 artigos" ou "2023 a 2025" */
    val detalhe: String,
)

/** Eventos de uma pergunta, na ordem do pipeline RAG (busca → leitura → geração). */
sealed interface EventoPergunta {
    data class Consultando(val documentos: List<DocumentoConsultado>) : EventoPergunta
    data class Respondida(val resposta: Resposta) : EventoPergunta
    data class SemResposta(val procurados: List<LocalProcurado>) : EventoPergunta
    /** O porteiro do backend recusou a pergunta (fora de escopo, dado de terceiro, manipulação). */
    data class Recusada(val motivo: String, val mensagem: String) : EventoPergunta
}

enum class StatusDocumento { Vigente, RevogadoEmParte, Processando }

enum class TipoDocumento { Convencao, Regimento, Ata }

data class Documento(
    val id: String,
    val nome: String,
    val descricao: String,
    val tipo: TipoDocumento,
    /** ISO (yyyy-MM-dd), usado para ordenar. */
    val data: String,
    val status: StatusDocumento,
    /** Emenda 003: true quando vem do backend e pode abrir o documento completo. */
    val abrivel: Boolean = false,
)

/** Artigo completo para o visualizador de fonte. */
data class Artigo(
    val fonteId: String,
    val documento: String,
    val pagina: Int,
    val titulo: String,
    /** Parágrafos de contexto antes do citado. */
    val contexto: List<String>,
    val citado: String,
    val grifo: String,
    val rodapeArtigo: String,
    val atualizadoEm: String,
    val versaoAnterior: VersaoAnterior?,
)

data class VersaoAnterior(
    val texto: String,
    /** "Texto de 10/02/2024, alterado pela AGE de 12/03/2025." */
    val nota: String,
)

data class PerguntaPendente(
    val id: String,
    val texto: String,
    val moradores: Int,
    val quando: String,
)

data class ResumoSemana(
    val perguntas: Int,
    val comFonte: Int,
    val semResposta: Int,
    val assuntos: List<Pair<String, Float>>,
)

data class Assunto(
    val nome: String,
    val sugestoes: List<String>,
)
