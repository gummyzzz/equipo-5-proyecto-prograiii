package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.DetalleRecomendacion
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Recomendacion
import java.time.LocalDate

/**
 * Todo lo que la pantalla Plan necesita para dibujarse, en un solo objeto (área 2).
 * El [PlanViewModel] lo arma y la pantalla solo lo lee.
 *
 * @property personas personas cuidadas del área 1 (las del selector), tengan o no plan.
 * @property planes todos los planes con sus hábitos (vienen de Room).
 * @property personaSeleccionada persona cuyo plan se está viendo.
 * @property recomendaciones recomendaciones guardadas en la caché (vienen de Room).
 * @property textoBusqueda texto escrito en el buscador de recomendaciones.
 * @property recomendacionDelDia tema destacado del día elegido desde la caché local.
 * @property recomendacionesLeidas ids de recomendaciones marcadas como leídas.
 * @property recomendacionesGuardadas ids de recomendaciones guardadas para leer después.
 * @property hitos logros simples del cuidador calculados con Room y DataStore.
 * @property cargando true mientras se descargan las recomendaciones de la API.
 * @property error mensaje si la última descarga falló; null si salió bien.
 * @property mostrarInactivos si se muestran también los hábitos desactivados.
 */
data class PlanUiState(
    val personas: List<PersonaDelPlan> = emptyList(),
    val planes: List<PlanCuidado> = emptyList(),
    val personaSeleccionada: Long? = null,
    val recomendaciones: List<Recomendacion> = emptyList(),
    val textoBusqueda: String = "",
    val recomendacionDelDia: Recomendacion? = null,
    val recomendacionesLeidas: Set<String> = emptySet(),
    val recomendacionesGuardadas: Set<String> = emptySet(),
    val hitos: List<HitoCuidador> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val mostrarInactivos: Boolean = false
) {
    /** Persona elegida en el selector, o null mientras carga. */
    val personaActual: PersonaDelPlan?
        get() = personas.firstOrNull { it.id == personaSeleccionada }

    /** Plan de la persona seleccionada, o null si todavía no tiene plan. */
    val planSeleccionado: PlanCuidado?
        get() = planes.firstOrNull { it.personaId == personaSeleccionada }

    /** Resumen amable de los hábitos activos hoy para la persona seleccionada. */
    fun resumenPlan(hoy: LocalDate): String = construirResumenPlan(planSeleccionado, hoy)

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

/**
 * Estado del detalle de una recomendación (se pide en línea a la API).
 * Las tres variantes guardan la [recomendacion] tocada, para mostrar su título
 * y el botón "Agregar a mi plan" aunque el detalle no haya llegado.
 */
sealed class EstadoDetalle {
    abstract val recomendacion: Recomendacion

    /** Esperando la respuesta de la API. */
    data class Cargando(override val recomendacion: Recomendacion) : EstadoDetalle()

    /** El detalle llegó bien. */
    data class Listo(
        override val recomendacion: Recomendacion,
        val detalle: DetalleRecomendacion
    ) : EstadoDetalle()

    /** Falló (sin internet, error del servidor…). [mensaje] se muestra con un botón Reintentar. */
    data class Error(
        override val recomendacion: Recomendacion,
        val mensaje: String
    ) : EstadoDetalle()
}
