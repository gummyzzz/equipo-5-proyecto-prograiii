package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.remote.PlanNubeApiService
import com.example.equipo5cuidados.data.remote.dto.CambiarActivoCuerpo
import com.example.equipo5cuidados.data.remote.dto.EliminarHabitoCuerpo
import com.example.equipo5cuidados.data.remote.dto.PlanNubeCuerpo
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.util.Resultado
import com.example.equipo5cuidados.util.llamarApi
import kotlinx.coroutines.CancellationException

/**
 * Implementación de [NubePlanRepository] usando [PlanNubeApiService] y [PlanDao].
 * Envuelve las llamadas en [llamarApi] para manejar fallos de red o servidor de forma segura.
 */
class NubePlanRepositoryImpl(
    private val api: PlanNubeApiService,
    private val planDao: PlanDao
) : NubePlanRepository {

    override suspend fun subirHabito(personaId: Long, planId: Long, habito: Habito): Resultado<Unit> =
        llamarApi {
            val entidad = habito.aEntidad(planId) ?: return@llamarApi Unit
            val pasos = if (habito is HabitoRutina) habito.pasosAEntidades() else emptyList()

            // Intentar guardar el plan primero (si falla, se ignora según especificación)
            val planEntity = planDao.buscarPorPersona(personaId)
            if (planEntity != null) {
                try {
                    api.guardarPlan(
                        PlanNubeCuerpo(
                            id = planEntity.id,
                            personaId = planEntity.personaId,
                            nombre = planEntity.nombre,
                            fechaInicio = planEntity.fechaInicio
                        )
                    )
                } catch (e: CancellationException) {
                    // Si la corrutina se canceló (por ejemplo, al cerrar la pantalla), debe detenerse de verdad.
                    throw e
                } catch (_: Exception) {
                    // Ignorar error al guardar plan si aún no está desplegado o falla
                }
            }

            api.crearHabito(entidad.aCuerpoNube(pasos))
            Unit
        }

    override suspend fun cambiarActivo(habitoId: Long, activo: Boolean): Resultado<Unit> =
        llamarApi {
            api.cambiarActivo(CambiarActivoCuerpo(id = habitoId, activo = activo))
            Unit
        }

    override suspend fun eliminarHabito(habitoId: Long): Resultado<Unit> =
        llamarApi {
            api.eliminarHabito(EliminarHabitoCuerpo(id = habitoId))
            Unit
        }

    /**
     * Descarga los hábitos del plan [planId] con sus pasos.
     *
     * Es "todo o nada": si falla la descarga de los pasos de cualquier rutina, falla toda la
     * descarga ([Resultado.Error]) y quien llama no guarda nada en Room. Así no se reemplaza
     * una rutina local por una copia sin pasos.
     */
    override suspend fun descargarHabitos(planId: Long): Resultado<List<Habito>> =
        llamarApi {
            val respuestaHabitos = api.obtenerHabitosDePlan(planId)
            val dtos = respuestaHabitos.data

            dtos.map { dto ->
                val entidad = dto.aEntidad()
                val pasosEntidad = if (dto.tipo == TipoHabito.RUTINA.name) {
                    val respPasos = api.obtenerPasosDeRutina(dto.id)
                    respPasos.data.map { p -> PasoRutinaEntity(habitoId = p.habitoId, orden = p.orden, instruccion = p.instruccion) }
                } else {
                    emptyList()
                }
                entidad.aModelo(pasosEntidad)
            }
        }
}
