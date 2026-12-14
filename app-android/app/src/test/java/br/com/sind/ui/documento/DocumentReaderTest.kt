package br.com.sind.ui.documento

import br.com.sind.core.model.BlocoDocumento
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentReaderTest {
    private val blocos = listOf(
        BlocoDocumento("Art. 13", 6, "Art. 13. ..."),
        BlocoDocumento("Art. 14", 7, "Art. 14. Das obras e reformas."),
        BlocoDocumento("Art. 14, § 1º", 7, "§ 1º ..."),
        BlocoDocumento("Art. 14, § 2º", 7, "§ 2º Aos sábados ..."),
        BlocoDocumento("Art. 15", 8, "Art. 15. ..."),
    )

    @Test fun `paragrafo citado marca so ele e rola ate o caput`() {
        assertEquals(setOf(3), blocosCitados(blocos, "Art. 14, § 2º"))
        assertEquals(1, indiceDeRolagem(blocos, "Art. 14, § 2º"))
    }

    @Test fun `artigo sem paragrafo exato marca o artigo inteiro`() {
        assertEquals(setOf(1, 2, 3), blocosCitados(blocos, "Art. 14, § 9º"))
    }

    @Test fun `referencia inexistente nao marca e nao rola`() {
        assertEquals(emptySet<Int>(), blocosCitados(blocos, "Art. 99"))
        assertEquals(-1, indiceDeRolagem(blocos, "Art. 99"))
    }
}
