# Registro de prompts · Área 2 (Plan de hábitos)

Registro de los pedidos que hice al asistente de IA (Claude Code en Android Studio) y un resumen de lo que hizo con cada uno.

---

## Prompt 1 · Plan general del proyecto final

> Vas a ayudarme a terminar MI parte del proyecto final de Programación III. […] MI área es la 2, "Plan de hábitos". […] Bloques A (base compartida), B (Room), C (API MyHealthfinder), D (HabitosRepository), E (PlanViewModel + PlanScreen), E2 (DataStore), F (documentación). […] Empieza leyendo mis archivos del área 2 y muéstrame el plan.

(El texto completo del pedido está en el historial de la conversación; aquí va un resumen.)

**Qué hizo el asistente:**
- Leyó `Habito.kt`, `PlanCuidado.kt`, `Programacion.kt`, `DatosHabitos.kt`, `PlanScreen.kt`, `HabitoComponentes.kt`, `HabitoMedicamento.kt` y los archivos de Gradle.
- Concluyó que el modelo **no necesita cambios** (`PlanCuidado` ya tiene `personaId`).
- Detectó que `gh` no está instalado: los Pull Requests se abren desde el enlace de GitHub.
- Buscó la versión estable de DataStore Preferences: **1.3.0**.
- Propuso el plan por bloques.

## Prompt 2 · Ajustes al plan

> Apruebo el plan con estos cambios:
> 1. Sin entidad de ejemplo. Mueve al bloque A lo de B: PlanCuidadoEntity, HabitoEntity, PasoRutinaEntity, PlanDao y HabitoDao, registrados en AppDatabase. El bloque B queda solo para MapeadoresHabitos.kt.
> 2. En AppDatabase usa .fallbackToDestructiveMigration(dropAllTables = true). En el KDoc explica que es para la etapa de desarrollo con 4 personas agregando tablas, y que en producción se usarían migraciones. Menciónalo también en BASE_COMPARTIDA.md.
> 3. aEntidad() que devuelve null para HabitoMedicamento: aprobado. Al guardar, usa mapNotNull.
> 4. Antes del bloque A, reescribe AGENTS.md con las reglas de este pedido […]. No lo incluyas en los commits.
> 5. DataStore 1.3.0, el chip "Mostrar inactivos" y las pestañas: aprobados.
> Empieza con el bloque A.

**Qué hizo el asistente (bloque A, rama `base-compartida`):**
- Reescribió `AGENTS.md` (archivo personal, excluido de Git).
- Dependencias en `libs.versions.toml` y `app/build.gradle.kts`: Retrofit 2.11.0, converter-gson 2.11.0, logging-interceptor 4.12.0, coroutines 1.10.2, lifecycle-viewmodel-compose (misma versión que lifecycle-runtime-ktx), Room 2.8.5 con KSP 2.3.5 y DataStore Preferences 1.3.0.
- Permiso `INTERNET` y reglas de R8 para los DTO.
- `util/Resultado.kt` y `util/LlamarApi.kt`.
- `data/remote/RetrofitClient.kt` (cliente OkHttp compartido, log BODY, 15 s).
- Entidades `PlanCuidadoEntity`, `HabitoEntity` (tabla única con columna `tipo`) y `PasoRutinaEntity`; DAOs `PlanDao` y `HabitoDao`.
  - Además de lo pedido, `HabitoDao.observarHabitos()` devuelve todos los hábitos: el repositorio los necesita para armar todos los planes con un solo `combine`.
- `data/local/AppDatabase.kt` con `fallbackToDestructiveMigration(dropAllTables = true)`, explicado en el KDoc.
- `docs/BASE_COMPARTIDA.md`.

## Prompt 3 · Bloques B a F

