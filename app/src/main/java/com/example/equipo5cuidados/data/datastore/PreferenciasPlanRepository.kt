package com.example.equipo5cuidados.data.datastore

import kotlinx.coroutines.flow.Flow

/**
 * Contrato de las preferencias de la pantalla Plan (área 2).
 *
 * Permite que [com.example.equipo5cuidados.ui.habitos.PlanViewModel] dependa de esta
 * interfaz (principio D de SOLID) y pueda probarse con una implementación falsa en
 * memoria sin necesitar DataStore ni Android.
 */
interface PreferenciasPlanRepository {

    /** Id de la persona elegida la última vez, o null si nunca se eligió una. */
    val personaSeleccionada: Flow<Long?>

    /** true si se deben mostrar también los hábitos desactivados. */
    val mostrarInactivos: Flow<Boolean>

    /** Hitos del cuidador y conjuntos de recomendaciones leídas y guardadas. */
    val progreso: Flow<ProgresoPlanPreferencias>

    /** Guarda la persona seleccionada. */
    suspend fun guardarPersona(id: Long)

    /** Guarda si se muestran los hábitos desactivados. */
    suspend fun cambiarMostrarInactivos(mostrar: Boolean)

    /** Marca el hito "Primer paso" y registra que se organizó el plan de [personaId]. */
    suspend fun registrarHabitoCreado(personaId: Long)

    /** Marca que se agregó al menos una recomendación y registra a [personaId]. */
    suspend fun registrarRecomendacionAgregada(personaId: Long)

    /** Registra que el cuidador organizó hábitos en el plan de [personaId]. */
    suspend fun registrarPersonaOrganizada(personaId: Long)

    /** Marca una recomendación como leída (por ejemplo, al abrir su detalle). */
    suspend fun marcarRecomendacionLeida(id: String)

    /** Cambia entre leída y no leída la recomendación [id]. */
    suspend fun alternarRecomendacionLeida(id: String)

    /** Guarda o quita de "Para leer después" la recomendación [id]. */
    suspend fun alternarRecomendacionGuardada(id: String)
}
