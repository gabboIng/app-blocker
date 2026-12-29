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
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

/** Guarda las franjas horarias por app dentro del DataStore compartido. */
class ScheduleRepository(context: Context) {
    private val dataStore: DataStore<Preferences> =
        context.applicationContext.blockedAppsDataStore

    val schedules: Flow<List<Schedule>> = dataStore.data
        .map { preferences ->
            ScheduleCodec.decode(preferences[SCHEDULES] ?: emptySet())
        }
        .catch { error ->
            if (error is IOException) emit(emptyList()) else throw error
        }

    suspend fun addSchedule(
        packageName: String,
        start: LocalTime,
        end: LocalTime,
        days: Set<DayOfWeek>,
    ): Schedule? {
        val schedule = Schedule(
            id = UUID.randomUUID().toString(),
            packageName = packageName,
            start = start,
            end = end,
            days = days,
        )
        if (!schedule.isValid()) return null
        update { current -> current + schedule }
        return schedule
    }

    suspend fun updateSchedule(schedule: Schedule) {
        if (!schedule.isValid()) return
        update { current ->
            current.map { existing ->
                if (existing.id == schedule.id) schedule else existing
            }
        }
    }

    suspend fun deleteSchedule(id: String) {
        update { current -> current.filterNot { it.id == id } }
    }

    suspend fun deleteSchedulesForPackage(packageName: String) {
        update { current -> current.filterNot { it.packageName == packageName } }
    }

    private suspend fun update(transform: (List<Schedule>) -> List<Schedule>) {
        dataStore.edit { preferences ->
            val current = ScheduleCodec.decode(preferences[SCHEDULES] ?: emptySet())
            preferences[SCHEDULES] = ScheduleCodec.encode(transform(current))
        }
    }

    private companion object {
        val SCHEDULES = stringSetPreferencesKey("schedules")
    }
}
