package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.Habito

/**
 * Lo que hace falta para deshacer un borrado (área 2): el [habito] completo, con su id y,
 * si es una rutina, sus pasos; y el [planId] al que pertenecía.
 *
 * Se guarda solo en memoria en el [PlanViewModel] mientras se ve la Snackbar "Deshacer".
 * El plan no viene dentro de [Habito], por eso se guarda aparte.
 */
data class HabitoEliminado(
    val habito: Habito,
    val planId: Long
)
