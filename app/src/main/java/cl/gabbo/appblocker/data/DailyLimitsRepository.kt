package cl.gabbo.appblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Guarda el límite diario en minutos por paquete. Ausente = sin límite. */
class DailyLimitsRepository(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.blockedAppsDataStore

    val dailyLimits: Flow<Map<String, Int>> = dataStore.data
        .map { preferences ->
            DailyLimitCodec.decode(preferences[DAILY_LIMITS] ?: emptySet())
        }
        .catch { error ->
            if (error is IOException) emit(emptyMap()) else throw error
        }

    suspend fun setLimit(packageName: String, minutes: Int?) {
        if (packageName.isBlank()) return
        dataStore.edit { preferences ->
            val current = DailyLimitCodec
                .decode(preferences[DAILY_LIMITS] ?: emptySet())
                .toMutableMap()
            if (minutes == null || minutes <= 0) {
                current.remove(packageName)
            } else {
                current[packageName] = minutes
            }
            preferences[DAILY_LIMITS] = DailyLimitCodec.encode(current)
        }
    }

    private companion object {
        val DAILY_LIMITS = stringSetPreferencesKey("daily_limits")
    }
}
