package com.example.equipo5cuidados.ui.habitos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Verifica que todas las plantillas rápidas son válidas al construir un hábito. */
class PlantillasHabitoTest {

    @Test
    fun todasLasPlantillas_pasanValidacionSinErrores() {
        val hoy = LocalDate.of(2026, 12, 3)

        assertEquals(4, PLANTILLAS_HABITO.size)

        PLANTILLAS_HABITO.forEachIndexed { indice, plantilla ->
            val validacion = construirHabito(plantilla.datos, id = (indice + 1).toLong(), hoy = hoy)
            assertTrue("Errores en ${plantilla.nombre}: ${validacion.errores}", validacion.errores.isEmpty())
            assertNotNull(validacion.habito)
        }
    }
}
