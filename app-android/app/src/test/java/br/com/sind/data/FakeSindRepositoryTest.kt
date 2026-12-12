package br.com.sind.data

import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.StatusDocumento
import br.com.sind.core.model.TipoDocumento
import br.com.sind.ui.library.ordenarDocumentos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeSindRepositoryTest {
    private val repo = FakeSindRepository()

    @Test fun `pergunta conhecida responde com fonte e aviso de alteracao`() = runTest {
        val fim = repo.perguntar("Posso furar parede às 9h de sábado?").last()
        val r = (fim as EventoPergunta.Respondida).resposta
        assertEquals("Sim.", r.abertura)
        assertTrue(r.fontes.isNotEmpty())
        assertEquals("Art. 14, §2º", r.fontes.first().artigo)
        assertNotNull(r.alteracao)
        // O grifo precisa existir dentro do trecho, senão a UI não consegue destacar.
        r.fontes.forEach { assertTrue(it.trecho.contains(it.grifo)) }
    }

    @Test fun `domingo nega a obra`() = runTest {
        val fim = repo.perguntar("Posso fazer obra no domingo?").last()
        assertEquals("Não.", (fim as EventoPergunta.Respondida).resposta.abertura)
    }

    @Test fun `pergunta fora dos documentos vira sem resposta`() = runTest {
        val fim = repo.perguntar("Qual a senha do wi-fi da portaria?").last()
        assertTrue(fim is EventoPergunta.SemResposta)
    }

    @Test fun `consultando vem antes da resposta`() = runTest {
        val eventos = repo.perguntar("Qual o horário da piscina?").toList()
        assertTrue(eventos.first() is EventoPergunta.Consultando)
        assertTrue(eventos.last() is EventoPergunta.Respondida)
    }

    @Test fun `convites de teste`() = runTest {
        assertEquals(false, repo.validarConvite("PALM-7K2Q")?.isSindico)
        assertEquals(true, repo.validarConvite("PALM-ADM1")?.isSindico)
        assertNull(repo.validarConvite("XXXX-0000"))
    }

    @Test fun `enviar ao sindico entra na fila e repetida soma moradores`() = runTest {
        val antes = repo.pendentes.first().size
        repo.enviarAoSindico("Posso ter piscina inflável na varanda?")
        repo.enviarAoSindico("posso ter piscina inflavel na varanda?")
        val lista = repo.pendentes.first()
        assertEquals(antes + 1, lista.size)
        assertEquals(2, lista.first().moradores)
    }

    @Test fun `todas as fontes abrem no visualizador`() = runTest {
        listOf("reg-14-2", "reg-22-1", "reg-25", "conv-9-3").forEach { assertNotNull(repo.artigo(it)) }
    }

    @Test fun `biblioteca ordena convencao, regimento e atas da mais nova a mais antiga`() = runTest {
        val docs = ordenarDocumentos(repo.documentos().shuffled())
        assertEquals(TipoDocumento.Convencao, docs[0].tipo)
        assertEquals(TipoDocumento.Regimento, docs[1].tipo)
        val atas = docs.drop(2).map { it.data }
        assertEquals(atas.sortedDescending(), atas)
        assertTrue(docs.any { it.status == StatusDocumento.Processando })
    }
}
