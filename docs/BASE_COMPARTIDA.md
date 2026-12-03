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
3. **No cambies `version` sin avisar al equipo.**

### Sobre las migraciones

`AppDatabase` usa `.fallbackToDestructiveMigration(dropAllTables = true)`. Si la versión cambia, Room **borra la base y la vuelve a crear** en lugar de cerrar la app con un error. Se pierden los datos locales del teléfono, pero los datos de ejemplo se vuelven a sembrar.

Lo usamos **solo en esta etapa de desarrollo**, porque somos 4 personas agregando tablas al mismo tiempo. En una app en producción esto no se hace: se escriben migraciones (`Migration(1, 2) { … }`) para no borrar los datos del usuario.

Si tu emulador o teléfono se queja de que el esquema cambió sin subir la versión, desinstala la app y vuelve a correrla.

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
