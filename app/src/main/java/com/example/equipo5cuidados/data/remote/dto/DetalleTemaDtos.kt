package com.example.equipo5cuidados.data.remote.dto

import com.google.gson.annotations.SerializedName

/*
 * Área 2 · DTO de MyHealthfinder v4: `topicsearch.json?TopicId={id}&Lang=es`.
 * Copiados de la respuesta REAL (verificada con curl.exe el 2026-12-03, TopicId=25):
 *
 * {
 *   "Result": {
 *     "Error": "False", "Total": 1, "Query": { ... }, "Language": "Spanish",
 *     "Resources": {
 *       "Resource": [
 *         { "Type": "Topic", "Id": "25", "Title": "Mantenga su corazón sano",
 *           "Categories": "La salud del corazón",
 *           "AccessibleVersion": "https://odphp.health.gov/espanol/...",
 *           "Sections": {
 *             "section": [                       <- en minúsculas en el JSON real
 *               { "Title": "Lo básico: Resumen", "Content": "<p>…</p><ul><li>…</li></ul>" }, ...
 *             ]
 *           }, ... }
 *       ]
 *     }
 *   }
 * }
 *
 * Si el id no existe, la API responde "Total": 0 y NO trae "Resources".
 * Solo se copian los campos que usa la app; Gson ignora el resto.
 */

/** Respuesta completa del detalle de un tema. */
data class DetalleTemaResponseDto(
    @SerializedName("Result") val result: DetalleResultDto?
)

/** Bloque "Result" del detalle. */
data class DetalleResultDto(
    @SerializedName("Error") val error: String?,
    @SerializedName("Total") val total: Int?,
    @SerializedName("Language") val language: String?,
    @SerializedName("Resources") val resources: RecursosDto?
)

/** Bloque "Resources": envuelve la lista "Resource". */
data class RecursosDto(
    @SerializedName("Resource") val resource: List<RecursoDto>?
)

/** Un tema con su contenido. */
data class RecursoDto(
    @SerializedName("Type") val type: String?,
    @SerializedName("Id") val id: String?,
    @SerializedName("Title") val title: String?,
    @SerializedName("Categories") val categories: String?,
    @SerializedName("AccessibleVersion") val accessibleVersion: String?,
    @SerializedName("Sections") val sections: SeccionesDto?
)

/** Bloque "Sections": la lista se llama "section", en minúsculas. */
data class SeccionesDto(
    @SerializedName("section") val section: List<SeccionDto>?
)

/** Una sección del tema. [content] viene en HTML. */
data class SeccionDto(
    @SerializedName("Title") val title: String?,
    @SerializedName("Content") val content: String?
)
