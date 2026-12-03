package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Recomendacion
import java.time.LocalDate

/**
 * Todo lo que la pantalla Plan necesita para dibujarse, en un solo objeto (área 2).
 * El [PlanViewModel] lo arma y la pantalla solo lo lee.
 *
 * @property planes todos los planes con sus hábitos (vienen de Room).
 * @property personaSeleccionada persona cuyo plan se está viendo.
 * @property recomendaciones recomendaciones guardadas en la caché (vienen de Room).
 * @property cargando true mientras se descargan las recomendaciones de la API.
 * @property error mensaje si la última descarga falló; null si salió bien.
 * @property mostrarInactivos si se muestran también los hábitos desactivados.
 */
data class PlanUiState(
    val planes: List<PlanCuidado> = emptyList(),
    val personaSeleccionada: Long? = null,
    val recomendaciones: List<Recomendacion> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val mostrarInactivos: Boolean = false
) {
    /** Plan de la persona seleccionada, o null si todavía no hay planes. */
    val planSeleccionado: PlanCuidado?
        get() = planes.firstOrNull { it.personaId == personaSeleccionada }

    /**
     * Hábitos que se muestran en la lista:
     * - los activos, si están vigentes en la fecha [hoy];
     * - los desactivados, solo si [mostrarInactivos] es true.
     */
    fun habitosVisibles(hoy: LocalDate): List<Habito> =
        planSeleccionado?.habitos.orEmpty().filter { habito ->
            if (habito.activo) habito.estaVigente(hoy) else mostrarInactivos
        }
}
