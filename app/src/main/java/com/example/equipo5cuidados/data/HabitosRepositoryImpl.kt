package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.model.Recomendacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalTime

/**
 * Implementación de [HabitosRepository] con Room.
 *
 * @param planDao tabla `planes_cuidado`.
 * @param habitoDao tablas `habitos` y `pasos_rutina`.
 */
class HabitosRepositoryImpl(
    private val planDao: PlanDao,
    private val habitoDao: HabitoDao
) : HabitosRepository {

    /** Evita que dos toques rápidos creen dos planes para la misma persona. */
    private val candadoPlanes = Mutex()

    /**
     * Junta tres Flows de Room con `combine`: planes, hábitos y pasos.
     * Cada vez que cambia cualquiera de las tres tablas, se arma de nuevo la lista:
     * 1. agrupa los pasos por hábito y los hábitos por plan;
     * 2. convierte cada fila al modelo con los mapeadores.
     */
    override fun observarPlanes(): Flow<List<PlanCuidado>> =
        combine(
            planDao.observarPlanes(),
            habitoDao.observarHabitos(),
            habitoDao.observarPasos()
        ) { planes, habitos, pasos ->
            val pasosPorHabito = pasos.groupBy { it.habitoId }
            val habitosPorPlan = habitos.groupBy { it.planId }
            planes.map { plan ->
                val habitosDelPlan = habitosPorPlan[plan.id].orEmpty().map { habito ->
                    habito.aModelo(pasosPorHabito[habito.id].orEmpty())
                }
                plan.aModelo(habitosDelPlan)
            }
        }

    /**
     * Guarda [DatosHabitos.planes] solo si no hay ningún plan.
     * El orden importa por las claves foráneas: primero planes, luego hábitos, luego pasos.
     * Los medicamentos (área 3) se descartan con `mapNotNull`, porque `aEntidad` devuelve null.
     */
    override suspend fun sembrarSiVacio() {
        if (planDao.contarPlanes() > 0) return

        val planes = DatosHabitos.planes
        planDao.insertarPlanes(planes.map { it.aEntidad() })
        habitoDao.insertarHabitos(
            planes.flatMap { plan -> plan.habitos.mapNotNull { it.aEntidad(plan.id) } }
        )
        habitoDao.insertarPasos(
            planes.flatMap { plan ->
                plan.habitos.filterIsInstance<HabitoRutina>().flatMap { it.pasosAEntidades() }
            }
        )
    }

    /** Actualiza solo la columna `activo` del hábito. */
    override suspend fun cambiarActivo(habitoId: Long, activo: Boolean) {
        habitoDao.cambiarActivo(habitoId, activo)
    }

    /** Crea un [HabitoRutina] sin pasos a partir de la recomendación y lo guarda. */
    override suspend fun agregarDesdeRecomendacion(planId: Long, recomendacion: Recomendacion) {
        val habito = HabitoRutina(
            id = System.currentTimeMillis(),
            titulo = recomendacion.titulo,
            descripcion = "Recomendación general de MyHealthfinder.",
            fechaInicio = LocalDate.now(),
            programacion = Programacion(horas = listOf(LocalTime.of(9, 0))),
            categoria = "Recomendación"
        )
        agregarHabito(planId, habito)
    }

    /**
     * Guarda la fila del hábito y, si es una rutina, sus pasos dentro de una misma transacción
     * de Room ([HabitoDao.insertarHabitoConPasos]).
     * `aEntidad` devuelve null para los medicamentos: en ese caso no se guarda nada.
     */
    override suspend fun agregarHabito(planId: Long, habito: Habito) {
        val entidad = habito.aEntidad(planId) ?: return
        val pasos = if (habito is HabitoRutina) habito.pasosAEntidades() else emptyList()
        habitoDao.insertarHabitoConPasos(entidad, pasos)
    }

    /** Borra solo la fila del hábito: los pasos se van por el CASCADE de la clave foránea. */
    override suspend fun eliminarHabito(habitoId: Long) {
        habitoDao.eliminarHabito(habitoId)
    }

    /**
     * Busca el plan de la persona; si no existe, lo crea con [crearPlanPara].
     * El `Mutex` hace que buscar y crear ocurran de a una vez (sin duplicados).
     */
    override suspend fun obtenerOCrearPlan(personaId: Long, nombrePersona: String): Long =
        candadoPlanes.withLock {
            planDao.buscarPorPersona(personaId)?.id ?: run {
                val plan = crearPlanPara(personaId, nombrePersona, System.currentTimeMillis(), LocalDate.now())
                planDao.insertarPlanes(listOf(plan.aEntidad()))
                plan.id
            }
        }
}
