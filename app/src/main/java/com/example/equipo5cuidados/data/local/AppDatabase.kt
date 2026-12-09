package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.MedicamentoCacheDao
import com.example.equipo5cuidados.data.local.dao.MedicamentoGuardadoDao
import com.example.equipo5cuidados.data.local.dao.PersonaDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.local.entity.MedicamentoGuardadoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity

@Database(
    entities = [
        PlanCuidadoEntity::class,
        HabitoEntity::class,
        PasoRutinaEntity::class,
        RecomendacionEntity::class,
        PersonaEntity::class,
        ContactoEmergenciaEntity::class,
        MedicamentoCacheEntity::class,
        MedicamentoGuardadoEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun personaDao(): PersonaDao

    abstract fun planDao(): PlanDao

    abstract fun habitoDao(): HabitoDao

    abstract fun recomendacionDao(): RecomendacionDao

    abstract fun medicamentoCacheDao(): MedicamentoCacheDao

    abstract fun medicamentoGuardadoDao(): MedicamentoGuardadoDao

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

        private val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medicamentos_guardados` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`titulo` TEXT NOT NULL, " +
                        "`descripcion` TEXT NOT NULL, " +
                        "`nombre` TEXT NOT NULL, " +
                        "`dosisIndicada` TEXT NOT NULL, " +
                        "`cantidadPorToma` REAL NOT NULL, " +
                        "`unidad` TEXT NOT NULL, " +
                        "`colorIdentificacion` TEXT NOT NULL, " +
                        "`cantidadDisponible` REAL, " +
                        "`umbralDosis` INTEGER, " +
                        "`horaMinutos` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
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
                    .addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
