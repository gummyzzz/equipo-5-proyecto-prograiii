package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.MedicamentoCacheDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity

@Database(
    entities = [
        // Área 2 · Plan de hábitos
        PlanCuidadoEntity::class,
        HabitoEntity::class,
        PasoRutinaEntity::class,
        RecomendacionEntity::class,
        // Área · Medicamentos (caché CIMA)
        MedicamentoCacheEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Planes de cuidado (área 2). */
    abstract fun planDao(): PlanDao

    /** Hábitos y pasos de rutina (área 2). */
    abstract fun habitoDao(): HabitoDao

    /** Caché de recomendaciones de MyHealthfinder (área 2). */
    abstract fun recomendacionDao(): RecomendacionDao

    /** Caché de medicamentos desde CIMA. */
    abstract fun medicamentoCacheDao(): MedicamentoCacheDao

    companion object {
        private const val NOMBRE = "cuidados.db"

        @Volatile
        private var instancia: AppDatabase? = null

        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recomendaciones_cache` (" +
                        "`id` TEXT NOT NULL, " +
                        "`titulo` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medicamentos_cache` (" +
                        "`nregistro` TEXT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, " +
                        "`laboratorio` TEXT, " +
                        "`requiereReceta` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`nregistro`))"
                )
            }
        }

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOMBRE
                )
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
