package com.example.equipo5cuidados.ui.habitos

import androidx.compose.foundation.lazy.LazyListState

/*
 * Reglas del encabezado que se achica al bajar en la pantalla Plan (área 2).
 *
 * El problema que evitan (rebote): si la lista es apenas más larga que la pantalla, al achicar
 * el encabezado la lista gana espacio y de pronto cabe completa. Entonces la lista vuelve sola
 * al principio, el encabezado se agranda, la lista ya no cabe... y así sin parar.
 */

/**
 * true si el encabezado grande debe pasar a la versión compacta.
 *
 * Se achica solo si se cumplen las dos cosas:
 * 1. Se bajó más de [margenPx] (o el primer elemento ya salió de la pantalla), para que un
 *    roce no lo achique.
 * 2. La lista **sigue necesitando desplazarse con el encabezado chico**: lo que sobra
 *    ([recorridoTotal]) es mayor que lo que se gana al achicar ([gananciaPx]) más el margen.
 *    No alcanza con que "no quepa con el encabezado grande": si sobran 100 dp y al achicar se
 *    ganan 300 dp, la lista cabría completa y el encabezado rebotaría.
 *
 * Volver a agrandarse no se decide aquí: solo ocurre cuando la lista está exactamente arriba.
 * Es una función pura para poder probarla con JUnit.
 *
 * @param indice primer elemento visible de la lista.
 * @param desplazamiento cuánto (px) se desplazó ese primer elemento.
 * @param recorridoTotal cuánto (px) se puede desplazar la lista en total con el encabezado grande.
 * @param gananciaPx cuánto alto (px) gana la lista al achicar (encabezado, selector y barra).
 * @param margenPx margen para no achicar con movimientos pequeños (48 dp en px).
 */
fun debeAchicarse(
    indice: Int,
    desplazamiento: Int,
    recorridoTotal: Int,
    gananciaPx: Int,
    margenPx: Int
): Boolean {
    val bajoLoSuficiente = indice > 0 || desplazamiento > margenPx
    val sigueSinCaber = recorridoTotal > gananciaPx + margenPx
    return bajoLoSuficiente && sigueSinCaber
}

/**
 * Cuántos px se puede desplazar la lista en total: alto del contenido menos alto de la ventana.
 *
 * Usa `layoutInfo`. Si todos los elementos se ven (listas cortas, justo donde podría haber
 * rebote) el cálculo es exacto; si no, se estima con el alto promedio de los visibles, lo que
 * alcanza para saber que una lista larga sobra de sobra.
 */
fun LazyListState.recorridoTotal(): Int {
    val info = layoutInfo
    val visibles = info.visibleItemsInfo
    if (visibles.isEmpty()) return 0
    val espacio = info.mainAxisItemSpacing
    val contenido = if (visibles.size == info.totalItemsCount) {
        visibles.last().offset + visibles.last().size - visibles.first().offset
    } else {
        val promedio = visibles.sumOf { it.size + espacio } / visibles.size
        promedio * info.totalItemsCount - espacio
    }
    val total = contenido + info.beforeContentPadding + info.afterContentPadding
    return (total - info.viewportSize.height).coerceAtLeast(0)
}
