package br.com.sind.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PdfInfo(
    val nome: String,
    val mime: String?,
    val tamanhoBytes: Long?,
    /** null = não foi possível abrir (corrompido, com senha…). */
    val paginas: Int?,
)

/** Lê nome, tamanho e número de páginas de um PDF escolhido pelo síndico (validação local antes do envio). */
class PdfInspector(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun inspecionar(uri: Uri): PdfInfo = withContext(Dispatchers.IO) {
        var nome = "documento.pdf"
        var tamanho: Long? = null
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { nome = c.getString(it) ?: nome }
                c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { tamanho = c.getLong(it) }
            }
        }
        val paginas = runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { pfd -> PdfRenderer(pfd).use { it.pageCount } }
        }.getOrNull()
        PdfInfo(nome = nome, mime = resolver.getType(uri), tamanhoBytes = tamanho, paginas = paginas)
    }
}
