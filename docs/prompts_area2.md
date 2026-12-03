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
