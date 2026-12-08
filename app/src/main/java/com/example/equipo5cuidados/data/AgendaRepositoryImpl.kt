package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.RegistroActividadDao
import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity
import com.example.equipo5cuidados.model.OrigenRegistro
import com.example.equipo5cuidados.model.RegistroActividad
import com.example.equipo5cuidados.model.RegistroAgenda
import com.example.equipo5cuidados.model.ResultadoRegistro
import com.example.equipo5cuidados.model.ValorRegistrado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

class AgendaRepositoryImpl(
    private val dao: RegistroActividadDao
) : AgendaRepository {

    override fun observarRegistros(
        fecha: LocalDate,
        personaId: Long?
    ): Flow<List<RegistroAgenda>> =
        dao.observarRegistros(fecha.toString(), fecha.plusDays(1).toString(), personaId)
            .map { entidades -> entidades.map { it.aModelo() } }

    override suspend fun guardarRegistro(registro: RegistroAgenda): Boolean =
        dao.insertar(registro.aEntidad()) != -1L
}

private fun RegistroAgenda.aEntidad(): RegistroActividadEntity =
    RegistroActividadEntity(
        clave = clave,
        habitoId = habitoId,
        personaId = personaId,
        fechaHoraPrevista = fechaHoraPrevista.toString(),
        fechaHoraReal = registro.fechaHoraReal.toString(),
        resultado = registro.resultado.name,
        origen = registro.origen.name,
        cuidadorId = registro.cuidadorId,
        observacion = registro.observacion,
        avisoPrevioConfirmado = registro.avisoPrevioConfirmado,
        valorNumero = registro.valor?.numero,
        valorSiNo = registro.valor?.siNo,
        valorTexto = registro.valor?.texto,
        titulo = titulo,
        unidad = unidad,
        nombrePersona = nombrePersona,
        nombreCuidador = nombreCuidador
    )

private fun RegistroActividadEntity.aModelo(): RegistroAgenda =
    RegistroAgenda(
        clave = clave,
        habitoId = habitoId,
        personaId = personaId,
        fechaHoraPrevista = LocalDateTime.parse(fechaHoraPrevista),
        titulo = titulo,
        unidad = unidad,
        nombrePersona = nombrePersona,
        nombreCuidador = nombreCuidador,
        registro = RegistroActividad(
            id = id,
            fechaHoraReal = LocalDateTime.parse(fechaHoraReal),
            resultado = ResultadoRegistro.valueOf(resultado),
            origen = OrigenRegistro.valueOf(origen),
            cuidadorId = cuidadorId,
            observacion = observacion,
            avisoPrevioConfirmado = avisoPrevioConfirmado,
            valor = if (valorNumero != null || valorSiNo != null || valorTexto != null) {
                ValorRegistrado(numero = valorNumero, siNo = valorSiNo, texto = valorTexto)
            } else {
                null
            }
        )
    )
