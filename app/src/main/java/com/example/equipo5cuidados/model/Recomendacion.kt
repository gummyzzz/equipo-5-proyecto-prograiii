package com.example.equipo5cuidados.model

/**
 * Recomendación de salud preventiva que viene de MyHealthfinder (área 2),
 * por ejemplo "Mantenga su corazón sano".
 *
 * Es información general: la app no decide nada clínico. El cuidador elige si la
 * agrega a un plan como hábito de rutina.
 *
 * @property id id del tema en MyHealthfinder (es texto, por ejemplo "25").
 */
data class Recomendacion(
    val id: String,
    val titulo: String
)
