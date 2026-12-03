package com.example.equipo5cuidados.data.remote.dto

import com.google.gson.annotations.SerializedName

/*
 * Área 2 · DTO de MyHealthfinder v4: `itemlist.json?Type=topic&Lang=es`.
 * Copiados de la respuesta REAL (verificada con curl.exe el 2026-12-03):
 *
 * {
 *   "Result": {
 *     "Error": "False",              <- es texto, no booleano
 *     "Total": 103,
 *     "Query": { ... },              <- no se usa; Gson lo ignora
 *     "Language": "Spanish",
 *     "Items": {
 *       "Item": [
 *         { "Type": "Topic", "Id": "25", "Title": "Mantenga su corazón sano",
 *           "ParentId": "-1", "TranslationId": "25" }, ...
 *       ]
 *     }
 *   }
 * }
 *
 * Los campos son nulos por seguridad: si la API cambia, Gson deja null en vez de cerrar la app.
 */

/** Respuesta completa de la lista de temas. */
data class TemasResponseDto(
    @SerializedName("Result") val result: ResultDto?
)

/** Bloque "Result": estado de la consulta y los temas. */
data class ResultDto(
    @SerializedName("Error") val error: String?,
    @SerializedName("Total") val total: Int?,
    @SerializedName("Language") val language: String?,
    @SerializedName("Items") val items: ItemsDto?
)

/** Bloque "Items": envuelve la lista "Item". */
data class ItemsDto(
    @SerializedName("Item") val item: List<TemaDto>?
)

/** Un tema de salud preventiva, por ejemplo "Mantenga su corazón sano". */
data class TemaDto(
    @SerializedName("Type") val type: String?,
    @SerializedName("Id") val id: String?,
    @SerializedName("Title") val title: String?,
    @SerializedName("ParentId") val parentId: String?,
    @SerializedName("TranslationId") val translationId: String?
)
