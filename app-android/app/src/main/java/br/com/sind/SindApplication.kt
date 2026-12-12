package br.com.sind

import android.app.Application
import android.content.Context
import br.com.sind.data.FakeSindRepository
import br.com.sind.data.PdfInspector
import br.com.sind.data.SindRepository
import br.com.sind.data.UserPreferences

class SindApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/**
 * Injeção de dependência manual (simples o bastante para o tamanho do projeto).
 * Para ligar o backend: trocar FakeSindRepository por uma implementação remota.
 */
class AppContainer(context: Context) {
    val preferences = UserPreferences(context)
    val repository: SindRepository = FakeSindRepository()
    val pdfInspector = PdfInspector(context)
}
