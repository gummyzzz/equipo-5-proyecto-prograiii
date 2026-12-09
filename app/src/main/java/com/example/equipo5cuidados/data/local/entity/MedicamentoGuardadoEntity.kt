package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.model.Inventario
import com.example.equipo5cuidados.model.Programacion
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "medicamentos_guardados")
data class MedicamentoGuardadoEntity(
    @PrimaryKey val id: Long,
    val titulo: String,
    val descripcion: String,
    val nombre: String,
    val dosisIndicada: String,
    val cantidadPorToma: Double,
    val unidad: String,
    val colorIdentificacion: String,
    val cantidadDisponible: Double?,
    val umbralDosis: Int?,
    val horaMinutos: Int = 480
) {
    fun toHabitoMedicamento(): HabitoMedicamento {
        val hora = (horaMinutos / 60).coerceIn(0, 23)
        val minuto = (horaMinutos % 60).coerceIn(0, 59)
        val inv = if (cantidadDisponible != null && umbralDosis != null) {
            Inventario(
                cantidadDisponible = cantidadDisponible,
                umbralDosis = umbralDosis
            )
        } else {
            null
        }
        return HabitoMedicamento(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            fechaInicio = LocalDate.now(),
            fechaFin = null,
            activo = true,
            programacion = Programacion(
                frecuencia = Frecuencia.DIARIA,
                horas = listOf(LocalTime.of(hora, minuto))
            ),
            nombre = nombre,
            dosisIndicada = dosisIndicada,
            cantidadPorToma = cantidadPorToma,
            unidad = unidad,
            colorIdentificacion = colorIdentificacion,
            inventario = inv
        )
    }

    companion object {
        fun fromHabitoMedicamento(med: HabitoMedicamento): MedicamentoGuardadoEntity {
            val primeraHora = med.programacion.horas.firstOrNull() ?: LocalTime.of(8, 0)
            return MedicamentoGuardadoEntity(
                id = med.id,
                titulo = med.titulo,
                descripcion = med.descripcion,
                nombre = med.nombre,
                dosisIndicada = med.dosisIndicada,
                cantidadPorToma = med.cantidadPorToma,
                unidad = med.unidad,
                colorIdentificacion = med.colorIdentificacion,
                cantidadDisponible = med.inventario?.cantidadDisponible,
                umbralDosis = med.inventario?.umbralDosis,
                horaMinutos = primeraHora.hour * 60 + primeraHora.minute
            )
        }
    }
}
