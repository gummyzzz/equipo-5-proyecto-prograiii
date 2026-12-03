package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.PlanCuidado
import java.time.LocalDate

/*
 * Área 2 · Cómo se arma el plan de una persona cuidada que todavía no tiene uno.
 * Son funciones puras (sin Room ni Android), por eso se prueban con JUnit.
 */

/**
 * Nombre del plan con el primer nombre de la persona: "Rosa Mamani" → "Plan de Rosa".
 * Si el nombre viene vacío, devuelve "Plan de cuidados".
 */
fun nombrePlanPara(nombrePersona: String): String {
    val primerNombre = nombrePersona.trim().split(Regex("\\s+")).first()
    return if (primerNombre.isEmpty()) "Plan de cuidados" else "Plan de $primerNombre"
}

/**
 * Plan nuevo y vacío para la persona [personaId], que empieza en [hoy].
 * Lo usa [HabitosRepository.obtenerOCrearPlan] al agregar el primer hábito o recomendación.
 */
fun crearPlanPara(personaId: Long, nombrePersona: String, id: Long, hoy: LocalDate): PlanCuidado =
    PlanCuidado(
        id = id,
        personaId = personaId,
        nombre = nombrePlanPara(nombrePersona),
        fechaInicio = hoy
    )
