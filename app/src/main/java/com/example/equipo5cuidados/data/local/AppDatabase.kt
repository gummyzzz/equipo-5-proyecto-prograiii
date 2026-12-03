package com.example.equipo5cuidados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity

/**
 * Base de datos local de toda la app: archivo `cuidados.db`.
 *
 * Es compartida: cada área agrega aquí sus entidades (en `entities`) y un
 * `abstract fun xDao()` por cada DAO. Ver `docs/BASE_COMPARTIDA.md`.
 *
 * Singleton: [obtener] crea la base una sola vez. `@Volatile` y `synchronized` evitan
 * que dos hilos la creen al mismo tiempo.
 *
 * **Migraciones:** se usa `fallbackToDestructiveMigration(dropAllTables = true)`. Esto sirve
 * solo para la etapa de desarrollo: somos 4 personas agregando tablas, y si alguien sube la
 * versión, Room borra la base y la vuelve a crear en vez de cerrar la app con un error.
 * Se pierden los datos locales, pero los datos de ejemplo se vuelven a sembrar.
 * En producción NO se haría así: se escribirían migraciones (`Migration(1, 2)`)
 * para conservar los datos del usuario.
 */
@Database(
    entities = [
        // Área 2 · Plan de hábitos
        PlanCuidadoEntity::class,
        HabitoEntity::class,
        PasoRutinaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Planes de cuidado (área 2). */
    abstract fun planDao(): PlanDao

    /** Hábitos y pasos de rutina (área 2). */
    abstract fun habitoDao(): HabitoDao

    companion object {
        private const val NOMBRE = "cuidados.db"

        @Volatile
        private var instancia: AppDatabase? = null

        /** Devuelve la única instancia de la base; la crea la primera vez. */
        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOMBRE
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instancia = it }
            }
    }
}
