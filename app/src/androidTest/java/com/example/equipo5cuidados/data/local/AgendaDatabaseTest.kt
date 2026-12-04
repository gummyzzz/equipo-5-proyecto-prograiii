package com.example.equipo5cuidados.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.equipo5cuidados.data.AgendaRepositoryImpl
import com.example.equipo5cuidados.model.OrigenRegistro
import com.example.equipo5cuidados.model.RegistroActividad
import com.example.equipo5cuidados.model.RegistroAgenda
import com.example.equipo5cuidados.model.ResultadoRegistro
import com.example.equipo5cuidados.model.ValorRegistrado
import com.example.equipo5cuidados.data.DatosAgenda
import com.example.equipo5cuidados.data.HabitosRepositoryImpl
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.Programacion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AgendaDatabaseTest {

    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun hoyRecibeHabitoCreadoEnPlanSinReiniciarLaObservacion() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        try {
            val planes = HabitosRepositoryImpl(db.planDao(), db.habitoDao())
            val persona = 42L
            val habito = 731L
            val plan = planes.obtenerOCrearPlan(persona, "Persona de prueba")
            val hoy = LocalDate.now()
            val primeraEmision = CompletableDeferred<Unit>()
            val recibido = CompletableDeferred<String>()
            val observador = launch(start = CoroutineStart.UNDISPATCHED) {
                planes.observarPlanes().map { DatosAgenda.generarHoy(it, hoy) }.first { eventos ->
                    val nuevo = eventos.singleOrNull { it.personaId == persona && it.habito.id == habito }
                    if (nuevo == null) {
                        primeraEmision.complete(Unit)
                        false
                    } else {
                        recibido.complete(nuevo.habito.titulo)
                        true
                    }
                }
            }
            withTimeout(10_000) {
                primeraEmision.await()
                planes.agregarHabito(
                    plan,
                    HabitoRutina(
                        id = habito,
                        titulo = "Rutina nueva",
                        descripcion = "",
                        fechaInicio = hoy,
                        programacion = Programacion(horas = listOf(LocalTime.of(9, 0))),
                        categoria = "Rutinas"
                    )
                )
                assertEquals("Rutina nueva", recibido.await())
                observador.join()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun conservaMedicionesAlReabrirYFiltraPorPersonaYFecha() = runBlocking {
        val nombre = "agenda-test-${UUID.randomUUID()}.db"
        val fecha = LocalDate.of(2026, 12, 3)
        val primera = medicion(7, fecha)
        val otraPersona = medicion(8, fecha)
        val otroDia = medicion(7, fecha.plusDays(1))

        try {
            conAgenda(nombre) { repositorio ->
                assertTrue(repositorio.guardarRegistro(primera))
                assertTrue(repositorio.guardarRegistro(otraPersona))
                assertTrue(repositorio.guardarRegistro(otroDia))
                val duplicado = primera.copy(
                    registro = primera.registro.copy(valor = ValorRegistrado(numero = 90.0))
                )
                assertFalse(repositorio.guardarRegistro(duplicado))
            }

            conAgenda(nombre) { repositorio ->
                val guardada = repositorio.observarRegistros(fecha, primera.personaId).first().single()
                assertTrue(guardada.registro.id > 0)
                assertEquals(
                    primera.copy(registro = primera.registro.copy(id = guardada.registro.id)),
                    guardada
                )
                assertEquals(
                    setOf(primera.personaId, otraPersona.personaId),
                    repositorio.observarRegistros(fecha).first().map { it.personaId }.toSet()
                )
                assertEquals(
                    otroDia.clave,
                    repositorio.observarRegistros(fecha.plusDays(1)).first().single().clave
                )
                assertTrue(repositorio.observarRegistros(fecha.minusDays(1)).first().isEmpty())
            }
        } finally {
            contexto.deleteDatabase(nombre)
        }
    }

    @Test
    fun migracionPropuestaConservaCacheYAgregaLosIndices() {
        val nombre = "cuidados-migracion-test-${UUID.randomUUID()}.db"
        val versionCuatro = Room.databaseBuilder(contexto, AppDatabase::class.java, nombre).build()
        try {
            val sqlite = versionCuatro.openHelper.writableDatabase
            assertEquals(4, sqlite.version)
            sqlite.execSQL(
                """
                INSERT INTO medicamentos_cache (nregistro, nombre, laboratorio, requiereReceta)
                VALUES ('TEST', 'Medicamento de prueba', NULL, 0)
                """.trimIndent()
            )
            sqlite.beginTransaction()
            try {
                AppDatabase.MIGRACION_4_5.migrate(sqlite)
                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }

            sqlite.query("SELECT nombre FROM medicamentos_cache WHERE nregistro = 'TEST'").use {
                assertTrue(it.moveToFirst())
                assertEquals("Medicamento de prueba", it.getString(0))
            }
            sqlite.query("SELECT COUNT(*) FROM registros_actividad").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }
            sqlite.query("PRAGMA index_list(registros_actividad)").use { fila ->
                val indices = buildMap {
                    while (fila.moveToNext()) put(fila.getString(1), fila.getInt(2) == 1)
                }
                assertEquals(
                    mapOf(
                        "index_registros_actividad_clave" to true,
                        "index_registros_actividad_fechaHoraPrevista" to false
                    ),
                    indices
                )
            }
        } finally {
            versionCuatro.close()
            contexto.deleteDatabase(nombre)
        }
    }

    @Test
    fun importarEsRepetibleYConservaAmbosOrigenes() = runBlocking {
        val temporal = Room.inMemoryDatabaseBuilder(contexto, AgendaDatabase::class.java).build()
        val compartida = Room.inMemoryDatabaseBuilder(contexto, AgendaDatabase::class.java).build()
        try {
            val daoOrigen = temporal.registroActividadDao()
            val daoDestino = compartida.registroActividadDao()
            val origen = AgendaRepositoryImpl(daoOrigen)
            val destino = AgendaRepositoryImpl(daoDestino)
            val fecha = LocalDate.of(2026, 12, 3)
            val ejemplo = medicion(7, fecha)
            val propia = ejemplo.copy(
                nombreCuidador = null,
                registro = ejemplo.registro.copy(origen = OrigenRegistro.PERSONA_CUIDADA, cuidadorId = null)
            )
            val otro = medicion(8, fecha)
            val porCuidador = otro.copy(
                nombreCuidador = "Cuidador de prueba",
                registro = otro.registro.copy(cuidadorId = 14)
            )
            assertTrue(origen.guardarRegistro(ejemplo))
            assertTrue(origen.guardarRegistro(porCuidador))
            assertTrue(destino.guardarRegistro(propia))

            assertEquals(1, importarRegistrosAgenda(daoOrigen, daoDestino))
            assertEquals(0, importarRegistrosAgenda(daoOrigen, daoDestino))
            val importados = destino.observarRegistros(fecha).first().associateBy { it.personaId }
            for (esperado in listOf(propia, porCuidador)) {
                val real = checkNotNull(importados[esperado.personaId])
                assertEquals(esperado, real.copy(registro = real.registro.copy(id = 0)))
            }
            assertEquals(2, origen.observarRegistros(fecha).first().size)
        } finally {
            compartida.close()
            temporal.close()
        }
    }

    private suspend fun conAgenda(
        nombre: String,
        ejecutar: suspend (AgendaRepositoryImpl) -> Unit
    ) {
        val db = Room.databaseBuilder(contexto, AgendaDatabase::class.java, nombre).build()
        try {
            ejecutar(AgendaRepositoryImpl(db.registroActividadDao()))
        } finally {
            db.close()
        }
    }

    private fun medicion(personaId: Long, fecha: LocalDate): RegistroAgenda {
        val prevista = fecha.atTime(9, 0)
        return RegistroAgenda(
            clave = "$personaId:MEDICION:12:$prevista",
            habitoId = 12,
            personaId = personaId,
            fechaHoraPrevista = prevista,
            titulo = "Presión arterial",
            unidad = "mmHg",
            nombrePersona = "Persona $personaId",
            nombreCuidador = "Lucía",
            registro = RegistroActividad(
                id = 0,
                fechaHoraReal = prevista.plusMinutes(5),
                resultado = ResultadoRegistro.REALIZADO,
                origen = OrigenRegistro.CUIDADOR,
                cuidadorId = 3,
                observacion = "Medición de prueba",
                avisoPrevioConfirmado = true,
                valor = ValorRegistrado(numero = 120.0)
            )
        )
    }
}
