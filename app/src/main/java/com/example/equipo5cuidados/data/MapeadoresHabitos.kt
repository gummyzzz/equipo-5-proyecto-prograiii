package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity
import com.example.equipo5cuidados.data.remote.dto.HabitoNubeCuerpo
import com.example.equipo5cuidados.data.remote.dto.HabitoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PasoNubeCuerpo
import com.example.equipo5cuidados.data.remote.dto.RecursoDto
import com.example.equipo5cuidados.data.remote.dto.TemaDto
import com.example.equipo5cuidados.model.DetalleRecomendacion
import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.PasoRutina
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.SeccionRecomendacion
import com.example.equipo5cuidados.util.quitarEtiquetasHtml
import com.example.equipo5cuidados.model.TipoHabito
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/*
 * Área 2 · Mapeadores entre el modelo (lo que usa la app) y las entidades (lo que guarda Room).
 *
 * Son funciones de extensión: se leen como si fueran métodos de la clase,
 * por ejemplo `plan.aEntidad()` o `entidad.aModelo(pasos)`.
 *
 * Fechas y horas viajan como texto ISO:
 *  - LocalDate  <-> "2026-12-03"
 *  - LocalTime  <-> "09:00"
 *  - listas     <-> texto separado por comas ("09:00,17:00", "MONDAY,FRIDAY")
 */

// ---------- Plan ----------

/** Convierte un [PlanCuidado] en su fila de `planes_cuidado` (sin los hábitos). */
fun PlanCuidado.aEntidad(): PlanCuidadoEntity = PlanCuidadoEntity(
    id = id,
    personaId = personaId,
    nombre = nombre,
    fechaInicio = fechaInicio.toString()
)

/** Arma un [PlanCuidado] a partir de su fila y de sus [habitos] ya convertidos. */
fun PlanCuidadoEntity.aModelo(habitos: List<Habito>): PlanCuidado = PlanCuidado(
    id = id,
    personaId = personaId,
    nombre = nombre,
    fechaInicio = LocalDate.parse(fechaInicio),
    habitos = habitos
)

// ---------- Hábito (modelo -> entidad) ----------

/**
 * Convierte un [Habito] en su fila de la tabla `habitos` del plan [planId].
 *
 * Las columnas comunes se llenan siempre. El `when` llena solo las columnas del tipo
 * que corresponde; las demás quedan en `null`.
 *
 * Devuelve `null` para [HabitoMedicamento]: los medicamentos son del área 3 y no se
 * guardan en esta tabla. Al guardar una lista, usar `mapNotNull { it.aEntidad(planId) }`.
 */
fun Habito.aEntidad(planId: Long): HabitoEntity? {
    val comun = HabitoEntity(
        id = id,
        planId = planId,
        tipo = tipo().name,
        titulo = titulo,
        descripcion = descripcion,
        fechaInicio = fechaInicio.toString(),
        fechaFin = fechaFin?.toString(),
        activo = activo,
        frecuencia = programacion.frecuencia.name,
        horas = programacion.horas.joinToString(",") { it.toString() },
        diasSemana = programacion.diasSemana.joinToString(",") { it.name },
        cadaNDias = programacion.cadaNDias
    )
    return when (this) {
        is HabitoRutina -> comun.copy(categoria = categoria)
        is HabitoMedicion -> comun.copy(
            tipoMedicion = tipoMedicion,
            unidad = unidad,
            minimoValido = minimoValido,
            maximoValido = maximoValido
        )
        is HabitoSeguimiento -> comun.copy(
            pregunta = pregunta,
            formato = formato.name,
            escalaMin = escalaMin,
            escalaMax = escalaMax
        )
        // Área 3 (Willy): los medicamentos no se guardan en la tabla del área 2.
        is HabitoMedicamento -> null
    }
}

/** Convierte los pasos de una rutina en filas de `pasos_rutina`, unidas por el id del hábito. */
fun HabitoRutina.pasosAEntidades(): List<PasoRutinaEntity> =
    pasos.map { paso ->
        PasoRutinaEntity(habitoId = id, orden = paso.orden, instruccion = paso.instruccion)
    }

// ---------- Hábito (entidad -> modelo) ----------

/**
 * Convierte una fila de `habitos` en el [Habito] que corresponde según la columna `tipo`.
 *
 * @param pasos pasos de rutina de ESTE hábito (solo se usan si es una rutina).
 * @throws IllegalStateException si `tipo` no es RUTINA, MEDICION ni SEGUIMIENTO
 *   (no debería pasar: solo esos tres se guardan en la tabla).
 */
