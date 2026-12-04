# Base compartida · Retrofit, Room y utilidades

Esta base la usan las 4 áreas. Aquí se explica qué trae y **cómo agrega cada quien lo suyo** sin romper el trabajo de los demás.

## Qué trae

| Pieza | Archivo | Para qué sirve |
|---|---|---|
| Dependencias | `gradle/libs.versions.toml`, `app/build.gradle.kts` | Retrofit 2.11.0 + Gson, OkHttp logging 4.12.0, corrutinas 1.10.2, `lifecycle-viewmodel-compose`, Room 2.8.5 (con KSP 2.3.5), DataStore Preferences 1.3.0 |
| Permiso | `AndroidManifest.xml` | `INTERNET`, para llamar a las APIs |
| Reglas de release | `app/src/main/keepRules/rules.keep` | Evita que R8 rompa los DTO que lee Gson |
| Resultado | `util/Resultado.kt` | `Exito(datos)` o `Error(mensaje)` |
| llamarApi | `util/LlamarApi.kt` | Envuelve una llamada y convierte los errores de red, HTTP y JSON en `Resultado.Error` |
| Retrofit | `data/remote/RetrofitClient.kt` | Un cliente OkHttp compartido (log BODY, 15 s) y un servicio `by lazy` por API |
| Room | `data/local/AppDatabase.kt` | Base `cuidados.db`, singleton |

> El proyecto usa el **Kotlin integrado de AGP 9**: no agreguen el plugin `org.jetbrains.kotlin.android`.

## Cómo agregar tu API (Retrofit)

1. Crea tus DTO en `data/remote/dto/`, copiando el JSON **real** (`@SerializedName` si el nombre cambia).
2. Crea tu interfaz `XApiService` en `data/remote/` con funciones `suspend`.
3. En `RetrofitClient` agrega tu URL base y tu servicio:
   ```kotlin
   const val URL_X = "https://api.ejemplo.com/v1/"

   val xApi: XApiService by lazy {
       crearRetrofit(URL_X).create(XApiService::class.java)
   }
   ```
4. En tu repositorio llama con `llamarApi { RetrofitClient.xApi.obtenerAlgo() }` y devuelve un `Resultado`.

## Cómo agregar tu tabla (Room)

1. Crea tu `@Entity` en `data/local/entity/` y tu `@Dao` en `data/local/dao/`.
   - Las lecturas devuelven `Flow<…>` (sin `suspend`); las escrituras son `suspend`.
   - Fechas y horas como `String` ISO (`"2026-12-03"`, `"09:00"`): así no hacen falta TypeConverters.
2. En `AppDatabase`:
   - agrega tu clase al arreglo `entities = [ … ]`, bajo un comentario con el nombre de tu área;
   - agrega `abstract fun xDao(): XDao`.
3. **Sube `version` en 1 y escribe tu `MIGRACION_X_Y`** (avisa al equipo en el grupo antes de subirlo, para que dos personas no usen el mismo número).

### Migraciones: quien agrega una tabla, sube la versión y escribe su migración

| Versión | Qué agregó | Migración |
|---|---|---|
| 1 | `planes_cuidado`, `habitos`, `pasos_rutina` (área 2) | — |
| 2 | `recomendaciones_cache` (área 2) | `MIGRACION_1_2` |
| 3 | `personas`, `contactos_emergencia` (área 1) | `MIGRACION_2_3` |
| 4 | `medicamentos_cache` (área 3) | `MIGRACION_3_4` |

La versión actual es la **4**. Ejemplo: si tu tabla es la próxima (versión 5), en el `companion object` de `AppDatabase`:

```kotlin
/** De la versión 4 a la 5: agrega la tabla `x` (área N). */
private val MIGRACION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `x` (" +
                "`id` INTEGER NOT NULL, " +
                "`nombre` TEXT NOT NULL, " +
                "`nota` TEXT, " +
                "PRIMARY KEY(`id`))"
        )
    }
}
```

subir `version = 5` en `@Database` y, en el builder: `.addMigrations(MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5)`.

El SQL debe tener **exactamente** las columnas, tipos y `NOT NULL` que genera Room para tu entidad; si no coinciden, la app se cierra al abrir la base. Equivalencias:
- `String` → `TEXT NOT NULL`; `String?` → `TEXT`
- `Int`, `Long`, `Boolean` → `INTEGER NOT NULL` (con `?` → `INTEGER`)
- `Double` → `REAL NOT NULL` (con `?` → `REAL`)
- Si tu entidad tiene claves foráneas o índices, también van en el SQL (`FOREIGN KEY(...)`, `CREATE INDEX IF NOT EXISTS ...`).

### Red de seguridad

`AppDatabase` también tiene `.fallbackToDestructiveMigration(dropAllTables = true)`, pero **solo como red de seguridad**: si alguien sube la versión y olvida su migración, Room borra y recrea la base en vez de cerrar la app. Se pierden los datos locales (los de ejemplo se vuelven a sembrar). Lo dejamos porque somos 4 personas agregando tablas en desarrollo; en producción no se dependería de esto.

Si tu emulador se queja de que el esquema cambió sin subir la versión, desinstala la app y vuelve a correrla.

## Cómo crear tu ViewModel con repositorios

El ViewModel recibe **interfaces** de repositorio por constructor y se crea con una fábrica:

```kotlin
companion object {
    val Factory = viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
            val db = AppDatabase.obtener(app)
            XViewModel(XRepositoryImpl(RetrofitClient.xApi, db.xDao()))
        }
    }
}
```

En la pantalla: `viewModel: XViewModel = viewModel(factory = XViewModel.Factory)`.
