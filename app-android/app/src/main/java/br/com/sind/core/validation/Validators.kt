package br.com.sind.core.validation

/*
 * Validações locais (no aparelho). Servem para dar retorno rápido ao usuário;
 * o backend continua sendo a autoridade e deve validar tudo de novo.
 * Funções puras: fáceis de cobrir com testes unitários depois.
 */

sealed interface Validacao {
    data object Ok : Validacao
    data class Erro(val mensagem: String) : Validacao
}

val Validacao.mensagemOuNull: String? get() = (this as? Validacao.Erro)?.mensagem

object CodigoConvite {
    const val MIN = 6
    const val MAX = 12

    /** Caixa alta automática, só letras, números e hífen. */
    fun normalizar(entrada: String): String =
        entrada.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }.take(MAX + 2)

    /** Quantos caracteres "valem" (hífen é só visual). */
    fun significativos(codigo: String): Int = codigo.count { it != '-' }

    fun formatoValido(codigo: String): Boolean = significativos(codigo) in MIN..MAX

    fun validar(codigo: String): Validacao = when {
        codigo.isBlank() -> Validacao.Erro("Digite o código que o síndico enviou.")
        significativos(codigo) < MIN -> Validacao.Erro("O código tem pelo menos $MIN caracteres.")
        significativos(codigo) > MAX -> Validacao.Erro("Código longo demais. Confira com o síndico.")
        else -> Validacao.Ok
    }
}

object Apartamento {
    const val MAX = 5

    fun normalizar(entrada: String): String = entrada.filter(Char::isDigit).take(MAX)

    fun validar(apto: String): Validacao = when {
        apto.isBlank() -> Validacao.Erro("Informe o número do apartamento.")
        apto.startsWith("0") -> Validacao.Erro("Número inválido. Ex.: 302")
        else -> Validacao.Ok
    }
}

object Pergunta {
    const val MIN = 5
    const val MAX = 300
    /** A partir daqui o contador de caracteres aparece. */
    const val AVISO = 250

    fun podeEnviar(texto: String): Boolean = texto.trim().length in MIN..MAX

    fun validar(texto: String): Validacao {
        val t = texto.trim()
        return when {
            t.isEmpty() -> Validacao.Erro("Escreva sua pergunta.")
            t.length < MIN -> Validacao.Erro("Escreva um pouco mais para eu entender.")
            t.length > MAX -> Validacao.Erro("Pergunta longa demais: use até $MAX caracteres.")
            !t.any(Char::isLetter) -> Validacao.Erro("Escreva a pergunta com palavras.")
            else -> Validacao.Ok
        }
    }
}

object RespostaSindico {
    const val MIN = 10
    const val MAX = 1000

    fun validar(texto: String): Validacao {
        val t = texto.trim()
        return when {
            t.length < MIN -> Validacao.Erro("Escreva uma resposta com pelo menos $MIN caracteres.")
            t.length > MAX -> Validacao.Erro("Use até $MAX caracteres.")
            else -> Validacao.Ok
        }
    }
}

object ArquivoPdf {
    const val TAMANHO_MAX_BYTES = 20L * 1024 * 1024
    const val PAGINAS_MAX = 300

    fun validar(mime: String?, tamanhoBytes: Long?, paginas: Int?): Validacao = when {
        mime != null && mime != "application/pdf" -> Validacao.Erro("Envie um arquivo PDF.")
        tamanhoBytes == null -> Validacao.Erro("Não consegui ler o arquivo.")
        tamanhoBytes == 0L -> Validacao.Erro("O arquivo está vazio.")
        tamanhoBytes > TAMANHO_MAX_BYTES -> Validacao.Erro("O PDF passa de 20 MB. Divida em partes menores.")
        paginas == null -> Validacao.Erro("Não consegui abrir o PDF. Ele pode estar corrompido ou protegido por senha.")
        paginas == 0 -> Validacao.Erro("O PDF não tem páginas.")
        paginas > PAGINAS_MAX -> Validacao.Erro("O PDF tem mais de $PAGINAS_MAX páginas.")
        else -> Validacao.Ok
    }
}
