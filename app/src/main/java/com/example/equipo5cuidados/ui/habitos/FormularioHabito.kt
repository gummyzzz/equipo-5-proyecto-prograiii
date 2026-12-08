package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.PasoRutina
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.model.ValorRegistrado
import java.io.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Lo que el cuidador escribió en el formulario "Nuevo hábito" (área 2), todo como texto.
 *
 * Es [Serializable] para que `rememberSaveable` lo conserve si se gira el teléfono.
 * Solo se usan los campos del [tipo] elegido; los demás se ignoran.
 */
data class FormularioHabitoDatos(
    val tipo: TipoHabito = TipoHabito.RUTINA,
    val titulo: String = "",
    val descripcion: String = "",
    val frecuencia: Frecuencia = Frecuencia.DIARIA,
    val horas: String = "09:00",
    val diasSemana: Set<DayOfWeek> = emptySet(),
    val cadaNDias: String = "2",
    // Rutina
    val categoria: String = "",
    val pasos: List<String> = listOf(""),
    // Medición
    val tipoMedicion: String = "",
    val unidad: String = "",
    val minimoValido: String = "",
    val maximoValido: String = "",
    // Seguimiento
    val pregunta: String = "",
    val formato: FormatoEntrada = FormatoEntrada.ESCALA,
    val escalaMin: String = "0",
    val escalaMax: String = "10"
) : Serializable

/**
 * Plantilla rápida para rellenar el formulario en un toque y evitar escribir todo desde cero.
 */
data class PlantillaHabito(
    val nombre: String,
    val datos: FormularioHabitoDatos
)

/** Plantillas más comunes del cuidado diario, listas para editar o guardar de inmediato. */
val PLANTILLAS_HABITO: List<PlantillaHabito> = listOf(
    PlantillaHabito(
        nombre = "Tomar agua",
        datos = FormularioHabitoDatos(
            tipo = TipoHabito.RUTINA,
            titulo = "Tomar agua",
            descripcion = "Ofrecer un vaso de agua fresca.",
            frecuencia = Frecuencia.DIARIA,
            horas = "09:00, 12:00, 16:00, 19:00",
            categoria = "Hidratación",
            pasos = listOf("Preparar un vaso con agua", "Acompañar mientras toma despacio")
        )
    ),
    PlantillaHabito(
        nombre = "Caminata 10 min",
        datos = FormularioHabitoDatos(
            tipo = TipoHabito.RUTINA,
            titulo = "Caminata 10 min",
            descripcion = "Caminata tranquila en un lugar seguro.",
            frecuencia = Frecuencia.DIARIA,
            horas = "10:00",
            categoria = "Movilidad",
            pasos = listOf("Usar calzado cómodo", "Caminar 10 minutos sin apuro", "Descansar al terminar")
        )
    ),
    PlantillaHabito(
        nombre = "Medir presión",
        datos = FormularioHabitoDatos(
            tipo = TipoHabito.MEDICION,
            titulo = "Medir presión",
            descripcion = "Medir sentado y después de 5 minutos de reposo.",
            frecuencia = Frecuencia.DIARIA,
            horas = "08:00, 20:00",
            tipoMedicion = "Presión sistólica",
            unidad = "mmHg",
            minimoValido = "60",
            maximoValido = "250"
        )
    ),
    PlantillaHabito(
        nombre = "Control de dolor",
        datos = FormularioHabitoDatos(
            tipo = TipoHabito.SEGUIMIENTO,
            titulo = "Control de dolor",
            descripcion = "",
            frecuencia = Frecuencia.DIARIA,
            horas = "20:00",
            pregunta = "¿Cuánto dolor siente hoy? (0 a 10)",
            formato = FormatoEntrada.ESCALA,
            escalaMin = "0",
            escalaMax = "10"
        )
    )
)

/**
 * Datos con los que se abre el formulario al tocar "Agregar a mi plan" en una [recomendacion].
 *
 * Antes la recomendación se guardaba directo como rutina diaria a las 09:00; ahora el formulario
 * se abre ya lleno para que el cuidador revise y cambie lo que quiera (hora, pasos, e incluso el
 * tipo) antes de guardar. Así la recomendación se adapta a la persona y no queda un hábito genérico.
 *
 * Es una función pura (sin Android) para poder probarla con JUnit.
 */
