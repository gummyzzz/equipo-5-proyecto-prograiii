package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.util.Resultado

/**
 * Repositorio para sincronizar el Plan de hábitos y sus hábitos con SQLite Cloud (área 2).
 * Permite subir cambios (crear, cambiar activo, eliminar) y descargar hábitos desde la nube.
 */
interface NubePlanRepository {

    /** Sube un hábito creado al plan correspondiente en la nube. */
    suspend fun subirHabito(personaId: Long, planId: Long, habito: Habito): Resultado<Unit>

    /** Actualiza el estado activo/inactivo de un hábito en la nube. */
    suspend fun cambiarActivo(habitoId: Long, activo: Boolean): Resultado<Unit>

    /** Elimina un hábito y sus pasos asociados de la nube. */
    suspend fun eliminarHabito(habitoId: Long): Resultado<Unit>

    /** Descarga todos los hábitos de un plan desde la nube. */
    suspend fun descargarHabitos(planId: Long): Resultado<List<Habito>>
}
