package com.example.equipo5cuidados.model

/**
 * Detalle de una recomendación de MyHealthfinder (área 2): su título y sus secciones,
 * ya en texto simple (sin HTML). Solo se consulta en línea; no se guarda en Room.
 */
data class DetalleRecomendacion(
    val id: String,
    val titulo: String,
    val secciones: List<SeccionRecomendacion>
)

/** Una sección del detalle, por ejemplo "Lo básico: Resumen". */
data class SeccionRecomendacion(
    val titulo: String,
    val texto: String
)