fun datosDesdeRecomendacion(recomendacion: Recomendacion): FormularioHabitoDatos =
    FormularioHabitoDatos(
        tipo = TipoHabito.RUTINA,
        titulo = recomendacion.titulo,
        descripcion = "Recomendación de salud (MyHealthfinder)",
        frecuencia = Frecuencia.DIARIA,
        horas = "09:00",
        categoria = "Recomendación"
    )

/**
 * Resultado de revisar el formulario.
 * @property habito el hábito listo para guardar, o null si hay [errores].
 * @property errores mensajes en español para mostrar; vacío si todo está bien.
 */
data class ValidacionFormulario(
    val habito: Habito?,
    val errores: List<String>
)

/** Acepta "8:00" y "08:00". */
private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")

/**
 * Convierte los [datos] del formulario en un [Habito] y junta TODOS los errores.
 *
 * Revisa en tres pasos:
 * 1. Que los textos se puedan convertir (horas, números).
 * 2. Las reglas del modelo con `Habito.validar()` (título vacío, sin horas…).
 * 3. El rango con `aceptaValor()`: un rango de medición o de escala debe aceptar
 *    sus propios límites; si el mínimo es mayor que el máximo, no acepta ninguno.
 *
 * @param id id del hábito nuevo.
 * @param hoy fecha de inicio del hábito.
 */