fun HabitoEntity.aModelo(pasos: List<PasoRutinaEntity>): Habito {
    val inicio = LocalDate.parse(fechaInicio)
    val fin = fechaFin?.let { LocalDate.parse(it) }
    val programacion = aProgramacion()

    return when (TipoHabito.valueOf(tipo)) {
        TipoHabito.RUTINA -> HabitoRutina(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            fechaInicio = inicio,
            fechaFin = fin,
            activo = activo,
            programacion = programacion,
            categoria = categoria.orEmpty(),
            pasos = pasos.map { PasoRutina(it.orden, it.instruccion) }
        )
        TipoHabito.MEDICION -> HabitoMedicion(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            fechaInicio = inicio,
            fechaFin = fin,
            activo = activo,
            programacion = programacion,
            tipoMedicion = tipoMedicion.orEmpty(),
            unidad = unidad.orEmpty(),
            minimoValido = minimoValido ?: 0.0,
            maximoValido = maximoValido ?: 0.0
        )
        TipoHabito.SEGUIMIENTO -> HabitoSeguimiento(
            id = id,
            titulo = titulo,
            descripcion = descripcion,
            fechaInicio = inicio,
            fechaFin = fin,
            activo = activo,
            programacion = programacion,
            pregunta = pregunta.orEmpty(),
            formato = formato?.let { FormatoEntrada.valueOf(it) } ?: FormatoEntrada.TEXTO,
            escalaMin = escalaMin,
            escalaMax = escalaMax
        )
        // Área 3: los medicamentos no se guardan en esta tabla.
        TipoHabito.MEDICAMENTO -> error("La tabla habitos no guarda medicamentos (área 3)")
    }
}

// ---------- Recomendaciones (MyHealthfinder) ----------

/**
 * Convierte un tema de la API en su fila de `recomendaciones_cache`.
 * Devuelve `null` si al tema le falta el id o el título. Quita los espacios de más
 * (algunos títulos de la API terminan en espacio).
 */
fun TemaDto.aEntidad(): RecomendacionEntity? {
    val idTema = id?.trim().orEmpty()
    val tituloTema = title?.trim().orEmpty()
    if (idTema.isEmpty() || tituloTema.isEmpty()) return null
    return RecomendacionEntity(id = idTema, titulo = tituloTema)
}

/** Convierte una fila de `recomendaciones_cache` en una [Recomendacion]. */
fun RecomendacionEntity.aModelo(): Recomendacion = Recomendacion(id = id, titulo = titulo)

/**
 * Convierte el tema que trae `topicsearch.json` en un [DetalleRecomendacion] con texto simple.
 * Las secciones sin texto se descartan. Devuelve null si al tema le falta el título.
 *
 * @param idPedido id con el que se pidió (por si la API no lo repite).
 */
fun RecursoDto.aDetalle(idPedido: String): DetalleRecomendacion? {
    val tituloTema = title?.trim().orEmpty()
    if (tituloTema.isEmpty()) return null
    val secciones = sections?.section.orEmpty().mapNotNull { seccion ->
        val texto = quitarEtiquetasHtml(seccion.content.orEmpty())
        if (texto.isEmpty()) null
        else SeccionRecomendacion(titulo = seccion.title?.trim().orEmpty(), texto = texto)
    }
    return DetalleRecomendacion(id = id?.trim() ?: idPedido, titulo = tituloTema, secciones = secciones)
}

/** Reconstruye la [Programacion] a partir de las columnas de texto de la fila. */
private fun HabitoEntity.aProgramacion(): Programacion = Programacion(
    frecuencia = Frecuencia.valueOf(frecuencia),
    horas = horas.split(",").filter { it.isNotBlank() }.map { LocalTime.parse(it) },
    diasSemana = diasSemana.split(",").filter { it.isNotBlank() }.map { DayOfWeek.valueOf(it) }.toSet(),
    cadaNDias = cadaNDias
)

// ---------- Nube (Área 2) ----------

/** Convierte un [HabitoEntity] en el cuerpo para crear/actualizar en la nube. */
fun HabitoEntity.aCuerpoNube(pasos: List<PasoRutinaEntity>): HabitoNubeCuerpo = HabitoNubeCuerpo(
    id = id,
    planId = planId,
    tipo = tipo,
    titulo = titulo,
    descripcion = descripcion,
    fechaInicio = fechaInicio,
    fechaFin = fechaFin,
    activo = activo,
    frecuencia = frecuencia,
    horas = horas,
    diasSemana = diasSemana,
    cadaNDias = cadaNDias,
    categoria = categoria,
    tipoMedicion = tipoMedicion,
    unidad = unidad,
    minimoValido = minimoValido,
    maximoValido = maximoValido,
    pregunta = pregunta,
    formato = formato,
    escalaMin = escalaMin,
    escalaMax = escalaMax,
    pasos = pasos.map { PasoNubeCuerpo(orden = it.orden, instruccion = it.instruccion) }
)

/** Convierte un [HabitoNubeDto] recibido de la nube en un [HabitoEntity] para Room. */
fun HabitoNubeDto.aEntidad(): HabitoEntity = HabitoEntity(
    id = id,
    planId = planId,
    tipo = tipo,
    titulo = titulo,
    descripcion = descripcion.orEmpty(),
    fechaInicio = fechaInicio,
    fechaFin = fechaFin,
    activo = activo == 1,
    frecuencia = frecuencia,
    horas = horas.orEmpty(),
    diasSemana = diasSemana.orEmpty(),
    cadaNDias = cadaNDias,
    categoria = categoria,
    tipoMedicion = tipoMedicion,
    unidad = unidad,
    minimoValido = minimoValido,
    maximoValido = maximoValido,
    pregunta = pregunta,
    formato = formato,
    escalaMin = escalaMin,
    escalaMax = escalaMax
)
