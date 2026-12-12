package br.com.sind.core.validation

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer

/** Filtros aplicados enquanto o usuário digita (TextFieldState + InputTransformation). */
private class Normalizar(private val f: (String) -> String) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val atual = asCharSequence().toString()
        val novo = f(atual)
        if (novo != atual) replace(0, length, novo)
    }
}

/** Caixa alta automática; só letras, números e hífen. */
val CodigoConviteFilter: InputTransformation = Normalizar(CodigoConvite::normalizar)

/** Pergunta é um parágrafo só: quebra de linha vira espaço. */
val SemQuebraDeLinha: InputTransformation = Normalizar { it.replace('\n', ' ') }

/** Só dígitos, até 5. */
val ApartamentoFilter: InputTransformation = Normalizar(Apartamento::normalizar)
