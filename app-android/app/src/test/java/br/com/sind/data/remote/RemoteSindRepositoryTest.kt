package br.com.sind.data.remote

import br.com.sind.core.model.EstadoLeitura
import br.com.sind.core.model.EventoPergunta
import br.com.sind.data.FakeSindRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException

class RemoteSindRepositoryTest {

    private val respondida = """
        {"status":"respondida","resposta":{"abertura":"Das 8h às 22h.","frase":"Todos os dias.",
         "fontes":[{"id":"age-2306-item-2","documento":"Ata da AGE de 22/06/2023","artigo":"Item 2",
           "pagina":2,"atualizadoEm":"22/06/2023","trecho":"Item 2. A piscina funcionará diariamente das 8h às 22h.",
           "grifo":"das 8h às 22h"}]}}
    """.trimIndent()

    private fun repo(transporte: TransporteHttp, testScheduler: kotlinx.coroutines.test.TestCoroutineScheduler) =
        RemoteSindRepository(
            baseUrl = "http://10.0.2.2:8000/",
            fake = FakeSindRepository(),
            transporte = transporte,
            io = StandardTestDispatcher(testScheduler),
            passoAnimacaoMs = 10,
        )

    @Test fun `sucesso anima Consultando e termina na resposta, chamando a URL certa`() = runTest {
        var urlChamada = ""
        var corpoEnviado = ""
        val r = repo({ url, corpo -> urlChamada = url; corpoEnviado = corpo; RespostaHttp(200, respondida) }, testScheduler)
        val eventos = r.perguntar("Qual o horário da piscina?").toList()

        assertEquals("http://10.0.2.2:8000/perguntas", urlChamada)
        assertEquals("""{"pergunta":"Qual o horário da piscina?"}""", corpoEnviado)
        assertTrue(eventos.first() is EventoPergunta.Consultando)
        val ultimoConsultando = eventos.filterIsInstance<EventoPergunta.Consultando>().last()
        assertTrue(ultimoConsultando.documentos.all { it.estado == EstadoLeitura.Lido })
        assertEquals(RemoteSindRepository.DOCUMENTOS, ultimoConsultando.documentos.map { it.nome })
        assertTrue(eventos.last() is EventoPergunta.Respondida)
    }

    @Test fun `codigos de erro do backend terminam o fluxo com SindApiException`() = runTest {
        listOf(503, 422, 500, 404).forEach { codigo ->
            val r = repo({ _, _ -> RespostaHttp(codigo, """{"erro":"indisponivel"}""") }, testScheduler)
            try {
                r.perguntar("Qual o horário da piscina?").toList()
                fail("HTTP $codigo deveria falhar")
            } catch (e: SindApiException) {
                assertEquals(codigo, e.httpStatus)
            }
        }
    }

    @Test fun `falha de conexao, tempo esgotado e corpo invalido viram SindApiException`() = runTest {
        val transportes = listOf<TransporteHttp>(
            TransporteHttp { _, _ -> throw ConnectException("Connection refused") },
            TransporteHttp { _, _ -> throw SocketTimeoutException("Read timed out") },
            TransporteHttp { _, _ -> RespostaHttp(200, "<html>proxy</html>") },
        )
        transportes.forEach { t ->
            try {
                repo(t, testScheduler).perguntar("Qual o horário da piscina?").toList()
                fail("deveria falhar")
            } catch (_: SindApiException) {
            }
        }
    }

    @Test fun `artigo acha fonte da API no cache e ainda delega ids do fake`() = runTest {
        val r = repo({ _, _ -> RespostaHttp(200, respondida) }, testScheduler)
        r.perguntar("Qual o horário da piscina?").toList()

        val a = r.artigo("age-2306-item-2")
        assertNotNull(a)
        assertEquals("Item 2", a!!.titulo)
        assertEquals(2, a.pagina)
        assertTrue(a.citado.contains(a.grifo))
        assertEquals(null, a.versaoAnterior)

        assertNotNull(r.artigo("reg-14-2")) // id do FakeSindRepository continua funcionando
        assertEquals(null, r.artigo("id-que-nao-existe"))
    }

    @Test fun `documentoCompleto faz GET, 404 vira null e 503 vira erro`() = runTest {
        val ok = object : TransporteHttp {
            override fun postJson(url: String, corpo: String) = RespostaHttp(500, "")
            override fun get(url: String) = when {
                url.endsWith("/documentos/reg") -> RespostaHttp(200,
                    """{"id":"reg","documento":"Regimento Interno 2024","tipo":"regimento","data":"10/02/2024","blocos":[]}""")
                url.endsWith("/documentos/xyz") -> RespostaHttp(404, """{"erro":"nao_encontrado"}""")
                else -> RespostaHttp(503, "")
            }
        }
        val r = repo(ok, testScheduler)
        assertEquals("Regimento Interno 2024", r.documentoCompleto("reg")!!.documento)
        assertEquals(null, r.documentoCompleto("xyz"))
        assertEquals(null, r.documentoCompleto(""))
        try {
            r.documentoCompleto("conv"); fail("503 deveria falhar")
        } catch (e: SindApiException) {
            assertEquals(503, e.httpStatus)
        }
    }
}
