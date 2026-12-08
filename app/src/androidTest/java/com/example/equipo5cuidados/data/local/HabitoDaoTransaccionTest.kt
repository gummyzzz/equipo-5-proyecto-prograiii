package com.example.equipo5cuidados.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas instrumentadas de la transacción [com.example.equipo5cuidados.data.local.dao.HabitoDao.insertarHabitoConPasos]
 * usando una base Room en memoria (área 2).
 */
@RunWith(AndroidJUnit4::class)
class HabitoDaoTransaccionTest {

    private lateinit var db: AppDatabase

    @Before
    fun abrirBase() = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        db.planDao().insertarPlanes(
            listOf(
                PlanCuidadoEntity(
                    id = 1L,
                    personaId = 1L,
                    nombre = "Plan de prueba",
                    fechaInicio = "2026-12-07"
                )
            )
        )
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    @Test
    fun insertarHabitoConPasos_siFallaUnPaso_revierteTambienElHabito() = runBlocking {
        val dao = db.habitoDao()
        val habito = habitoDePrueba(id = 100L)
        // Se pasa un paso con habitoId inexistente (999L) para violar la clave foránea de pasos_rutina.
        val pasosInvalidos = listOf(
            PasoRutinaEntity(habitoId = 100L, orden = 1, instruccion = "Paso válido"),
            PasoRutinaEntity(habitoId = 999L, orden = 2, instruccion = "Paso con FK inválida")
        )

        try {
            dao.insertarHabitoConPasos(habito, pasosInvalidos)
            fail("Se esperaba SQLiteConstraintException al insertar un paso con habitoId inexistente")
        } catch (_: SQLiteConstraintException) {
            // Fallo esperado al insertar los pasos.
        }

        assertTrue(
            "La transacción debe revertir el hábito si fallan los pasos",
            dao.observarHabitos().first().isEmpty()
        )
        assertTrue(
            "No debe quedar ningún paso guardado tras revertir la transacción",
            dao.observarPasos().first().isEmpty()
        )
    }

    @Test
    fun insertarHabitoConPasos_pasosValidos_guardaHabitoYPasosJuntos() = runBlocking {
        val dao = db.habitoDao()
        val habito = habitoDePrueba(id = 200L)
        val pasos = listOf(
            PasoRutinaEntity(habitoId = 200L, orden = 1, instruccion = "Lavar manos"),
            PasoRutinaEntity(habitoId = 200L, orden = 2, instruccion = "Tomar agua")
        )

        dao.insertarHabitoConPasos(habito, pasos)

        assertEquals(listOf(habito), dao.observarHabitos().first())
        assertEquals(pasos, dao.observarPasos().first())
    }

    private fun habitoDePrueba(id: Long) = HabitoEntity(
        id = id,
        planId = 1L,
        tipo = "RUTINA",
        titulo = "Rutina de prueba",
        descripcion = "Descripción",
        fechaInicio = "2026-12-07",
        fechaFin = null,
        activo = true,
        frecuencia = "DIARIA",
        horas = "09:00",
        diasSemana = "",
        cadaNDias = null,
        categoria = "Hidratación"
    )
}
