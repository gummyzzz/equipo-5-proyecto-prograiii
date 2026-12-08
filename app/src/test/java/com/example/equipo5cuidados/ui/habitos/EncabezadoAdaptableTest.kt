package com.example.equipo5cuidados.ui.habitos

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [debeAchicarse]: el encabezado se achica sin rebotar. */
class EncabezadoAdaptableTest {

    private val margen = 126       // 48 dp en un teléfono de densidad ~2,6
    private val ganancia = 900     // lo que gana la lista al achicar (encabezado + selector + barra)

    @Test
    fun listaLarga_bajandoMasDelMargen_seAchica() {
        assertTrue(debeAchicarse(indice = 0, desplazamiento = 200, recorridoTotal = 3000, gananciaPx = ganancia, margenPx = margen))
        assertTrue(debeAchicarse(indice = 2, desplazamiento = 0, recorridoTotal = 3000, gananciaPx = ganancia, margenPx = margen))
    }

    @Test
    fun listaLarga_unRoce_noSeAchica() {
        assertFalse(debeAchicarse(indice = 0, desplazamiento = 40, recorridoTotal = 3000, gananciaPx = ganancia, margenPx = margen))
    }

    @Test
    fun listaApenasMasLarga_queCabriaConEncabezadoChico_noSeAchica() {
        // Sobran 300 px con el encabezado grande, pero al achicar se ganan 900: cabría completa
        // y el encabezado rebotaría. No debe achicarse aunque se haya bajado todo lo posible.
        assertFalse(debeAchicarse(indice = 1, desplazamiento = 300, recorridoTotal = 300, gananciaPx = ganancia, margenPx = margen))
        // Justo en el límite (sobra lo mismo que se gana + margen) tampoco.
        assertFalse(debeAchicarse(indice = 1, desplazamiento = 0, recorridoTotal = ganancia + margen, gananciaPx = ganancia, margenPx = margen))
    }
}
