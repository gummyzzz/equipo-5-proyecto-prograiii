package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.data.DatosPersonas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de [aPersonaDelPlan] con los datos reales del área 1 (solo lectura).
 * Si el área 1 cambia sus datos de ejemplo, estas pruebas avisan.
 */
class PersonaDelPlanTest {

    private fun personaDelPlan(id: Long): PersonaDelPlan? =
        DatosPersonas.buscar(id)?.aPersonaDelPlan(DatosPersonas::buscar)

    @Test
    fun selector_muestraSoloPersonasCuidadas() {
        val nombres = DatosPersonas.personasCuidadas()
            .mapNotNull { it.aPersonaDelPlan(DatosPersonas::buscar) }
            .map { it.nombre }

        assertEquals(listOf("Rosa Mamani", "Juan Quispe"), nombres)
    }

    @Test
    fun rosa_esCuidadaPorLucia() {
        assertEquals(listOf("Lucía Mamani"), personaDelPlan(1)!!.cuidadoPor)
    }

    @Test
    fun juan_esCuidadoPorRosaYLucia() {
        assertEquals(listOf("Rosa Mamani", "Lucía Mamani"), personaDelPlan(2)!!.cuidadoPor)
    }

    @Test
    fun lucia_soloEsCuidadora_noTienePlan() {
        assertNull(personaDelPlan(3))
    }
}
