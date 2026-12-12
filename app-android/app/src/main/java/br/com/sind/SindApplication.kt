package br.com.sind

import android.app.Application
import android.content.Context
import br.com.sind.data.FakeSindRepository
import br.com.sind.data.PdfInspector
import br.com.sind.data.SindRepository
import br.com.sind.data.UserPreferences
import br.com.sind.data.remote.RemoteSindRepository

class SindApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/**
 * Injeção de dependência manual (simples o bastante para o tamanho do projeto).
 * Feature 002: no debug, as perguntas vão ao backend (BuildConfig.SIND_API_URL); o resto segue
 * fictício. `-Psind.fake=true` (ou o build de release) usa só o FakeSindRepository.
 */
class AppContainer(context: Context) {
    val preferences = UserPreferences(context)
    val repository: SindRepository =
        if (BuildConfig.USAR_BACKEND && BuildConfig.SIND_API_URL.isNotBlank()) {
            RemoteSindRepository(BuildConfig.SIND_API_URL, FakeSindRepository())
        } else {
            FakeSindRepository()
        }
    val pdfInspector = PdfInspector(context)
}