> Ya uní el PR de base-compartida a main. Revisé el bloque A y está bien.
> Crea la rama area2-habitos-mvvm-room desde main actualizado y sigue con los bloques B a F, con estos ajustes:
> 1. MIGRACIONES como en mi práctica "Biología a tu alcance" (https://github.com/Nox4dr1/android-app-API-Practica, data/local/AppDatabase.kt): en el bloque C, al agregar RecomendacionEntity (recomendaciones_cache), sube cuidados.db a versión 2 con MIGRACION_1_2 (CREATE TABLE IF NOT EXISTS ... con exactamente las columnas, tipos y NOT NULL que genera Room) y .addMigrations(MIGRACION_1_2). El fallbackToDestructiveMigration se queda SOLO como red de seguridad. Explícalo en el KDoc. Agrega en BASE_COMPARTIDA.md: quien agregue una tabla sube la versión y escribe su MIGRACION_X_Y.
> 2. aEntidad() que devuelve null para HabitoMedicamento: aprobado. Al guardar, usa mapNotNull.
> 3. Reescribe AGENTS.md con las reglas de este pedido […]. No lo incluyas en los commits.
> 4. DataStore 1.3.0, el chip "Mostrar inactivos" y las pestañas "Mis hábitos" / "Recomendaciones": aprobados.
> REFERENCIAS: mi segundo parcial (https://github.com/Nox4dr1/2doParcial-PrograIII, estilo de los repositorios cache-first; allí los ViewModels son AndroidViewModel, aquí van con constructor + Factory) y el proyecto del docente (https://github.com/JohnnHidalgo/P3-Proyecto-Integrador, PreferenciasUsuario.kt para hacer PreferenciasPlan).
> Cada bloque: compila, commit y push. Al final, el enlace del PR a main.

**Qué hizo el asistente:**
- Creó la rama `area2-habitos-mvvm-room` desde `main` actualizado.
- Leyó las tres referencias: las migraciones de la práctica (`object : Migration(a, b)` con `CREATE TABLE IF NOT EXISTS` y `.addMigrations(...)`), los repositorios cache-first y el ViewModel del 2.º parcial (Room como única fuente para la pantalla, `actualizar()` devuelve `Resultado`, `combine` + `stateIn`) y `PreferenciasUsuario` del docente (`preferencesDataStore` como extensión de `Context`, un `Flow` con `map` y un `suspend fun` con `edit`).
- Actualizó `AGENTS.md` con la regla de migraciones y las referencias.

**Bloque B:** `data/MapeadoresHabitos.kt`
- `PlanCuidado.aEntidad()` / `PlanCuidadoEntity.aModelo(habitos)`.
- `Habito.aEntidad(planId)`: `when (this)` llena las columnas del tipo; devuelve `null` para `HabitoMedicamento` (área 3).
- `HabitoRutina.pasosAEntidades()`.
- `HabitoEntity.aModelo(pasos)`: `when (tipo)` arma la subclase correcta y reconstruye la `Programacion` desde el texto ISO/CSV.

**Bloque C:** API MyHealthfinder + caché
- Verificó el JSON real con `curl.exe "https://odphp.health.gov/myhealthfinder/api/v4/itemlist.json?Type=topic&Lang=es"`: los títulos SÍ vienen en español (`"Language": "Spanish"`). Diferencias con lo esperado: `Total` es 103 (no 104), hay un bloque `Query` (se ignora) y algunos títulos terminan en espacio (se recortan con `trim()`).
- DTO en `data/remote/dto/TemasDtos.kt` (`TemasResponseDto` → `ResultDto` → `ItemsDto` → `TemaDto`) con `@SerializedName`.
- `MyHealthfinderApiService.obtenerTemas()` y `RetrofitClient.myHealthfinderApi`.
- `model/Recomendacion.kt`, `RecomendacionEntity` (`recomendaciones_cache`) y `RecomendacionDao` (`reemplazarTodas` con `@Transaction`).
- `RecomendacionesRepository` + `Impl` cache-first: si la API falla o no trae temas, devuelve `Resultado.Error` y no toca la caché.
- `cuidados.db` sube a **versión 2** con `MIGRACION_1_2` (`CREATE TABLE IF NOT EXISTS \`recomendaciones_cache\` (\`id\` TEXT NOT NULL, \`titulo\` TEXT NOT NULL, PRIMARY KEY(\`id\`))`) y `.addMigrations(MIGRACION_1_2)`. El `fallbackToDestructiveMigration` queda solo como red de seguridad.
- `BASE_COMPARTIDA.md`: tabla de versiones, ejemplo de `MIGRACION_2_3` y equivalencias de tipos Kotlin → SQL.

**Bloque D:** `HabitosRepository` + `HabitosRepositoryImpl(planDao, habitoDao)`
- `observarPlanes()`: `combine` de planes, hábitos y pasos; agrupa con `groupBy` y arma los modelos.
- `sembrarSiVacio()`: si `contarPlanes() == 0`, guarda `DatosHabitos.planes` (planes → hábitos con `mapNotNull` → pasos, por las claves foráneas).
- `cambiarActivo()` y `agregarDesdeRecomendacion()` (HabitoRutina, categoría "Recomendación", diario 09:00, desde hoy, id = `System.currentTimeMillis()`).

**Bloque E:** MVVM en la pantalla Plan
- `ui/habitos/PlanUiState.kt`: planes, personaSeleccionada, recomendaciones, cargando, error y mostrarInactivos; `planSeleccionado` y `habitosVisibles(hoy)`.
- `ui/habitos/PlanViewModel.kt`: recibe las interfaces por constructor (no es AndroidViewModel); `uiState` con `combine` + `stateIn(WhileSubscribed(5_000))`; `init` siembra y actualiza recomendaciones; `seleccionarPersona`, `cambiarMostrarInactivos`, `alternarActivo`, `agregarDesdeRecomendacion`, `actualizarRecomendaciones` (ignora llamadas dobles). `Factory` con `viewModelFactory { initializer { … } }`.
- `PlanScreen(modifier, viewModel = viewModel(factory = PlanViewModel.Factory))`: misma llamada desde MainActivity. Lee el estado con `collectAsStateWithLifecycle` y delega en `PlanContenido` (sin ViewModel, con `@Preview`).
- Pestañas "Mis hábitos" / "Recomendaciones" con `PrimaryTabRow` (`TabRow` está obsoleto).
- `HabitoComponentes.kt`: `InterruptorActivo` (toda la fila es tocable, mín. 48 dp, el texto dice "Activo"/"Desactivado" para no depender del color), chip "Mostrar inactivos", `RecomendacionCard` ("Agregar a mi plan" / "Ya está en el plan"), `EstadoCargando`, `EstadoError` (Reintentar) y `EstadoVacio`, con vistas previas.
- Aviso en la pestaña: las recomendaciones son información general y no reemplazan las indicaciones del médico.

**Bloque E2:** DataStore
- Versión usada: **`androidx.datastore:datastore-preferences:1.3.0`** (la estable más reciente al 2026-12-03, consultada con la herramienta de versiones de Android Studio).
- `data/datastore/PreferenciasPlan.kt`, con la forma de `PreferenciasUsuario` del docente: `preferencesDataStore` como extensión privada de `Context`, `Flow` con `data.map { … }` y `suspend fun` con `edit { … }`.
  - `personaSeleccionada: Flow<Long?>`, `mostrarInactivos: Flow<Boolean>`, `guardarPersona(id)`, `cambiarMostrarInactivos(mostrar)`.
  - El KDoc explica la diferencia: Room guarda DATOS (tablas) y DataStore guarda PREFERENCIAS pequeñas (clave-valor).
- `PlanViewModel` recibe `PreferenciasPlan` por constructor (tercera dependencia en la `Factory`) y la combina en el `uiState`. Si la persona guardada ya no tiene plan, muestra el primero.

**Bloque F:** documentación
- README: sección "Área 2 — Plan de hábitos" con el diagrama de capas, la tabla capa → archivos y las decisiones de diseño. Se actualizó solo la fila del área 2 en la tabla de módulos.
- Este registro al día.
- Pull Request de `area2-habitos-mvvm-room` a `main`.
