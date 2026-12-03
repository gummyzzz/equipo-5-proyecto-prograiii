package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity

/**
 * Base de datos local de toda la app: archivo `cuidados.db`.
 *
 * Es compartida: cada área agrega aquí sus entidades (en `entities`) y un
 * `abstract fun xDao()` por cada DAO. Ver `docs/BASE_COMPARTIDA.md`.
 *
 * Singleton: [obtener] crea la base una sola vez. `@Volatile` y `synchronized` evitan
 * que dos hilos la creen al mismo tiempo.
 *
 * **Versiones y migraciones**
 * - Versión 1: `planes_cuidado`, `habitos`, `pasos_rutina` (área 2).
 * - Versión 2: + `recomendaciones_cache` (área 2), con [MIGRACION_1_2].
 *
 * Quien agrega una tabla sube `version` y escribe su `MIGRACION_X_Y`, que crea la tabla nueva
 * sin borrar las demás. Así el usuario conserva sus datos al actualizar la app.
 *
 * `fallbackToDestructiveMigration(dropAllTables = true)` queda **solo como red de seguridad**:
 * si alguna vez falta una migración (por ejemplo, alguien del equipo sube la versión y
 * olvida escribirla), Room borra y recrea la base en vez de cerrar la app con un error.
 * No reemplaza a las migraciones: en producción se borrarían los datos del usuario.
 */
@Database(
    entities = [
        // Área 2 · Plan de hábitos
        PlanCuidadoEntity::class,
        HabitoEntity::class,
        PasoRutinaEntity::class,
        RecomendacionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Planes de cuidado (área 2). */
    abstract fun planDao(): PlanDao

    /** Hábitos y pasos de rutina (área 2). */
    abstract fun habitoDao(): HabitoDao

    /** Caché de recomendaciones de MyHealthfinder (área 2). */
    abstract fun recomendacionDao(): RecomendacionDao

    companion object {
        private const val NOMBRE = "cuidados.db"

        @Volatile
        private var instancia: AppDatabase? = null

        /**
         * De la versión 1 a la 2: agrega la tabla `recomendaciones_cache` (área 2)
         * sin tocar los planes ni los hábitos guardados.
         * Las columnas, tipos y `NOT NULL` son exactamente los que genera Room
         * para [RecomendacionEntity]: si no coinciden, Room lanza un error al abrir la base.
         */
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

        /** Devuelve la única instancia de la base; la crea la primera vez. */
        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOMBRE
                )
                    .addMigrations(MIGRACION_1_2)
                    // Solo red de seguridad (ver KDoc de la clase).
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
