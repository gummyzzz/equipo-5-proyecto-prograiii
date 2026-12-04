package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.equipo5cuidados.data.local.dao.RegistroActividadDao
import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity

/**
 * Base Room de Hoy. El archivo `agenda.db` conserva sus registros de forma independiente.
 */
@Database(entities = [RegistroActividadEntity::class], version = 1, exportSchema = false)
abstract class AgendaDatabase : RoomDatabase() {

    abstract fun registroActividadDao(): RegistroActividadDao

    companion object {
        private const val NOMBRE = "agenda.db"

        @Volatile
        private var instancia: AgendaDatabase? = null

        fun obtener(context: Context): AgendaDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgendaDatabase::class.java,
                    NOMBRE
                ).build().also { instancia = it }
            }
    }
}
