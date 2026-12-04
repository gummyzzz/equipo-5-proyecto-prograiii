package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.EventoAgenda
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.PlanCuidado
import java.time.LocalDate

object DatosAgenda {

    fun generarHoy(
        planes: List<PlanCuidado>,
        hoy: LocalDate = LocalDate.now()
    ): List<EventoAgenda> {
        val medicamentos = DatosMedicamentos.porPersona.flatMap { (personaId, habitos) ->
            habitos.filter { it.estaVigente(hoy) }.flatMap { it.ocurrencias(personaId, hoy) }
        }
        val actividades = planes.flatMap { plan ->
            plan.habitosVigentes(hoy).flatMap { it.ocurrencias(plan.personaId, hoy) }
        }

        return (medicamentos + actividades)
            .distinctBy { it.clave }
            .sortedWith(compareBy<EventoAgenda> { it.fechaHoraPrevista }.thenBy { it.clave })
    }

    private fun Habito.ocurrencias(personaId: Long, fecha: LocalDate): List<EventoAgenda> =
        programacion.ocurrenciasEn(fecha, fechaInicio).map { prevista ->
            EventoAgenda(habito = this, personaId = personaId, fechaHoraPrevista = prevista)
        }
}
