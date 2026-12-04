# Área 2 — Plan de hábitos

**Responsable:** Adriana Milenka Torrico Cardoso ([Nox4dr1](https://github.com/Nox4dr1))

← Volver al [README](../README.md)

La pestaña **Plan** muestra el plan de cuidados de cada persona en dos pestañas: **Mis hábitos** y **Recomendaciones**. Las recomendaciones vienen de la API **MyHealthfinder v4** (gobierno de EE. UU., gratuita, sin clave, en español). Son información general: la app no da consejos médicos.

## Funciones

| Función | Cómo se usa | Dónde se guarda |
| --- | --- | --- |
| Ver el plan de cada persona | Chips con las personas **cuidadas**, leídas desde Room con `PersonasRepository` del área 1 (`observarPersonas()`, solo lectura): si alguien agrega una persona cuidada en Personas, aparece sola en el selector. Debajo, un encabezado con el nombre, "Cuidada por: …" y los hábitos activos hoy. Como la app abre en Hoy, Plan también **siembra las personas** si la base está vacía (`sembrarSiVacio()`, que no hace nada si ya hay personas). Si una persona no tiene plan, se ve su lista vacía; su plan ("Plan de <nombre>") se crea al agregarle el primer hábito o recomendación. Se recuerda la última persona elegida | Room (personas y plan) y DataStore (persona elegida) |
| Filtrar hábitos | Chips Todos / Rutina / Medición / Seguimiento y **Mostrar inactivos** | DataStore (mostrar inactivos) |
| Ver detalles de un hábito | Tocar la tarjeta: descripción, pasos ordenados, rango de valores o formato de respuesta | — |
| Activar / desactivar | Interruptor **Activo** en cada tarjeta | Room |
| **Crear un hábito** | Botón **Nuevo hábito**: tipo, título, descripción, frecuencia (todos los días, algunos días, cada N días, una vez), horas y campos del tipo (pasos, rango posible, pregunta y escala). Antes de guardar se revisa con `Habito.validar()` y `aceptaValor()` y se muestran todos los errores juntos | Room |
| **Eliminar un hábito** | Abrir la tarjeta → **Eliminar hábito** → confirmar. Los pasos se borran solos (`CASCADE`) | Room |
| Ver recomendaciones | Pestaña **Recomendaciones**; funcionan sin internet con la última copia guardada | Room (caché) |
| **Leer el detalle de una recomendación** | Tocar la tarjeta o **Leer más**: título y secciones en texto simple (sin HTML). Necesita internet; si falla, muestra **Reintentar** | No se guarda |
| Agregar una recomendación al plan | **Agregar a mi plan** (en la lista o en el detalle): crea una rutina diaria a las 09:00. Si ya está, el botón dice **Ya está en el plan** | Room |
| **Buscar recomendaciones** | Campo **Buscar recomendación** arriba de la lista: filtra por título las recomendaciones guardadas (`LIKE` en Room). **Funciona sin internet** | Room (consulta a la caché) |
| Recomendación del día | Tarjeta destacada arriba de la lista. Se elige de la caché según la fecha (`elegirRecomendacionDelDia()`): el mismo día muestra siempre el mismo tema | Se calcula (no se guarda) |
| Recomendaciones leídas y guardadas | Botones **Guardar** (para leer después) y **Ya leída**; al abrir un detalle que carga bien se marca leída sola. Filtros **Todas / Guardadas / Sin leer** | DataStore |
| Plantillas rápidas | En **Nuevo hábito**, chips (Tomar agua, Caminata 10 min, Medir presión, Control de dolor) que llenan el formulario con un toque | — |
| Resumen del plan | En el encabezado: número de hábitos activos hoy y cuántos hay de cada tipo; si no hay hábitos, un mensaje que explica cómo empezar | Se calcula (no se guarda) |
| Hitos del cuidador | Tarjeta **Logros del cuidador** (desplegable) con 4 logros sin presión: Primer paso, Plan equilibrado, Cuidador informado y Espíritu Ayni | DataStore (progreso) y Room (planes) |

## Capas (MVVM)

```text
PlanScreen ─▶ PlanViewModel ─▶ HabitosRepository ─────────▶ Room (planes, hábitos, pasos)
 (Compose)    (StateFlow)    RecomendacionesRepository ─┬▶ Room (recomendaciones_cache)
                   │                                  └▶ Retrofit (MyHealthfinder)
                   ├─▶ PersonasRepository (área 1) ──▶ Room (personas; solo lectura + siembra)
                   └─▶ PreferenciasPlan ─▶ DataStore (persona seleccionada, mostrar inactivos,
                                                      hitos, recomendaciones leídas y guardadas)
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Vista | `ui/habitos/PlanScreen.kt`, `HabitoComponentes.kt`, `FormularioHabitoScreen.kt`, `DetalleRecomendacionScreen.kt` | Dibuja el `PlanUiState` y avisa al ViewModel con callbacks. La lista, el formulario y el detalle se alternan con variables de estado (sin librería de navegación). `PlanContenido` no depende del ViewModel y tiene vista previa. |
| Lógica del formulario | `ui/habitos/FormularioHabito.kt` | `construirHabito()` (Kotlin puro): convierte lo escrito en un `Habito` y junta los errores de lectura, de `validar()` y de `aceptaValor()`. |
| ViewModel | `ui/habitos/PlanViewModel.kt`, `ui/habitos/PlanUiState.kt` | Combina Room, DataStore y el estado de carga en un `StateFlow` (`combine` + `stateIn`). El detalle de una recomendación va en otro `StateFlow` (`EstadoDetalle`: cargando, listo o error). Recibe interfaces por constructor y se crea con `PlanViewModel.Factory`. |
| Repositorios | `data/HabitosRepository.kt` + `Impl`, `data/RecomendacionesRepository.kt` + `Impl` | Interfaz + implementación (SOLID, D). Recomendaciones **cache-first**: la pantalla lee de Room y la API solo actualiza Room. |
| Mapeadores | `data/MapeadoresHabitos.kt` | Convierten DTO ↔ entidad ↔ modelo (`aEntidad()`, `aModelo()`). |
| Remoto (Retrofit) | `data/remote/MyHealthfinderApiService.kt`, `data/remote/dto/TemasDtos.kt`, `data/remote/dto/DetalleTemaDtos.kt`, `data/remote/RetrofitClient.kt` | `GET itemlist.json?Type=topic&Lang=es` (lista) y `GET topicsearch.json?TopicId={id}&Lang=es` (detalle). Errores con `util/Resultado` y `util/llamarApi`; el HTML se limpia con `util/quitarEtiquetasHtml`. |
| Local (Room) | `data/local/AppDatabase.kt`, `data/local/entity/*`, `data/local/dao/PlanDao.kt`, `HabitoDao.kt`, `RecomendacionDao.kt` | `cuidados.db` **v4** con 7 tablas: `planes_cuidado`, `habitos`, `pasos_rutina` (v1, área 2); `recomendaciones_cache` (v2, área 2, `MIGRACION_1_2`); `personas` y `contactos_emergencia` (v3, área 1, `MIGRACION_2_3`); `medicamentos_cache` (v4, área 3, `MIGRACION_3_4`). |
| Preferencias (DataStore) | `data/datastore/PreferenciasPlan.kt` | Recuerda la persona seleccionada, si se muestran los inactivos, el progreso de los hitos y las recomendaciones leídas y guardadas. |
| Modelo | `model/Habito.kt`, `model/PlanCuidado.kt`, `model/Programacion.kt`, `model/Recomendacion.kt`, `model/DetalleRecomendacion.kt` | Clases del diagrama. `Habito` es sellada (rutina, medición, seguimiento; medicamento es del área 3). |
| Datos de ejemplo | `data/DatosHabitos.kt` | Se guardan en Room la primera vez que se abre la app (`sembrarSiVacio`). |

## Decisiones de diseño

- **Una sola tabla para la clase sellada `Habito`** ("tabla única con columna tipo"): la columna `tipo` dice si es RUTINA, MEDICION o SEGUIMIENTO; las columnas propias de cada tipo quedan en `null` en los demás. Los pasos de las rutinas van en `pasos_rutina`.
- **`HabitoMedicamento` no se guarda aquí:** es del área 3. `Habito.aEntidad()` devuelve `null` para él y al guardar se usa `mapNotNull`.
- **Fechas y horas como texto ISO** (`"2026-12-03"`, `"09:00"`), sin TypeConverters.
- **Room vs. DataStore:** Room guarda datos (tablas); DataStore guarda preferencias pequeñas (clave-valor).
- **Migraciones:** cada tabla nueva sube la versión con su `MIGRACION_X_Y`. Ver [`BASE_COMPARTIDA.md`](BASE_COMPARTIDA.md).
- **El detalle de una recomendación no se guarda:** es texto largo que cambia en la fuente; se pide en línea cada vez (sin tabla ni migración nueva).

## Pruebas unitarias

Están en `app/src/test/java/com/example/equipo5cuidados/` y usan solo JUnit (sin librerías nuevas). Son **45 pruebas en 11 archivos**:

| Archivo | Pruebas | Qué prueba |
| --- | ---: | --- |
| `data/MapeadoresHabitosTest.kt` | 6 | Ida y vuelta `Habito` → `HabitoEntity` → `Habito` (rutina con pasos, medición, seguimiento); medicamento → `null`; `TemaDto` → `RecomendacionEntity` con `trim()` |
| `data/PlanNuevoTest.kt` | 3 | Nombre del plan nuevo ("Plan de <primer nombre>" o texto general) y plan vacío unido a la persona |
| `data/RecomendacionesRepositoryImplTest.kt` | 3 | Buscador con un DAO falso en memoria: quita espacios, texto en blanco devuelve todas ordenadas, sin coincidencias devuelve lista vacía |
| `model/HabitoTest.kt` | 7 | `validar()` y `aceptaValor()` de cada tipo |
| `model/ProgramacionTest.kt` | 7 | `ocurrenciasEn()` para cada frecuencia y `descripcion()` |
| `ui/habitos/HitosYResumenTest.kt` | 6 | `calcularHitos()`, `construirResumenPlan()` y `elegirRecomendacionDelDia()` (determinista y cambia con la fecha) |
| `ui/habitos/PersonaDelPlanTest.kt` | 4 | `aPersonaDelPlan()`: solo personas cuidadas y nombres de quienes las cuidan |
| `ui/habitos/PlantillasHabitoTest.kt` | 1 | Todas las plantillas rápidas pasan la validación sin errores |
| `util/LlamarApiTest.kt` | 5 | `llamarApi` con `IOException`, `HttpException` y `JsonParseException`; relanza `CancellationException` |
| `util/TextoHtmlTest.kt` | 2 | `quitarEtiquetasHtml()` con listas, enlaces y entidades |
| `ExampleUnitTest.kt` | 1 | Prueba de ejemplo de la plantilla de Android Studio |

Para correrlas:

- **Terminal** (en la carpeta del proyecto): `./gradlew testDebugUnitTest` (en Windows: `gradlew.bat testDebugUnitTest`). El reporte queda en `app/build/reports/tests/testDebugUnitTest/index.html`.
- **Android Studio:** clic derecho en la carpeta `app/src/test` → **Run 'Tests in ...'**.
