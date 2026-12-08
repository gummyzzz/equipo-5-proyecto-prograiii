package com.example.equipo5cuidados.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
 * Progreso del cuidador e historial pequeño de lectura guardado en DataStore (área 2).
 * No requiere tablas ni migraciones de Room.
 */
data class ProgresoPlanPreferencias(
    val primerHabitoCreado: Boolean = false,
    val recomendacionAgregada: Boolean = false,
    val personasOrganizadasIds: Set<Long> = emptySet(),
    val recomendacionesLeidas: Set<String> = emptySet(),
    val recomendacionesGuardadas: Set<String> = emptySet()
)

/**
 * Preferencias de la pantalla Plan (área 2), guardadas con **DataStore Preferences**.
 *
 * **¿Room o DataStore?**
 * - **Room** guarda **DATOS**: tablas con muchas filas y relaciones (planes, hábitos,
 *   pasos, caché de recomendaciones). Se consultan con SQL.
 * - **DataStore** guarda **PREFERENCIAS pequeñas** en forma de clave-valor (por ejemplo,
 *   "persona_seleccionada = 2", logros simples o conjuntos cortos de ids).
 *   Reemplaza a SharedPreferences: trabaja con corrutinas y Flow, y no bloquea el hilo principal.
 *
 * @param contexto contexto de la app (se usa para llegar al DataStore).
 */
class PreferenciasPlan(private val contexto: Context) : PreferenciasPlanRepository {

    /** Id de la persona elegida la última vez, o null si nunca se eligió una. */
    override val personaSeleccionada: Flow<Long?> =
        contexto.dataStorePlan.data.map { preferencias ->
            preferencias[LLAVE_PERSONA_SELECCIONADA]
        }

    /** true si se deben mostrar también los hábitos desactivados (por defecto, false). */
    override val mostrarInactivos: Flow<Boolean> =
        contexto.dataStorePlan.data.map { preferencias ->
            preferencias[LLAVE_MOSTRAR_INACTIVOS] ?: false
        }

    /** Hitos del cuidador y conjuntos de recomendaciones leídas y guardadas. */
    override val progreso: Flow<ProgresoPlanPreferencias> =
        contexto.dataStorePlan.data.map { preferencias ->
            ProgresoPlanPreferencias(
                primerHabitoCreado = preferencias[LLAVE_PRIMER_HABITO_CREADO] ?: false,
                recomendacionAgregada = preferencias[LLAVE_RECOMENDACION_AGREGADA] ?: false,
                personasOrganizadasIds = preferencias[LLAVE_PERSONAS_ORGANIZADAS]
                    .orEmpty()
                    .mapNotNull { it.toLongOrNull() }
                    .toSet(),
                recomendacionesLeidas = preferencias[LLAVE_RECOMENDACIONES_LEIDAS].orEmpty(),
                recomendacionesGuardadas = preferencias[LLAVE_RECOMENDACIONES_GUARDADAS].orEmpty()
            )
        }

    /** Guarda la persona seleccionada. */
    override suspend fun guardarPersona(id: Long) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_PERSONA_SELECCIONADA] = id
        }
    }

    /** Guarda si se muestran los hábitos desactivados. */
    override suspend fun cambiarMostrarInactivos(mostrar: Boolean) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_MOSTRAR_INACTIVOS] = mostrar
        }
    }

    /** Marca el hito "Primer paso" y registra que se organizó el plan de [personaId]. */
    override suspend fun registrarHabitoCreado(personaId: Long) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_PRIMER_HABITO_CREADO] = true
            preferencias[LLAVE_PERSONAS_ORGANIZADAS] =
                preferencias[LLAVE_PERSONAS_ORGANIZADAS].orEmpty() + personaId.toString()
        }
    }

    /** Marca que se agregó al menos una recomendación y registra a [personaId]. */
    override suspend fun registrarRecomendacionAgregada(personaId: Long) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_RECOMENDACION_AGREGADA] = true
            preferencias[LLAVE_PERSONAS_ORGANIZADAS] =
                preferencias[LLAVE_PERSONAS_ORGANIZADAS].orEmpty() + personaId.toString()
        }
    }

    /** Registra que el cuidador organizó hábitos en el plan de [personaId]. */
    override suspend fun registrarPersonaOrganizada(personaId: Long) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_PERSONAS_ORGANIZADAS] =
                preferencias[LLAVE_PERSONAS_ORGANIZADAS].orEmpty() + personaId.toString()
        }
    }

    /** Marca una recomendación como leída (por ejemplo, al abrir su detalle). */
    override suspend fun marcarRecomendacionLeida(id: String) {
        contexto.dataStorePlan.edit { preferencias ->
            preferencias[LLAVE_RECOMENDACIONES_LEIDAS] =
                preferencias[LLAVE_RECOMENDACIONES_LEIDAS].orEmpty() + id
        }
    }

    /** Cambia entre leída y no leída la recomendación [id]. */
    override suspend fun alternarRecomendacionLeida(id: String) {
        contexto.dataStorePlan.edit { preferencias ->
            val actuales = preferencias[LLAVE_RECOMENDACIONES_LEIDAS].orEmpty()
            preferencias[LLAVE_RECOMENDACIONES_LEIDAS] =
                if (id in actuales) actuales - id else actuales + id
        }
    }

    /** Guarda o quita de "Para leer después" la recomendación [id]. */
    override suspend fun alternarRecomendacionGuardada(id: String) {
        contexto.dataStorePlan.edit { preferencias ->
            val actuales = preferencias[LLAVE_RECOMENDACIONES_GUARDADAS].orEmpty()
            preferencias[LLAVE_RECOMENDACIONES_GUARDADAS] =
                if (id in actuales) actuales - id else actuales + id
        }
    }

    companion object {
        private val LLAVE_PERSONA_SELECCIONADA = longPreferencesKey("persona_seleccionada")
        private val LLAVE_MOSTRAR_INACTIVOS = booleanPreferencesKey("mostrar_inactivos")
        private val LLAVE_PRIMER_HABITO_CREADO = booleanPreferencesKey("primer_habito_creado")
        private val LLAVE_RECOMENDACION_AGREGADA = booleanPreferencesKey("recomendacion_agregada")
        private val LLAVE_PERSONAS_ORGANIZADAS = stringSetPreferencesKey("personas_organizadas")
        private val LLAVE_RECOMENDACIONES_LEIDAS = stringSetPreferencesKey("recomendaciones_leidas")
        private val LLAVE_RECOMENDACIONES_GUARDADAS = stringSetPreferencesKey("recomendaciones_guardadas")
    }
}
