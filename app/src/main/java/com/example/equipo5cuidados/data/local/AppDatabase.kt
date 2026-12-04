package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.MedicamentoCacheDao
import com.example.equipo5cuidados.data.local.dao.PersonaDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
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
 * - Versión 3: + `personas`, `contactos_emergencia` (área 1), con [MIGRACION_2_3].
 * - Versión 4: + `medicamentos_cache` (área de medicamentos), con [MIGRACION_3_4].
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
        RecomendacionEntity::class,
        // Área 1 · Personas y contactos
        PersonaEntity::class,
        ContactoEmergenciaEntity::class,
        // Área · Medicamentos (caché CIMA)
        MedicamentoCacheEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Personas y contactos de emergencia (área 1). */
    abstract fun personaDao(): PersonaDao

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

        /**
         * De la versión 2 a la 3: agrega las tablas `personas` y `contactos_emergencia` (área 1).
         */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `personas` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`nombre` TEXT NOT NULL, " +
                        "`telefono` TEXT NOT NULL, " +
                        "`fotoUri` TEXT, " +
                        "`esCuidador` INTEGER NOT NULL, " +
                        "`rolCuidador` TEXT, " +
                        "`pinHash` TEXT, " +
                        "`cuidadorActivo` INTEGER NOT NULL, " +
                        "`esPersonaCuidada` INTEGER NOT NULL, " +
                        "`colorPerfil` TEXT, " +
                        "`notas` TEXT, " +
                        "`consentimientoRegistrado` INTEGER NOT NULL, " +
                        "`cuidadoPorIds` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contactos_emergencia` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`personaCuidadaId` INTEGER NOT NULL, " +
                        "`nombre` TEXT NOT NULL, " +
                        "`telefono` TEXT NOT NULL, " +
                        "`parentesco` TEXT NOT NULL, " +
                        "`esPrincipal` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`personaCuidadaId`) REFERENCES `personas`(`id`) ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_contactos_emergencia_personaCuidadaId` ON `contactos_emergencia` (`personaCuidadaId`)"
                )
            }
        }

        /**
         * De la versión 3 a la 4: agrega la tabla `medicamentos_cache` (área de medicamentos)
         * conservando todas las tablas existentes.
         */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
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

        /**
         * Propuesta para la versión 5: agrega `registros_actividad` (área 4)
         * conservando todas las tablas existentes.
         *
         * Se debe activar junto con la entidad y el DAO en el esquema compartido,
         * y coordinar la importación de los registros de [AgendaDatabase].
         */
        internal val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `registros_actividad` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `clave` TEXT NOT NULL,
                        `habitoId` INTEGER NOT NULL,
                        `personaId` INTEGER NOT NULL,
                        `fechaHoraPrevista` TEXT NOT NULL,
                        `fechaHoraReal` TEXT NOT NULL,
                        `resultado` TEXT NOT NULL,
                        `origen` TEXT NOT NULL,
                        `cuidadorId` INTEGER,
                        `observacion` TEXT NOT NULL,
                        `avisoPrevioConfirmado` INTEGER NOT NULL,
                        `valorNumero` REAL,
                        `valorSiNo` INTEGER,
                        `valorTexto` TEXT,
                        `titulo` TEXT NOT NULL,
                        `unidad` TEXT,
                        `nombrePersona` TEXT NOT NULL,
                        `nombreCuidador` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_registros_actividad_clave` " +
                        "ON `registros_actividad` (`clave`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_registros_actividad_fechaHoraPrevista` " +
                        "ON `registros_actividad` (`fechaHoraPrevista`)"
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
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4)
                    // Solo red de seguridad (ver KDoc de la clase).
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
