# Área 2 — Plan de hábitos

**Responsable:** Adriana Milenka Torrico Cardoso ([Nox4dr1](https://github.com/Nox4dr1))

← Volver al [README](../README.md)

La pestaña **Plan** muestra el plan de cuidados de cada persona en dos pestañas: **Mis hábitos** y **Recomendaciones**. Las recomendaciones vienen de la API **MyHealthfinder v4** (gobierno de EE. UU., gratuita, sin clave, en español). Son información general: la app no da consejos médicos.

## Funciones

| Función | Cómo se usa | Dónde se guarda |
| --- | --- | --- |
| Ver el plan de cada persona | Chips con las personas **cuidadas**, leídas desde Room con `PersonasRepository` del área 1 (`observarPersonas()`, solo lectura): si alguien agrega una persona cuidada en Personas, aparece sola en el selector. Debajo, un encabezado con el nombre, "Cuidada por: …" y los hábitos activos hoy. Como la app abre en Hoy, Plan también **siembra las personas** si la base está vacía (`sembrarSiVacio()`, que no hace nada si ya hay personas). Si una persona no tiene plan, se ve su lista vacía; su plan ("Plan de <nombre>") se crea al agregarle el primer hábito o recomendación. Se recuerda la última persona elegida | Room (personas y plan) y DataStore (persona elegida) |
| Encabezado adaptable al bajar | Al bajar más de 48 dp en una lista que sigue necesitando desplazarse con el encabezado chico, el selector de persona se oculta y `EncabezadoPlan` pasa a `EncabezadoPlanCompacto` (una línea de 56 dp con el nombre y la cantidad activa). La regla pura `debeAchicarse()` aplica histéresis para evitar rebotes en listas cortas; solo vuelve a agrandarse al subir hasta arriba del todo | Estado de UI en Compose |
| Filtrar hábitos | Chips Todos / Rutina / Medición / Seguimiento y **Mostrar inactivos** | DataStore (mostrar inactivos) |
| Ver detalles de un hábito | Tocar la tarjeta: descripción, pasos ordenados, rango de valores o formato de respuesta | — |
| Activar / desactivar | Interruptor **Activo** en cada tarjeta | Room |
| **Crear un hábito** | Botón **Nuevo hábito**: tipo, título, descripción, frecuencia (todos los días, algunos días, cada N días, una vez), horas y campos del tipo (pasos, rango posible, pregunta y escala). Antes de guardar se revisa con `Habito.validar()` y `aceptaValor()` y se muestran todos los errores juntos | Room |
| **Eliminar un hábito** | Deslizar la tarjeta hacia la izquierda (o usar la acción de accesibilidad **Eliminar hábito**), sin diálogo de confirmación. Muestra una Snackbar **"Hábito eliminado"** con botón **Deshacer** que restaura el hábito con el mismo `id` y todos sus pasos. Los pasos se borran solos por `CASCADE` | Room |
| Ver recomendaciones | Pestaña **Recomendaciones**; funcionan sin internet con la última copia guardada | Room (caché) |
| **Leer el detalle de una recomendación** | Tocar la tarjeta o **Leer más**: título y secciones en texto simple (sin HTML). Necesita internet; si falla, muestra **Reintentar** | No se guarda |
| Agregar una recomendación al plan | **Agregar a mi plan** (en la lista o en el detalle) abre el **mismo formulario de hábito prellenado** (`datosDesdeRecomendacion`) con título y descripción de la recomendación, donde el cuidador **puede elegir el tipo** (Rutina, Medición o Seguimiento), ajustar el horario y guardar. Si ya está en el plan, el botón dice **Ya está en el plan** | Room |
| **Buscar recomendaciones** | Campo **Buscar recomendación** arriba de la lista: filtra por título las recomendaciones guardadas (`LIKE` en Room). **Funciona sin internet** | Room (consulta a la caché) |
| Recomendación del día | Tarjeta destacada arriba de la lista. Se elige de la caché según la fecha (`elegirRecomendacionDelDia()`): el mismo día muestra siempre el mismo tema | Se calcula (no se guarda) |
| Recomendaciones leídas y guardadas | Botones **Guardar** (para leer después) y **Ya leída**; al abrir un detalle que carga bien se marca leída sola. Filtros **Todas / Guardadas / Sin leer** | DataStore |
| Plantillas rápidas | En **Nuevo hábito**, chips (Tomar agua, Caminata 10 min, Medir presión, Control de dolor) que llenan el formulario con un toque | — |
| Resumen del plan | En el encabezado: número de hábitos activos hoy y cuántos hay de cada tipo; si no hay hábitos, un mensaje que explica cómo empezar | Se calcula (no se guarda) |
| Hitos del cuidador | Tarjeta **Logros del cuidador** (desplegable) con 4 logros sin presión: Primer paso, Plan equilibrado, Cuidador informado y Espíritu Ayni. La regla pura `organizaElPlan()` define qué acciones cuentan para **Espíritu Ayni**: crear, agregar recomendación o cambiar activo sí cuentan; **eliminar ya no cuenta** (evita ganar el logro deslizando + Deshacer) | DataStore (progreso) y Room (planes) |

## Capturas de pantalla

Capturas tomadas sobre la app en ejecución:

| Mis hábitos | Recomendaciones | Nuevo hábito |
| --- | --- | --- |
| ![Plan - Mis hábitos](capturas/plan_mis_habitos.png) | ![Plan - Recomendaciones](capturas/plan_recomendaciones.png) | ![Formulario Nuevo hábito](capturas/plan_nuevo_habito.png) |

## Capas (MVVM)

```text
PlanScreen ─▶ PlanViewModel ─▶ HabitosRepository ──────────────▶ Room (planes, hábitos, pasos)
 (Compose)    (StateFlow)    RecomendacionesRepository ──────┬▶ Room (recomendaciones_cache)
                   │                                         └▶ Retrofit (MyHealthfinder)
                   ├─▶ PersonasRepository (área 1) ───────────▶ Room (personas; solo lectura + siembra)
                   └─▶ PreferenciasPlanRepository (interfaz) ─▶ PreferenciasPlan ─▶ DataStore
                                                                (persona seleccionada, mostrar inactivos,
                                                                 hitos, recomendaciones leídas y guardadas)
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Vista | `ui/habitos/PlanScreen.kt`, `HabitoComponentes.kt`, `FormularioHabitoScreen.kt`, `DetalleRecomendacionScreen.kt`, `ColoresPlan.kt` | Dibuja el `PlanUiState` y avisa al ViewModel con callbacks. La lista, el formulario y el detalle se alternan con variables de estado (sin librería de navegación). `PlanContenido` no depende del ViewModel y tiene vista previa. |
| Lógica pura de UI | `ui/habitos/FormularioHabito.kt`, `EncabezadoAdaptable.kt`, `HitosYResumen.kt`, `PersonaDelPlan.kt`, `HabitoEliminado.kt` | `construirHabito()` y `datosDesdeRecomendacion()`; `debeAchicarse()` para el encabezado adaptable; `calcularHitos()`, `organizaElPlan()`, `construirResumenPlan()` y `elegirRecomendacionDelDia()`; `aPersonaDelPlan()`; `HabitoEliminado` para deshacer en memoria. |
| ViewModel | `ui/habitos/PlanViewModel.kt`, `ui/habitos/PlanUiState.kt` | Combina Room, DataStore y el estado de carga en un `StateFlow` (`combine` + `stateIn`). El detalle de una recomendación va en otro `StateFlow` (`EstadoDetalle`: cargando, listo o error). Recibe interfaces por constructor (`HabitosRepository`, `RecomendacionesRepository`, `PreferenciasPlanRepository`, `PersonasRepository`) y se crea con `PlanViewModel.Factory`. |
| Repositorios | `data/HabitosRepository.kt` + `Impl`, `data/RecomendacionesRepository.kt` + `Impl` | Interfaz + implementación (SOLID, D). `HabitosRepositoryImpl.agregarHabito()` usa el método `@Transaction` de `HabitoDao` (`insertarHabitoConPasos`). Recomendaciones **cache-first**: la pantalla lee de Room y la API solo actualiza Room. |
| Mapeadores | `data/MapeadoresHabitos.kt` | Convierten DTO ↔ entidad ↔ modelo (`aEntidad()`, `aModelo()`, `crearPlanPara()`). |
| Remoto (Retrofit) | `data/remote/MyHealthfinderApiService.kt`, `data/remote/dto/TemasDtos.kt`, `data/remote/dto/DetalleTemaDtos.kt`, `data/remote/RetrofitClient.kt` | `GET itemlist.json?Type=topic&Lang=es` (lista) y `GET topicsearch.json?TopicId={id}&Lang=es` (detalle). Errores con `util/Resultado` y `util/llamarApi`; el HTML se limpia con `util/quitarEtiquetasHtml`. |
| Local (Room) | `data/local/AppDatabase.kt`, `data/local/entity/*`, `data/local/dao/PlanDao.kt`, `HabitoDao.kt`, `RecomendacionDao.kt` | `cuidados.db` **v5** con 8 tablas: `planes_cuidado`, `habitos`, `pasos_rutina` (v1, área 2); `recomendaciones_cache` (v2, área 2, `MIGRACION_1_2`); `personas` y `contactos_emergencia` (v3, área 1, `MIGRACION_2_3`); `medicamentos_cache` (v4, área 3, `MIGRACION_3_4`); `medicamentos_guardados` (v5, área 3, `MIGRACION_4_5`). `HabitoDao` incluye `@Transaction insertarHabitoConPasos()`. |
| Preferencias (DataStore) | `data/datastore/PreferenciasPlanRepository.kt`, `PreferenciasPlan.kt` | Interfaz + implementación sobre DataStore Preferences. Recuerda la persona seleccionada, si se muestran los inactivos, el progreso de los hitos y las recomendaciones leídas y guardadas. |
| Modelo | `model/Habito.kt`, `model/PlanCuidado.kt`, `model/Programacion.kt`, `model/Recomendacion.kt`, `model/DetalleRecomendacion.kt` | Clases del diagrama. `Habito` es sellada (rutina, medición, seguimiento; medicamento es del área 3). |
| Datos de ejemplo | `data/DatosHabitos.kt` | Se guardan en Room la primera vez que se abre la app (`sembrarSiVacio`). |

## Decisiones de diseño

- **Una sola tabla para la clase sellada `Habito`** ("tabla única con columna tipo"): la columna `tipo` dice si es RUTINA, MEDICION o SEGUIMIENTO; las columnas propias de cada tipo quedan en `null` en los demás. Los pasos de las rutinas van en `pasos_rutina`.
- **Inserción atómica con `@Transaction`:** `HabitoDao.insertarHabitoConPasos()` guarda la fila de `habitos` y las filas de `pasos_rutina` en una única transacción. Si falla la inserción de los pasos, Room revierte también el hábito; así al crear o al pulsar "Deshacer" nunca queda una rutina sin pasos.
- **Un único flujo para crear y agregar recomendación:** se eliminó `agregarDesdeRecomendacion()` de `HabitosRepository` porque ahora las recomendaciones abren el formulario prellenado (`datosDesdeRecomendacion`) y se guardan por `PlanViewModel.agregarHabito(..., desdeRecomendacion = true)`.
- **Interfaz `PreferenciasPlanRepository`:** desacopla `PlanViewModel` de DataStore (`PreferenciasPlan`), completando la inversión de dependencias en todas sus dependencias para poder probar el ViewModel solo con fakes en memoria.
- **Regla pura para "Espíritu Ayni" (`organizaElPlan`):** al pasar a borrado con Snackbar "Deshacer", eliminar un hábito dejó de sumar progreso en `personasOrganizadasIds` para evitar ganar el logro borrando y deshaciendo.
- **`HabitoMedicamento` no se guarda aquí:** es del área 3. `Habito.aEntidad()` devuelve `null` para él y al guardar se usa `mapNotNull`.
- **Fechas y horas como texto ISO** (`"2026-12-03"`, `"09:00"`), sin TypeConverters.
- **Room vs. DataStore:** Room guarda datos (tablas); DataStore guarda preferencias pequeñas (clave-valor).
- **Migraciones:** cada tabla nueva sube la versión con su `MIGRACION_X_Y`. Ver [`BASE_COMPARTIDA.md`](BASE_COMPARTIDA.md).
- **El detalle de una recomendación no se guarda:** es texto largo que cambia en la fuente; se pide en línea cada vez (sin tabla ni migración nueva).

## Pruebas

### Pruebas unitarias (`app/src/test`)

Usan JUnit y `kotlinx-coroutines-test` (`Dispatchers.setMain` en `PlanViewModelTest`), con implementaciones falsas en memoria. En el proyecto completo hay **63 pruebas unitarias en 16 archivos** (59 de área 2 y utilidades compartidas, 3 de área 4 y 1 de plantilla):

| Archivo | Pruebas | Qué prueba |
| --- | ---: | --- |
| `data/HabitosRepositoryImplTest.kt` | 3 | Con DAO falso, `agregarHabito()` llama una sola vez a `@Transaction insertarHabitoConPasos` para rutina con pasos y medición, e ignora `HabitoMedicamento` |
| `data/MapeadoresHabitosTest.kt` | 6 | Ida y vuelta `Habito` → `HabitoEntity` → `Habito` (rutina con pasos, medición, seguimiento); medicamento → `null`; `TemaDto` → `RecomendacionEntity` con `trim()` |
| `data/PlanNuevoTest.kt` | 3 | Nombre del plan nuevo ("Plan de <primer nombre>" o texto general) y plan vacío unido a la persona |
| `data/RecomendacionesRepositoryImplTest.kt` | 3 | Buscador con un DAO falso en memoria: quita espacios, texto en blanco devuelve todas ordenadas, sin coincidencias devuelve lista vacía |
| `model/HabitoTest.kt` | 7 | `validar()` y `aceptaValor()` de cada tipo |
| `model/ProgramacionTest.kt` | 7 | `ocurrenciasEn()` para cada frecuencia y `descripcion()` |
| `ui/habitos/DatosDesdeRecomendacionTest.kt` | 2 | Prellenado del formulario desde una recomendación (`datosDesdeRecomendacion`) |
| `ui/habitos/EncabezadoAdaptableTest.kt` | 3 | `debeAchicarse()` evita el rebote en listas cortas y exige desplazamiento mínimo |
| `ui/habitos/HitosYResumenTest.kt` | 8 | `calcularHitos()`, `organizaElPlan()` (eliminar no cuenta), `construirResumenPlan()` y `elegirRecomendacionDelDia()` |
| `ui/habitos/PersonaDelPlanTest.kt` | 4 | `aPersonaDelPlan()`: solo personas cuidadas y nombres de quienes las cuidan |
| `ui/habitos/PlantillasHabitoTest.kt` | 1 | Todas las plantillas rápidas pasan la validación sin errores |
| `ui/habitos/PlanViewModelTest.kt` | 5 | Con fakes de los 4 repositorios/preferencias: cambio de persona en `uiState`, `agregarHabito(desdeRecomendacion = true)` para "Cuidador informado", `eliminarHabito` + `deshacerEliminacion` con mismo `id` y pasos, error de API conservando caché, y que eliminar no cuenta para "Espíritu Ayni" |
| `util/LlamarApiTest.kt` | 5 | `llamarApi` con `IOException`, `HttpException` y `JsonParseException`; relanza `CancellationException` |
| `util/TextoHtmlTest.kt` | 2 | `quitarEtiquetasHtml()` con listas, enlaces y entidades |
| `data/DatosAgendaTest.kt` (área 4) | 3 | Generación de eventos de agenda del día |
| `ExampleUnitTest.kt` (plantilla) | 1 | Prueba de ejemplo de la plantilla de Android Studio |

### Pruebas instrumentadas (`app/src/androidTest`)

Se ejecutan en dispositivo/emulador con Room en memoria. Hay **5 pruebas instrumentadas en 3 archivos**:

| Archivo | Pruebas | Qué prueba |
| --- | ---: | --- |
| `data/local/HabitoDaoTransaccionTest.kt` | 2 | `@Transaction insertarHabitoConPasos`: revierte también el hábito si falla un paso por FK inválida, y guarda hábito + pasos cuando son válidos |
| `data/local/AgendaDatabaseTest.kt` (área 4) | 2 | Observación reactiva entre Plan y Hoy, y persistencia de mediciones |
| `ExampleInstrumentedTest.kt` (plantilla) | 1 | Contexto de la aplicación |

Para correrlas:

- **Pruebas unitarias:** `./gradlew testDebugUnitTest` (en Windows: `gradlew.bat testDebugUnitTest`). Reporte en `app/build/reports/tests/testDebugUnitTest/index.html`.
- **Pruebas instrumentadas:** `./gradlew connectedDebugAndroidTest` (en Windows: `gradlew.bat connectedDebugAndroidTest`).
- **Android Studio:** clic derecho en `app/src/test` o `app/src/androidTest` → **Run 'Tests in ...'**.
