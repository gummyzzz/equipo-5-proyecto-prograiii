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
import kotlinx.coroutines.flow.first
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
