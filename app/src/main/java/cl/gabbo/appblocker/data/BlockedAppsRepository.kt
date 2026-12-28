package cl.gabbo.appblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Un único DataStore por app: este delegate debe vivir en el nivel superior.
internal val Context.blockedAppsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "appblocker_preferences"
)

/** Guarda la selección de apps bloqueadas como `Set<String>` de paquetes. */
class BlockedAppsRepository(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.blockedAppsDataStore

    val blockedPackages: Flow<Set<String>> = dataStore.data
        .map { preferences -> preferences[BLOCKED_PACKAGES] ?: emptySet() }
        .catch { error ->
            // Si el archivo se corrompe, empezamos con la lista vacía en vez de crashear.
            if (error is IOException) emit(emptySet()) else throw error
        }

    suspend fun setBlocked(packageName: String, blocked: Boolean) {
        dataStore.edit { preferences ->
            val current = preferences[BLOCKED_PACKAGES] ?: emptySet()
            preferences[BLOCKED_PACKAGES] =
                if (blocked) current + packageName else current - packageName
        }
    }

    private companion object {
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
    }
}
