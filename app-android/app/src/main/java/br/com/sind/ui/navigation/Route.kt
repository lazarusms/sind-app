package br.com.sind.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Rotas do app (Navigation 3: a pilha de navegação é uma lista de chaves). */
sealed interface Route : NavKey {
    @Serializable data object Splash : Route
    @Serializable data object Join : Route
    @Serializable data object Chat : Route
    /** [grifo] = a parte do trecho que respondeu à pergunta (o mesmo artigo pode responder perguntas diferentes). */
    @Serializable data class Source(val fonteId: String, val grifo: String) : Route
    /** Feature 003: documento completo rolado até [artigo], com o [grifo] destacado. */
    @Serializable data class Documento(val documentoId: String, val artigo: String, val grifo: String) : Route
    @Serializable data object Library : Route
    @Serializable data object Settings : Route
    @Serializable data object Sindico : Route
}