fun construirHabito(datos: FormularioHabitoDatos, id: Long, hoy: LocalDate): ValidacionFormulario {
    val errores = mutableListOf<String>()

    // --- 1. Programación ---
    val horas = leerHoras(datos.horas, errores)
    var cadaN: Int? = null
    if (datos.frecuencia == Frecuencia.CADA_N_DIAS) {
        cadaN = datos.cadaNDias.trim().toIntOrNull()
        if (cadaN == null || cadaN < 1) {
            errores.add("\"Cada cuántos días\" debe ser un número entero mayor que 0")
            cadaN = null
        }
    }
    if (datos.frecuencia == Frecuencia.DIAS_SEMANA && datos.diasSemana.isEmpty()) {
        errores.add("Elige al menos un día de la semana")
    }
    val programacion = Programacion(
        frecuencia = datos.frecuencia,
        horas = horas,
        diasSemana = if (datos.frecuencia == Frecuencia.DIAS_SEMANA) datos.diasSemana else emptySet(),
        cadaNDias = cadaN
    )

    // --- 1. Números propios de cada tipo (null si no se pudieron leer) ---
    val minimo = if (datos.tipo == TipoHabito.MEDICION) leerDecimal(datos.minimoValido, "El valor mínimo", errores) else null
    val maximo = if (datos.tipo == TipoHabito.MEDICION) leerDecimal(datos.maximoValido, "El valor máximo", errores) else null
    val esEscala = datos.tipo == TipoHabito.SEGUIMIENTO && datos.formato == FormatoEntrada.ESCALA
    val escalaMin = if (esEscala) leerEntero(datos.escalaMin, "El inicio de la escala", errores) else null
    val escalaMax = if (esEscala) leerEntero(datos.escalaMax, "El final de la escala", errores) else null

    // --- 1. Se arma el hábito del tipo elegido ---
    val habito: Habito = when (datos.tipo) {
        TipoHabito.RUTINA -> HabitoRutina(
            id = id,
            titulo = datos.titulo.trim(),
            descripcion = datos.descripcion.trim(),
            fechaInicio = hoy,
            programacion = programacion,
            categoria = datos.categoria.trim(),
            // Los pasos vacíos se descartan y se numeran en el orden en que se escribieron.
            pasos = datos.pasos.map { it.trim() }.filter { it.isNotEmpty() }
                .mapIndexed { indice, texto -> PasoRutina(indice + 1, texto) }
        )
        TipoHabito.MEDICION -> HabitoMedicion(
            id = id,
            titulo = datos.titulo.trim(),
            descripcion = datos.descripcion.trim(),
            fechaInicio = hoy,
            programacion = programacion,
            tipoMedicion = datos.tipoMedicion.trim(),
            unidad = datos.unidad.trim(),
            // Si no se pudo leer, se usa 0.0 de relleno: igual hay un error y no se guarda.
            minimoValido = minimo ?: 0.0,
            maximoValido = maximo ?: 0.0
        )
        TipoHabito.SEGUIMIENTO -> HabitoSeguimiento(
            id = id,
            titulo = datos.titulo.trim(),
            descripcion = datos.descripcion.trim(),
            fechaInicio = hoy,
            programacion = programacion,
            pregunta = datos.pregunta.trim(),
            formato = datos.formato,
            // escalaMin y escalaMax solo aplican si el formato es ESCALA (si no, quedan en null).
            escalaMin = escalaMin,
            escalaMax = escalaMax
        )
        TipoHabito.MEDICAMENTO -> {
            // Los medicamentos se crean en su propia pestaña (área 3).
            errores.add("Los medicamentos se agregan en la pestaña Medicamentos")
            return ValidacionFormulario(null, errores)
        }
    }

    // --- 2. Reglas del modelo ---
    errores += habito.validar()

    // --- 3. Reglas propias de cada tipo, usando aceptaValor() ---
    when (habito) {
        is HabitoMedicion -> {
            if (habito.tipoMedicion.isEmpty()) errores.add("Escribe qué se mide (por ejemplo, \"Presión sistólica\")")
            if (habito.unidad.isEmpty()) errores.add("Escribe la unidad (por ejemplo, \"mmHg\")")
            // Solo si los dos números se pudieron leer.
            if (minimo != null && maximo != null && !aceptaSusLimites(habito, minimo, maximo)) {
                errores.add("El valor mínimo no puede ser mayor que el máximo")
            }
        }
        is HabitoSeguimiento -> {
            if (habito.pregunta.isEmpty()) errores.add("Escribe la pregunta del seguimiento")
            if (escalaMin != null && escalaMax != null &&
                !aceptaSusLimites(habito, escalaMin.toDouble(), escalaMax.toDouble())
            ) {
                errores.add("El inicio de la escala no puede ser mayor que el final")
            }
        }
        else -> {}
    }

    // Si hubo errores de lectura, el hábito tiene valores de relleno: no se devuelve.
    val sinRepetidos = errores.distinct()
    return ValidacionFormulario(habito = habito.takeIf { sinRepetidos.isEmpty() }, errores = sinRepetidos)
}

/** true si el [habito] acepta su propio [minimo] y su propio [maximo] como valores registrados. */
private fun aceptaSusLimites(habito: Habito, minimo: Double, maximo: Double): Boolean =
    habito.aceptaValor(ValorRegistrado(numero = minimo)) &&
        habito.aceptaValor(ValorRegistrado(numero = maximo))

/** Lee horas separadas por comas ("08:00, 20:00"). Las inválidas se anotan en [errores]. */
private fun leerHoras(texto: String, errores: MutableList<String>): List<LocalTime> =
    texto.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { hora ->
            try {
                LocalTime.parse(hora, FORMATO_HORA)
            } catch (e: DateTimeParseException) {
                errores.add("La hora \"$hora\" no es válida. Usa el formato 08:00")
                null
            }
        }
        .distinct()
        .sorted()

/** Lee un número decimal; acepta coma o punto ("37,5" o "37.5"). */
private fun leerDecimal(texto: String, nombre: String, errores: MutableList<String>): Double? {
    val numero = texto.trim().replace(',', '.').toDoubleOrNull()
    if (numero == null) errores.add("$nombre debe ser un número")
    return numero
}

/** Lee un número entero. */
private fun leerEntero(texto: String, nombre: String, errores: MutableList<String>): Int? {
    val numero = texto.trim().toIntOrNull()
    if (numero == null) errores.add("$nombre debe ser un número entero")
    return numero
}
