package br.com.sind.data.remote

import br.com.sind.core.model.Alteracao
import br.com.sind.core.model.BlocoDocumento
import br.com.sind.core.model.Documento
import br.com.sind.core.model.DocumentoCompleto
import br.com.sind.core.model.StatusDocumento
import br.com.sind.core.model.TipoDocumento
import kotlinx.serialization.builtins.ListSerializer
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.Fonte
import br.com.sind.core.model.LocalProcurado
import br.com.sind.core.model.Resposta
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/*
 * Cliente de POST /perguntas. O contrato é o da feature 001
 * (specs/001-perguntas-rag/contracts/perguntas.openapi.yaml): estes DTOs só o espelham.
 * Sem bibliotecas novas: HttpURLConnection + kotlinx.serialization (já no app).
 */

@Serializable
data class PerguntaDto(val pergunta: String)

@Serializable
data class ResultadoDto(
    val status: String,
    val resposta: RespostaDto? = null,
    val procurados: List<LocalProcuradoDto>? = null,
    val motivo: String? = null,
    val mensagem: String? = null,
)

@Serializable
data class RespostaDto(
    val abertura: String,
    val frase: String,
    val fontes: List<FonteDto> = emptyList(),
    val alteracao: AlteracaoDto? = null,
)

@Serializable
data class FonteDto(
    val id: String,
    val documento: String,
    val artigo: String,
    val pagina: Int,
    val atualizadoEm: String,
    val trecho: String,
    val grifo: String,
    val documentoId: String = "",
)

@Serializable
data class ItemBibliotecaDto(
    val id: String,
    val documento: String,
    val tipo: String,
    val data: String,
    val dataIso: String,
    val resumo: String,
    val alterados: List<String> = emptyList(),
)

@Serializable
data class BlocoDocumentoDto(val ref: String, val pagina: Int, val texto: String)

@Serializable
data class DocumentoCompletoDto(
    val id: String,
    val documento: String,
    val tipo: String,
    val data: String,
    val blocos: List<BlocoDocumentoDto> = emptyList(),
)

@Serializable
data class AlteracaoDto(val ata: String, val antes: String)

@Serializable
data class LocalProcuradoDto(val nome: String, val detalhe: String)

/** Qualquer falha ao falar com o backend: rede, tempo, HTTP ≠ 200 ou corpo fora do contrato. */
class SindApiException(message: String, val httpStatus: Int? = null, cause: Throwable? = null) :
    IOException(message, cause)

object PerguntasApi {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun corpo(pergunta: String): String = json.encodeToString(PerguntaDto.serializer(), PerguntaDto(pergunta))

    /** JSON do backend → evento do domínio. Lança [SindApiException] se fugir do contrato. */
    fun decodificar(texto: String): EventoPergunta {
        val dto = try {
            json.decodeFromString(ResultadoDto.serializer(), texto)
        } catch (e: SerializationException) {
            throw SindApiException("Resposta fora do contrato", cause = e)
        } catch (e: IllegalArgumentException) {
            throw SindApiException("Resposta fora do contrato", cause = e)
        }
        return mapear(dto)
    }

    fun mapear(dto: ResultadoDto): EventoPergunta = when (dto.status) {
        "respondida" -> {
            val r = dto.resposta ?: throw SindApiException("respondida sem resposta")
            EventoPergunta.Respondida(
                Resposta(
                    abertura = r.abertura,
                    frase = r.frase,
                    fontes = r.fontes.map { it.paraDominio() },
                    alteracao = r.alteracao?.let { Alteracao(ata = it.ata, antes = it.antes) },
                ),
            )
        }
        "sem_resposta" -> EventoPergunta.SemResposta(
            dto.procurados.orEmpty().map { LocalProcurado(nome = it.nome, detalhe = it.detalhe) },
        )
        "recusada" -> EventoPergunta.Recusada(
            motivo = dto.motivo.orEmpty(),
            mensagem = dto.mensagem?.takeIf { it.isNotBlank() }
                ?: "Não posso responder isso. Pergunte sobre as regras do condomínio.",
        )
        else -> throw SindApiException("Status desconhecido: ${dto.status}")
    }

