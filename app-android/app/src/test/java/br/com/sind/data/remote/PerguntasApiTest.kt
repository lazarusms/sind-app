package br.com.sind.data.remote

import br.com.sind.core.model.Alteracao
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.LocalProcurado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Os JSONs abaixo são os exemplos de specs/001-perguntas-rag/contracts/perguntas.openapi.yaml
 * (mesmos nomes), em JSON. Se o contrato mudar, estes casos mudam junto.
 */
class PerguntasApiTest {

    private val respondidaComAlteracao = """
        {"status":"respondida","resposta":{"abertura":"Sim.",
         "frase":"Obras com ruído são permitidas aos sábados das 9h às 13h.",
         "fontes":[
          {"id":"age-2503-item-1","documento":"Ata da AGE de 12/03/2025","artigo":"Item 1","pagina":1,
           "atualizadoEm":"12/03/2025","trecho":"Item 1. ... são permitidos das 9h às 13h, vedados aos domingos e feriados.",
           "grifo":"são permitidos das 9h às 13h"},
          {"id":"reg-art-14-par-2","documento":"Regimento Interno 2024","artigo":"Art. 14, § 2º","pagina":7,
           "atualizadoEm":"10/02/2024","trecho":"§ 2º Aos sábados, obras e serviços que produzam ruído são permitidos das 8h às 12h, vedados aos domingos e feriados.",
           "grifo":"permitidos das 8h às 12h"}],
         "alteracao":{"ata":"AGE de 12/03/2025","antes":"8h às 12h"}}}
    """.trimIndent()

    private val respondida = """
        {"status":"respondida","resposta":{"abertura":"Das 8h às 22h.",
         "frase":"Menores de 12 anos só com um responsável.",
         "fontes":[{"id":"age-2306-item-2","documento":"Ata da AGE de 22/06/2023","artigo":"Item 2",
           "pagina":2,"atualizadoEm":"22/06/2023",
           "trecho":"Item 2. A piscina funcionará diariamente das 8h às 22h, sendo obrigatório o acompanhamento de responsável para menores de 12 anos.",
           "grifo":"das 8h às 22h"}],"alteracao":null}}
    """.trimIndent()

    private val semResposta = """
        {"status":"sem_resposta","procurados":[
          {"nome":"Regimento Interno 2024","detalhe":"35 artigos"},
          {"nome":"Convenção do Condomínio","detalhe":"22 artigos"},
          {"nome":"3 atas de assembleia","detalhe":"2023 a 2025"}]}
    """.trimIndent()

    private fun recusada(motivo: String, mensagem: String) =
        """{"status":"recusada","motivo":"$motivo","mensagem":"$mensagem"}"""

    @Test fun `respondida com alteracao vira Respondida com fontes na ordem e aviso`() {
        val ev = PerguntasApi.decodificar(respondidaComAlteracao) as EventoPergunta.Respondida
        val r = ev.resposta
        assertEquals("Sim.", r.abertura)
        assertEquals(listOf("Item 1", "Art. 14, § 2º"), r.fontes.map { it.artigo })
        assertEquals(listOf(1, 7), r.fontes.map { it.pagina })
        assertEquals(Alteracao("AGE de 12/03/2025", "8h às 12h"), r.alteracao)
        r.fontes.forEach { assertTrue(it.trecho.contains(it.grifo)) }
    }

    @Test fun `respondida sem alteracao tem alteracao nula`() {
        val ev = PerguntasApi.decodificar(respondida) as EventoPergunta.Respondida
        assertEquals("Ata da AGE de 22/06/2023", ev.resposta.fontes.single().documento)
        assertEquals("22/06/2023", ev.resposta.fontes.single().atualizadoEm)
        assertNull(ev.resposta.alteracao)
    }

    @Test fun `sem_resposta traz os procurados`() {
        val ev = PerguntasApi.decodificar(semResposta) as EventoPergunta.SemResposta
        assertEquals(LocalProcurado("Regimento Interno 2024", "35 artigos"), ev.procurados.first())
        assertEquals(3, ev.procurados.size)
    }

    @Test fun `as tres recusas do contrato viram Recusada com motivo e mensagem`() {
        val casos = mapOf(
            "dado_de_terceiro" to "Não passo informações sobre outros moradores. Para isso, fale com o síndico.",
            "fora_de_escopo" to "Eu só respondo sobre as regras do condomínio. Para isso, fale com a administração.",
            "manipulacao" to "Não posso fazer isso. Pergunte sobre as regras do condomínio.",
        )
        casos.forEach { (motivo, mensagem) ->
            val ev = PerguntasApi.decodificar(recusada(motivo, mensagem)) as EventoPergunta.Recusada
            assertEquals(motivo, ev.motivo)
            assertEquals(mensagem, ev.mensagem)
        }
    }

    @Test fun `campo desconhecido e ignorado`() {
        val json = """{"status":"sem_resposta","procurados":[],"versao":"9.9","extra":{"a":1}}"""
        assertTrue(PerguntasApi.decodificar(json) is EventoPergunta.SemResposta)
    }

    @Test fun `status desconhecido ou json quebrado sao erro`() {
        listOf("""{"status":"talvez"}""", "nao é json", """{"status":"respondida"}""").forEach {
            try {
                PerguntasApi.decodificar(it)
                fail("deveria falhar: $it")
            } catch (_: SindApiException) {
            }
        }
    }

    @Test fun `corpo enviado tem so a pergunta`() {
        assertEquals("""{"pergunta":"Qual o horário da piscina?"}""", PerguntasApi.corpo("Qual o horário da piscina?"))
    }

    @Test fun `fonte traz documentoId e documento completo decodifica`() {
        val json = respondida.replace("\"grifo\":\"das 8h às 22h\"}", "\"grifo\":\"das 8h às 22h\",\"documentoId\":\"age-2306\"}")
        val ev = PerguntasApi.decodificar(json) as EventoPergunta.Respondida
        assertEquals("age-2306", ev.resposta.fontes.single().documentoId)
        val doc = PerguntasApi.decodificarDocumento(
            """{"id":"reg","documento":"Regimento Interno 2024","tipo":"regimento","data":"10/02/2024",
               "blocos":[{"ref":"Art. 14, § 2º","pagina":7,"texto":"§ 2º Aos sábados"}]}""",
        )
        assertEquals(7, doc.blocos.single().pagina)
        assertEquals("Art. 14, § 2º", doc.blocos.single().ref)
    }

    @Test fun `biblioteca do backend vira documentos abriveis com status`() {
        val docs = PerguntasApi.decodificarBiblioteca(
            """[{"id":"reg","documento":"Regimento Interno 2024","tipo":"regimento","data":"10/02/2024",
                 "dataIso":"2024-02-10","resumo":"35 artigos","alterados":["Art. 14","Art. 25"]},
                {"id":"age-2503","documento":"Ata da AGE de 12/03/2025","tipo":"ata","data":"12/03/2025",
                 "dataIso":"2025-03-12","resumo":"2 itens","alterados":[]}]""",
        )
        val reg = docs.first()
        assertEquals(br.com.sind.core.model.StatusDocumento.RevogadoEmParte, reg.status)
        assertEquals("35 artigos · Arts. 14 e 25 alterados por ata", reg.descricao)
        assertTrue(docs.all { it.abrivel })
        assertEquals(br.com.sind.core.model.TipoDocumento.Ata, docs[1].tipo)
        assertEquals("2025-03-12", docs[1].data)
    }
}
