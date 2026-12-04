package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.Persona

/**
 * Lo que la pantalla Plan necesita de una persona cuidada (área 2).
 * Se arma solo LEYENDO los datos del área 1 (personas guardadas en Room); no los modifica.
 *
 * @property cuidadoPor nombres de quienes la cuidan, por ejemplo ["Lucía Mamani"].
 */
data class PersonaDelPlan(
    val id: Long,
    val nombre: String,
    val cuidadoPor: List<String>
)

/**
 * Convierte una [Persona] cuidada en [PersonaDelPlan].
 * Los ids de `personaCuidada.cuidadoPor` se cambian por nombres con [buscar]
 * (en la app, una búsqueda en la lista que llega de Room); los ids que no existen se ignoran.
 *
 * @return null si la persona no es cuidada (no puede tener plan).
 */
fun Persona.aPersonaDelPlan(buscar: (Long) -> Persona?): PersonaDelPlan? {
    val cuidado = personaCuidada ?: return null
    return PersonaDelPlan(
        id = id,
        nombre = nombre,
        cuidadoPor = cuidado.cuidadoPor.mapNotNull { idCuidador -> buscar(idCuidador)?.nombre }
    )
}
