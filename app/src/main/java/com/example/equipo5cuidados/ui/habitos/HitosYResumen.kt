package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.data.datastore.ProgresoPlanPreferencias
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Recomendacion
import java.time.LocalDate

/*
 * Funciones puras (sin Android, Room ni DataStore) para calcular hitos del cuidador,
 * el resumen amable del plan y la recomendación del día. Se prueban con JUnit.
 */

/**
 * Un logro simple del cuidador para reconocer su constancia sin presiones ni castigos.
 */
data class HitoCuidador(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val completado: Boolean,
    val detalleProgreso: String
)

/** Acciones del cuidador sobre un plan que el ViewModel registra para los hitos. */
enum class AccionPlan {
    /** Creó un hábito desde cero con el formulario. */
    CREAR_HABITO,

    /** Agregó una recomendación al plan (desde el formulario prellenado). */
    AGREGAR_RECOMENDACION,

    /** Activó o desactivó un hábito. */
    CAMBIAR_ACTIVO,

    /** Borró un hábito (deslizando o con el botón). */
    ELIMINAR_HABITO
}

/**
 * true si la [accion] cuenta como "organizar el plan" de una persona para el hito
 * **Espíritu Ayni** (organizar el plan de más de una persona cuidada).
 *
 * Borrar **no** cuenta: con deslizar + "Deshacer" se podría ganar el logro sin haber
 * organizado nada. Solo cuentan las acciones que construyen el plan.
 * La regla vive aquí (función pura) para que el ViewModel la consulte y se pueda probar con JUnit.
 */
fun organizaElPlan(accion: AccionPlan): Boolean = when (accion) {
    AccionPlan.CREAR_HABITO, AccionPlan.AGREGAR_RECOMENDACION, AccionPlan.CAMBIAR_ACTIVO -> true
    AccionPlan.ELIMINAR_HABITO -> false
}

/**
 * Calcula los 4 hitos del cuidador a partir de los [planes] en Room y el [progreso] en DataStore:
 * - **Primer paso:** crear el primer hábito desde cero.
 * - **Plan equilibrado:** tener al menos 1 rutina, 1 medición y 1 seguimiento activos en un plan.
 * - **Cuidador informado:** leer 3 recomendaciones y agregar 1 al plan.
 * - **Espíritu Ayni:** organizar el plan de más de una persona cuidada.
 */
fun calcularHitos(
    planes: List<PlanCuidado>,
    progreso: ProgresoPlanPreferencias
): List<HitoCuidador> {
    val tienePlanEquilibrado = planes.any { plan ->
        val activos = plan.habitos.filter { it.activo }
        activos.any { it is HabitoRutina } &&
            activos.any { it is HabitoMedicion } &&
            activos.any { it is HabitoSeguimiento }
    }

    val leidas = progreso.recomendacionesLeidas.size
    val cuidadorInformado = leidas >= 3 && progreso.recomendacionAgregada
    val detalleInformado = buildString {
        append("${leidas.coerceAtMost(3)}/3 leídas")
        append(if (progreso.recomendacionAgregada) " · 1/1 agregada" else " · falta agregar 1")
    }

    val personasOrganizadas = progreso.personasOrganizadasIds.size
    val espirituAyni = personasOrganizadas >= 2

    return listOf(
        HitoCuidador(
            id = "primer_paso",
            titulo = "Primer paso",
            descripcion = "Crear tu primer hábito desde cero.",
            completado = progreso.primerHabitoCreado,
            detalleProgreso = if (progreso.primerHabitoCreado) "Logrado" else "0/1 creado"
        ),
        HitoCuidador(
            id = "plan_equilibrado",
            titulo = "Plan equilibrado",
            descripcion = "Tener al menos 1 rutina, 1 medición y 1 seguimiento activos para una persona.",
            completado = tienePlanEquilibrado,
            detalleProgreso = if (tienePlanEquilibrado) "Logrado" else "Falta completar los 3 tipos"
        ),
        HitoCuidador(
            id = "cuidador_informado",
            titulo = "Cuidador informado",
            descripcion = "Leer 3 recomendaciones y agregar 1 a un plan.",
            completado = cuidadorInformado,
            detalleProgreso = detalleInformado
        ),
        HitoCuidador(
            id = "espiritu_ayni",
            titulo = "Espíritu Ayni",
            descripcion = "Organizar el plan de más de una persona cuidada.",
            completado = espirituAyni,
            detalleProgreso = "${personasOrganizadas.coerceAtMost(2)}/2 personas"
        )
    )
}

/**
 * Arma un texto amable con el resumen del [plan] para la fecha [hoy],
 * por ejemplo: "3 hábitos activos hoy · 1 rutina · 1 medición · 1 seguimiento".
 */
fun construirResumenPlan(plan: PlanCuidado?, hoy: LocalDate): String {
    if (plan == null || plan.habitos.isEmpty()) {
        return "Aún no tiene hábitos registrados. Toca «Nuevo hábito» o agrega una recomendación."
    }

    val vigentes = plan.habitosVigentes(hoy)
    if (vigentes.isEmpty()) {
        val inactivos = plan.habitos.count { !it.activo }
        return if (inactivos > 0) {
            "0 hábitos activos hoy · $inactivos desactivado${if (inactivos == 1) "" else "s"}"
        } else {
            "0 hábitos activos hoy"
        }
    }

    val rutinas = vigentes.count { it is HabitoRutina }
    val mediciones = vigentes.count { it is HabitoMedicion }
    val seguimientos = vigentes.count { it is HabitoSeguimiento }

    val partes = mutableListOf(
        "${vigentes.size} ${if (vigentes.size == 1) "hábito activo hoy" else "hábitos activos hoy"}"
    )
    if (rutinas > 0) partes.add("$rutinas ${if (rutinas == 1) "rutina" else "rutinas"}")
    if (mediciones > 0) partes.add("$mediciones ${if (mediciones == 1) "medición" else "mediciones"}")
    if (seguimientos > 0) partes.add("$seguimientos ${if (seguimientos == 1) "seguimiento" else "seguimientos"}")

    return partes.joinToString(" · ")
}

/**
 * Elige 1 recomendación de [recomendaciones] según la fecha [hoy], sin internet.
 * Es determinista: el mismo día muestra el mismo tema aunque cambie el orden de entrada.
 */
fun elegirRecomendacionDelDia(
    recomendaciones: List<Recomendacion>,
    hoy: LocalDate
): Recomendacion? {
    if (recomendaciones.isEmpty()) return null
    val ordenadas = recomendaciones.sortedBy { it.id }
    val indice = ((hoy.toEpochDay() % ordenadas.size) + ordenadas.size).toInt() % ordenadas.size
    return ordenadas[indice]
}
