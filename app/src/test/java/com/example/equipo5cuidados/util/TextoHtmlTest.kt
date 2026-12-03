package com.example.equipo5cuidados.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pruebas de [quitarEtiquetasHtml] con HTML parecido al de MyHealthfinder. */
class TextoHtmlTest {

    @Test
    fun parrafosYListas_seVuelvenLineasYPuntos() {
        val html = "<p>Para ayudar, usted puede:</p><ul>" +
            "<li data-list-item-id=\"e1\">Mantenerse activo</li>" +
            "<li data-list-item-id=\"e2\">Dormir lo suficiente</li></ul>"

        assertEquals(
            "Para ayudar, usted puede:\n• Mantenerse activo\n• Dormir lo suficiente",
            quitarEtiquetasHtml(html)
        )
    }

    @Test
    fun enlacesYEntidades_quedaSoloElTexto() {
        val html = "<h4>¿Corro riesgo?</h4><p><a href=\"https://x\">Más información</a> &amp; ayuda&nbsp;aquí</p>"

        assertEquals("¿Corro riesgo?\nMás información & ayuda aquí", quitarEtiquetasHtml(html))
    }
}
