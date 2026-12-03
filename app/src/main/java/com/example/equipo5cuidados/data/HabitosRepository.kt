package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Recomendacion
import kotlinx.coroutines.flow.Flow

/**
 * Planes de cuidado y sus hábitos (área 2), guardados en Room.
 *
 * El ViewModel depende de esta interfaz, no de la implementación (principio D de SOLID):
 * así se podría cambiar Room por otra fuente sin tocar el ViewModel.
 */
interface HabitosRepository {

    /**
     * Todos los planes, cada uno con sus hábitos y los pasos de sus rutinas ya armados.
     * Se vuelve a emitir solo cada vez que cambia algo en las tablas.
     */
    fun observarPlanes(): Flow<List<PlanCuidado>>

    /** Si la base está vacía (primera vez que se abre la app), guarda los datos de ejemplo de [DatosHabitos]. */
    suspend fun sembrarSiVacio()

    /** Activa o desactiva el hábito [habitoId]. El cambio queda guardado aunque se cierre la app. */
    suspend fun cambiarActivo(habitoId: Long, activo: Boolean)

    /**
     * Convierte una [recomendacion] en un hábito de rutina del plan [planId]:
     * categoría "Recomendación", diario a las 09:00, desde hoy.
     */
    suspend fun agregarDesdeRecomendacion(planId: Long, recomendacion: Recomendacion)

    /**
     * Guarda un [habito] nuevo (ya validado) en el plan [planId], con sus pasos si es una rutina.
     * Los medicamentos (área 3) no se guardan aquí y se ignoran.
     */
    suspend fun agregarHabito(planId: Long, habito: Habito)

    /** Borra el hábito [habitoId] y, si es una rutina, también sus pasos. */
    suspend fun eliminarHabito(habitoId: Long)

    /**
     * Devuelve el id del plan de la persona [personaId]. Si todavía no tiene plan,
     * crea uno vacío ("Plan de <nombre>") en Room y devuelve su id.
     * Se usa justo antes de agregar el primer hábito o recomendación de una persona.
     */
    suspend fun obtenerOCrearPlan(personaId: Long, nombrePersona: String): Long
}
