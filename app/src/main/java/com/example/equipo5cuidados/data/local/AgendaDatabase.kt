package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.equipo5cuidados.data.local.dao.RegistroActividadDao
import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity

/**
 * Base de Hoy en `agenda.db` mientras el equipo revisa el cambio de esquema compartido.
 * Al integrar la tabla en [AppDatabase], se deben importar los registros de este archivo.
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
