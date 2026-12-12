package br.com.sind.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.sind.core.model.Condominio
import br.com.sind.core.model.Perfil
import br.com.sind.core.model.Unidade
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sind_prefs")

data class AppSettings(
    val largeText: Boolean,
    /** null = seguir o sistema (padrão da spec). */
    val darkMode: Boolean?,
    val unidade: Unidade?,
)

/** Preferências que ficam no aparelho: unidade vinculada, texto grande e modo escuro. */
class UserPreferences(context: Context) {
    private val store = context.applicationContext.dataStore

    private object K {
        val largeText = booleanPreferencesKey("large_text")
        val darkMode = booleanPreferencesKey("dark_mode")
        val condoId = stringPreferencesKey("condo_id")
        val condoNome = stringPreferencesKey("condo_nome")
        val bloco = stringPreferencesKey("bloco")
        val apto = stringPreferencesKey("apto")
        val perfil = stringPreferencesKey("perfil")
        val isSindico = booleanPreferencesKey("is_sindico")
    }

    val settings: Flow<AppSettings> = store.data.map { p ->
        val condoId = p[K.condoId]
        val unidade = if (condoId != null) {
            Unidade(
                condominio = Condominio(condoId, p[K.condoNome].orEmpty(), ficticio = true, blocos = emptyList()),
                bloco = p[K.bloco].orEmpty(),
                apto = p[K.apto].orEmpty(),
                perfil = Perfil.entries.firstOrNull { it.name == p[K.perfil] } ?: Perfil.Inquilino,
                isSindico = p[K.isSindico] ?: false,
            )
        } else {
            null
        }
        AppSettings(largeText = p[K.largeText] ?: false, darkMode = p[K.darkMode], unidade = unidade)
    }

    suspend fun setLargeText(on: Boolean) = store.edit { it[K.largeText] = on }

    suspend fun setDarkMode(on: Boolean) = store.edit { it[K.darkMode] = on }

    suspend fun salvarUnidade(u: Unidade) = store.edit {
        it[K.condoId] = u.condominio.id
        it[K.condoNome] = u.condominio.nome
        it[K.bloco] = u.bloco
        it[K.apto] = u.apto
        it[K.perfil] = u.perfil.name
        it[K.isSindico] = u.isSindico
    }

    suspend fun sair() = store.edit {
        it.remove(K.condoId); it.remove(K.condoNome); it.remove(K.bloco)
        it.remove(K.apto); it.remove(K.perfil); it.remove(K.isSindico)
    }
}
