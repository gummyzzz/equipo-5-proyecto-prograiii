package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Programacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DatosAgendaTest {

    private val fecha = LocalDate.now()
    private val hora = LocalTime.of(8, 0)

    @Test
    fun ocurrenciaMantieneLaClaveAlReordenarPosponerYRenombrar() {
        val rutina = rutina(1L, hora)
        val otra = rutina(2L, hora)
        val plan = plan(100L, rutina, otra)

        val eventos = DatosAgenda.generarHoy(listOf(plan), fecha).filter { it.personaId == plan.personaId }
        val reordenados = DatosAgenda.generarHoy(
            listOf(plan.copy(habitos = listOf(otra, rutina.copy(titulo = "Rutina renombrada")))),
            fecha
        ).filter { it.personaId == plan.personaId }
        val evento = eventos.single { it.habito.id == rutina.id }

        assertEquals(eventos.map { it.clave }, reordenados.map { it.clave })
        assertEquals(evento.clave, evento.posponer(evento.horaVigente().plusMinutes(30)).clave)
        assertNotEquals(evento.clave, evento.copy(personaId = plan.personaId + 1).clave)
        assertNotEquals(evento.clave, evento.copy(fechaHoraPrevista = evento.fechaHoraPrevista.plusDays(1)).clave)
    }

    @Test
    fun reflejaHabitosVigentesDelPlanYDescartaHorariosRepetidos() {
        val rutina = rutina(1L, hora, hora, hora.plusHours(1))
        val nueva = rutina(2L, hora)
        val inactiva = rutina(3L, hora).copy(activo = false)
        val plan = plan(100L, rutina, inactiva)

        assertEquals(
            listOf(rutina.id, rutina.id),
            DatosAgenda.generarHoy(listOf(plan), fecha).filter { it.personaId == plan.personaId }
                .map { it.habito.id }
        )
        assertEquals(
            listOf(nueva.id),
            DatosAgenda.generarHoy(listOf(plan.copy(habitos = listOf(inactiva, nueva))), fecha)
                .filter { it.personaId == plan.personaId }.map { it.habito.id }
        )
    }

    @Test
    fun integraMedicamentosUnaVezYSeparaHabitosConElMismoId() {
        val personaId = 1L
        val medicamento = DatosMedicamentos.obtenerPorPersona(personaId).first()
        val horaMed = medicamento.programacion.horas.first()
        val rutina = rutina(medicamento.id, horaMed)
        val eventos = DatosAgenda.generarHoy(listOf(plan(personaId, medicamento, rutina)), fecha)
            .filter { it.personaId == personaId && it.habito.id == medicamento.id }

        assertEquals(medicamento.programacion.horas.size + 1, eventos.size)
        assertEquals(eventos.size, eventos.map { it.clave }.distinct().size)
        assertEquals(medicamento.programacion.horas.size, eventos.count { it.habito == medicamento })
    }

    private fun rutina(id: Long, vararg horas: LocalTime) = HabitoRutina(
        id = id,
        titulo = "Rutina",
        descripcion = "",
        fechaInicio = fecha,
        programacion = Programacion(horas = horas.toList()),
        categoria = "Cuidados"
    )

    private fun plan(personaId: Long, vararg habitos: Habito) = PlanCuidado(
        id = personaId,
        personaId = personaId,
        nombre = "Plan",
        fechaInicio = fecha,
        habitos = habitos.toList()
    )
}
