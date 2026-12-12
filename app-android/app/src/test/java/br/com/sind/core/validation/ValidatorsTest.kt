package br.com.sind.core.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test fun `codigo vira caixa alta e perde caracteres invalidos`() {
        assertEquals("PALM-7K2Q", CodigoConvite.normalizar("palm-7k2q "))
        assertEquals("AB12", CodigoConvite.normalizar("a b!1@2"))
    }

    @Test fun `codigo precisa de pelo menos 6 caracteres sem contar hifen`() {
        assertFalse(CodigoConvite.formatoValido("PAL-M"))
        assertTrue(CodigoConvite.formatoValido("PALM-7K"))
        assertTrue(CodigoConvite.validar("") is Validacao.Erro)
        assertEquals(Validacao.Ok, CodigoConvite.validar("PALM-7K2Q"))
    }

    @Test fun `apartamento aceita so digitos e nao comeca com zero`() {
        assertEquals("302", Apartamento.normalizar("ap 302b"))
        assertTrue(Apartamento.validar("") is Validacao.Erro)
        assertTrue(Apartamento.validar("012") is Validacao.Erro)
        assertEquals(Validacao.Ok, Apartamento.validar("302"))
    }

    @Test fun `pergunta tem tamanho minimo e maximo e precisa de letras`() {
        assertTrue(Pergunta.validar("   ") is Validacao.Erro)
        assertTrue(Pergunta.validar("oi") is Validacao.Erro)
        assertTrue(Pergunta.validar("123 456") is Validacao.Erro)
        assertTrue(Pergunta.validar("a".repeat(Pergunta.MAX + 1)) is Validacao.Erro)
        assertEquals(Validacao.Ok, Pergunta.validar("Posso furar parede às 9h?"))
        assertFalse(Pergunta.podeEnviar("oi"))
    }

    @Test fun `pdf valida tipo, tamanho e paginas`() {
        assertTrue(ArquivoPdf.validar("image/png", 10, 1) is Validacao.Erro)
        assertTrue(ArquivoPdf.validar("application/pdf", 0, 1) is Validacao.Erro)
        assertTrue(ArquivoPdf.validar("application/pdf", ArquivoPdf.TAMANHO_MAX_BYTES + 1, 1) is Validacao.Erro)
        assertTrue(ArquivoPdf.validar("application/pdf", 1000, null) is Validacao.Erro)
        assertTrue(ArquivoPdf.validar("application/pdf", 1000, ArquivoPdf.PAGINAS_MAX + 1) is Validacao.Erro)
        assertEquals(Validacao.Ok, ArquivoPdf.validar("application/pdf", 1000, 12))
    }

    @Test fun `resposta do sindico tem tamanho minimo`() {
        assertTrue(RespostaSindico.validar("ok") is Validacao.Erro)
        assertEquals(Validacao.Ok, RespostaSindico.validar("Pode, desde que use a guia."))
    }
}
