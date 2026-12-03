package com.example.equipo5cuidados.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Un solo DataStore para las preferencias del Plan, guardado en el archivo
 * `preferencias_plan.preferences_pb`. Se declara como extensión de [Context] para que
 * exista una única instancia en toda la app.
 */
private val Context.dataStorePlan by preferencesDataStore(name = "preferencias_plan")

/**
 * Preferencias de la pantalla Plan (área 2), guardadas con **DataStore Preferences**.
 *
 * **¿Room o DataStore?**
 * - **Room** guarda **DATOS**: tablas con muchas filas y relaciones (planes, hábitos,
 *   pasos, caché de recomendaciones). Se consultan con SQL.
 * - **DataStore** guarda **PREFERENCIAS pequeñas** en forma de clave-valor (por ejemplo,
 *   "persona_seleccionada = 2"). No tiene tablas ni consultas. Reemplaza a SharedPreferences:
 *   trabaja con corrutinas y Flow, y no bloquea el hilo principal.
 *
 * Aquí se guarda:
 * - la persona seleccionada, para que al reabrir la app se vea el mismo plan;
 * - si se muestran los hábitos desactivados.
 *
 * @param contexto contexto de la app (se usa para llegar al DataStore).
 */
class PreferenciasPlan(private val contexto: Context) {

    /** Id de la persona elegida la última vez, o null si nunca se eligió una. */
    val personaSeleccionada: Flow<Long?> =
        contexto.dataStorePlan.data.map { preferencias ->
            preferencias[LLAVE_PERSONA_SELECCIONADA]
        }

    /** true si se deben mostrar también los hábitos desactivados (por defecto, false). */
    val mostrarInactivos: Flow<Boolean> =
        contexto.dataStorePlan.data.map { preferencias ->
            preferencias[LLAVE_MOSTRAR_INACTIVOS] ?: false
        }

    /** Guarda la persona seleccionada. */
    suspend fun guardarPersona(id: Long) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_PERSONA_SELECCIONADA] = id
        }
    }

    /** Guarda si se muestran los hábitos desactivados. */
    suspend fun cambiarMostrarInactivos(mostrar: Boolean) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_MOSTRAR_INACTIVOS] = mostrar
        }
    }

    companion object {
        private val LLAVE_PERSONA_SELECCIONADA = longPreferencesKey("persona_seleccionada")
        private val LLAVE_MOSTRAR_INACTIVOS = booleanPreferencesKey("mostrar_inactivos")
    }
}
