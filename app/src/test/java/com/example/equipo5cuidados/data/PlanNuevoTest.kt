package com.example.equipo5cuidados.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pruebas de [nombrePlanPara] y [crearPlanPara]: el plan nuevo de una persona cuidada. */
class PlanNuevoTest {

    @Test
    fun nombrePlan_usaElPrimerNombre() {
        assertEquals("Plan de Rosa", nombrePlanPara("Rosa Mamani"))
        assertEquals("Plan de Juan", nombrePlanPara("  Juan   Quispe "))
    }

    @Test
    fun nombrePlan_sinNombre_usaUnTextoGeneral() {
        assertEquals("Plan de cuidados", nombrePlanPara("   "))
    }

    @Test
    fun crearPlan_quedaVacioYUnidoALaPersona() {
        val hoy = LocalDate.of(2026, 12, 3)

        val plan = crearPlanPara(personaId = 4, nombrePersona = "Ana Flores", id = 99, hoy = hoy)

        assertEquals(99L, plan.id)
        assertEquals(4L, plan.personaId)
        assertEquals("Plan de Ana", plan.nombre)
        assertEquals(hoy, plan.fechaInicio)
        assertTrue(plan.habitos.isEmpty())
    }
}
