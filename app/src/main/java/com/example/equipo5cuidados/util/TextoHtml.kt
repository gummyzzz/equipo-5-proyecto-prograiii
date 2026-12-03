package com.example.equipo5cuidados.util

/**
 * Convierte un fragmento HTML (como el de MyHealthfinder) en texto simple para mostrar.
 *
 * Es Kotlin puro (no usa clases de Android), así se puede probar con JUnit.
 * Pasos:
 * 1. Los elementos de lista (`<li>`) empiezan con "• ".
 * 2. Los finales de párrafo, títulos, listas y `<br>` se vuelven saltos de línea.
 * 3. Se borran todas las demás etiquetas (`<a …>`, `<strong>`…), dejando su texto.
 * 4. Se traducen las entidades más comunes (`&amp;`, `&nbsp;`…).
 * 5. Se quitan espacios repetidos y líneas vacías de más.
 */
fun quitarEtiquetasHtml(html: String): String {
    val conSaltos = html
        .replace(Regex("(?i)<li[^>]*>"), "\n• ")
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|li|ul|ol|h[1-6]|div)>"), "\n")
        .replace(Regex("(?i)<(p|h[1-6]|div)[^>]*>"), "\n")

    val sinEtiquetas = conSaltos.replace(Regex("<[^>]+>"), "")

    val conEntidades = sinEtiquetas
        .replace("&nbsp;", " ")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&") // al final, para no crear entidades nuevas

    return conEntidades
        .lines()
        .map { it.replace(Regex("[ \\t]+"), " ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}