    private fun FonteDto.paraDominio() = Fonte(
        id = id, documento = documento, artigo = artigo, pagina = pagina,
        atualizadoEm = atualizadoEm, trecho = trecho, grifo = grifo, documentoId = documentoId,
    )

    /** Emenda 003: JSON de GET /documentos → itens da Biblioteca (abríveis). */
    fun decodificarBiblioteca(texto: String): List<Documento> {
        val dtos = try {
            json.decodeFromString(ListSerializer(ItemBibliotecaDto.serializer()), texto)
        } catch (e: SerializationException) {
            throw SindApiException("Biblioteca fora do contrato", cause = e)
        } catch (e: IllegalArgumentException) {
            throw SindApiException("Biblioteca fora do contrato", cause = e)
        }
        return dtos.map { d ->
            val alterados = d.alterados
            val descricao = when {
                alterados.isNotEmpty() ->
                    "${d.resumo} · ${if (alterados.size == 1) "Art." else "Arts."} " +
                        alterados.joinToString(" e ") { it.removePrefix("Art. ") } +
                        " alterado${if (alterados.size == 1) "" else "s"} por ata"
                else -> "${d.resumo} · ${d.data}"
            }
            Documento(
                id = d.id,
                nome = d.documento,
                descricao = descricao,
                tipo = when (d.tipo) {
                    "convencao" -> TipoDocumento.Convencao
                    "regimento" -> TipoDocumento.Regimento
                    else -> TipoDocumento.Ata
                },
                data = d.dataIso,
                status = if (alterados.isNotEmpty()) StatusDocumento.RevogadoEmParte else StatusDocumento.Vigente,
                abrivel = true,
            )
        }
    }

    /** Feature 003: JSON de GET /documentos/{id} → domínio. */
    fun decodificarDocumento(texto: String): DocumentoCompleto {
        val dto = try {
            json.decodeFromString(DocumentoCompletoDto.serializer(), texto)
        } catch (e: SerializationException) {
            throw SindApiException("Documento fora do contrato", cause = e)
        } catch (e: IllegalArgumentException) {
            throw SindApiException("Documento fora do contrato", cause = e)
        }
        return DocumentoCompleto(
            id = dto.id, documento = dto.documento, tipo = dto.tipo, data = dto.data,
            blocos = dto.blocos.map { BlocoDocumento(it.ref, it.pagina, it.texto) },
        )
    }
}

/** Resposta HTTP crua (código + corpo). */
data class RespostaHttp(val codigo: Int, val corpo: String)

/** Separa o HTTP para os testes trocarem por um falso. */
fun interface TransporteHttp {
    /** Faz o POST e devolve código + corpo; lança IOException em falha de rede/tempo. */
    fun postJson(url: String, corpo: String): RespostaHttp

    /** Feature 003: GET; por padrão não suportado (transportes de teste antigos). */
    fun get(url: String): RespostaHttp = throw java.io.IOException("GET não suportado")
}

class HttpUrlConnectionTransporte(
    private val conectarMs: Int = 5_000,
    private val lerMs: Int = 20_000,
) : TransporteHttp {
    override fun postJson(url: String, corpo: String): RespostaHttp {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = conectarMs
            conn.readTimeout = lerMs
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("Accept", "application/json")
            conn.outputStream.use { it.write(corpo.toByteArray(Charsets.UTF_8)) }
            val codigo = conn.responseCode
            val stream = if (codigo in 200..299) conn.inputStream else conn.errorStream
            val texto = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return RespostaHttp(codigo, texto)
        } finally {
            conn.disconnect()
        }
    }

    override fun get(url: String): RespostaHttp {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = conectarMs
            conn.readTimeout = lerMs
            conn.setRequestProperty("Accept", "application/json")
            val codigo = conn.responseCode
            val stream = if (codigo in 200..299) conn.inputStream else conn.errorStream
            val texto = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return RespostaHttp(codigo, texto)
        } finally {
            conn.disconnect()
        }
    }
}
