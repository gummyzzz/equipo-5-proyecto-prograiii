package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.data.DatosHabitos
import com.example.equipo5cuidados.data.datastore.ProgresoPlanPreferencias
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.model.Recomendacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Pruebas unitarias de hitos del cuidador, resumen del plan y recomendación del día. */
class HitosYResumenTest {

    private val hoy = LocalDate.of(2026, 12, 3)

    @Test
    fun calcularHitos_sinProgresoYPlanIncompleto_ningunoEstaCompletado() {
        val planSoloRutina = PlanCuidado(
            id = 1,
            personaId = 1,
            nombre = "Plan de Rosa",
            fechaInicio = hoy,
            habitos = listOf(
                HabitoRutina(
                    id = 10,
                    titulo = "Caminata",
                    descripcion = "",
                    fechaInicio = hoy,
                    programacion = Programacion(horas = listOf(LocalTime.of(9, 0))),
                    categoria = "Movilidad"
                )
            )
        )

        val hitos = calcularHitos(listOf(planSoloRutina), ProgresoPlanPreferencias())

        assertEquals(4, hitos.size)
        assertTrue(hitos.none { it.completado })
    }

    @Test
    fun calcularHitos_conProgresoYPlanEquilibrado_todosCompletados() {
        val progreso = ProgresoPlanPreferencias(
            primerHabitoCreado = true,
            recomendacionAgregada = true,
            personasOrganizadasIds = setOf(1L, 2L),
            recomendacionesLeidas = setOf("25", "30", "40")
        )

        val hitos = calcularHitos(DatosHabitos.planes, progreso).associateBy { it.id }

        assertTrue(hitos.getValue("primer_paso").completado)
        assertTrue(hitos.getValue("plan_equilibrado").completado)
        assertTrue(hitos.getValue("cuidador_informado").completado)
        assertTrue(hitos.getValue("espiritu_ayni").completado)
    }

    /**
     * Simula lo que el ViewModel anota en DataStore: solo se guarda la persona
     * si la acción organiza el plan ([organizaElPlan]).
     */
    private fun personasOrganizadasTras(acciones: List<Pair<Long, AccionPlan>>): Set<Long> =
        acciones.filter { (_, accion) -> organizaElPlan(accion) }.map { it.first }.toSet()

    private fun espirituAyniCompletado(personas: Set<Long>): Boolean =
        calcularHitos(emptyList(), ProgresoPlanPreferencias(personasOrganizadasIds = personas))
            .first { it.id == "espiritu_ayni" }.completado

    @Test
    fun espirituAyni_construirElPlanDeDosPersonas_seGana() {
        // Las tres acciones que construyen un plan cuentan.
        assertTrue(organizaElPlan(AccionPlan.CREAR_HABITO))
        assertTrue(organizaElPlan(AccionPlan.AGREGAR_RECOMENDACION))
        assertTrue(organizaElPlan(AccionPlan.CAMBIAR_ACTIVO))

        val personas = personasOrganizadasTras(
            listOf(1L to AccionPlan.CREAR_HABITO, 2L to AccionPlan.AGREGAR_RECOMENDACION)
        )
        assertTrue(espirituAyniCompletado(personas))

        val conInterruptor = personasOrganizadasTras(
            listOf(1L to AccionPlan.CAMBIAR_ACTIVO, 2L to AccionPlan.CAMBIAR_ACTIVO)
        )
        assertTrue(espirituAyniCompletado(conInterruptor))
    }

    @Test
    fun espirituAyni_soloBorrarHabitos_noSeGana() {
        assertFalse(organizaElPlan(AccionPlan.ELIMINAR_HABITO))

        // Deslizar + Deshacer en los planes de dos personas no debe ganar el logro.
        val personas = personasOrganizadasTras(
            listOf(1L to AccionPlan.ELIMINAR_HABITO, 2L to AccionPlan.ELIMINAR_HABITO)
        )
        assertTrue(personas.isEmpty())
        assertFalse(espirituAyniCompletado(personas))

        // Organizar a una persona y solo borrar en la otra tampoco alcanza (1/2).
        val mezcla = personasOrganizadasTras(
            listOf(1L to AccionPlan.CREAR_HABITO, 2L to AccionPlan.ELIMINAR_HABITO)
        )
        assertFalse(espirituAyniCompletado(mezcla))
    }

    @Test
    fun cuidadorInformado_tresLeidasSinAgregarAlPlan_noSeCompleta() {
        val progreso = ProgresoPlanPreferencias(
            recomendacionesLeidas = setOf("1", "2", "3"),
            recomendacionAgregada = false
        )

        val hito = calcularHitos(emptyList(), progreso).first { it.id == "cuidador_informado" }

        assertFalse(hito.completado)
    }

    @Test
    fun construirResumenPlan_planDeRosa_cuentaTiposActivos() {
        val resumen = construirResumenPlan(DatosHabitos.planes.first(), LocalDate.now())

        assertEquals("3 hábitos activos hoy · 1 rutina · 1 medición · 1 seguimiento", resumen)
    }

    @Test
    fun construirResumenPlan_sinPlan_muestraMensajeAmable() {
        val resumen = construirResumenPlan(null, hoy)

        assertTrue(resumen.contains("Aún no tiene hábitos"))
    }

    @Test
    fun elegirRecomendacionDelDia_esDeterministaYCambiaConLaFecha() {
        val lista = listOf(
            Recomendacion("10", "Tema A"),
            Recomendacion("20", "Tema B"),
            Recomendacion("30", "Tema C")
        )

        val delDia1 = elegirRecomendacionDelDia(lista, hoy)
        val delDia1MismaListaDesordenada = elegirRecomendacionDelDia(lista.reversed(), hoy)
        val delDia2 = elegirRecomendacionDelDia(lista, hoy.plusDays(1))

        assertNotNull(delDia1)
        assertEquals(delDia1, delDia1MismaListaDesordenada)
        assertTrue(delDia1 != delDia2)
        assertNull(elegirRecomendacionDelDia(emptyList(), hoy))
    }
}
