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
| Hitos del cuidador | Tarjeta **Logros del cuidador** (desplegable) con 4 logros sin presión: Primer paso, Plan equilibrado, Cuidador informado y Espíritu Ayni. La regla pura `organizaElPlan()` define qué acciones cuentan para **Espíritu Ayni**: crear, agregar recomendación o cambiar activo sí cuentan; **eliminar ya no cuenta** (evita ganar el logro borrando y deshaciendo) | DataStore (progreso) y Room (planes) |
| Sincronización con la nube | Botón **Traer de la nube** en el encabezado: descarga el plan y hábitos desde SQLite Cloud a Room, con aviso flotante en caso de éxito o fallo | Room, Retrofit y SQLite Cloud |

## Capturas de pantalla

Capturas tomadas sobre la app en ejecución:

| Mis hábitos | Recomendaciones | Nuevo hábito |
| --- | --- | --- |
| ![Plan - Mis hábitos](capturas/plan_mis_habitos.png) | ![Plan - Recomendaciones](capturas/plan_recomendaciones.png) | ![Formulario Nuevo hábito](capturas/plan_nuevo_habito.png) |

## Conexión con SQLite Cloud

El Plan de hábitos es estrictamente **offline-first**: Room es la única fuente de verdad que alimenta la interfaz de usuario en todo momento. Cada cambio realizado localmente se copia de forma asíncrona a la nube llamando a Edge Functions mediante Retrofit, y un botón "Traer de la nube" permite sincronizar los datos remotos hacia Room. Si la conexión falla, el usuario no pierde nada ya que todo opera localmente en Room y solo se muestra un aviso flotante.

### Edge Functions utilizadas

| Nombre / Ruta | Método | Qué hace | Cuándo la llama la app |
| --- | --- | --- | --- |
| `habitos-de-plan` | GET | Devuelve la lista de filas de la tabla hábitos para un plan específico. | Al pulsar "Traer de la nube". |
| `pasos-de-rutina` | GET | Devuelve la lista de pasos para un hábito de tipo rutina. | Al descargar hábitos al pulsar "Traer de la nube". |
| `crear-habito` | POST | Inserta o reemplaza un hábito y sus pasos asociados (INSERT OR REPLACE). | Al agregar un nuevo hábito. |
| `cambiar-activo` | POST | Actualiza el estado activo/inactivo de un hábito. | Al activar o desactivar un hábito. |
| `eliminar-habito` | POST | Elimina un hábito y sus pasos asociados de la nube. | Al deslizar para eliminar un hábito. |
| `guardar-plan` | POST | Guarda o asegura el plan de cuidados en la nube (INSERT OR IGNORE). | Al subir un hábito nuevo (si falla, se ignora y continúa). |

### Autenticación y Seguridad
- La clave API (`SQLITECLOUD_API_KEY`) y la URL base (`SQLITECLOUD_URL`) se configuran en el archivo local `local.properties` (excluido de control de versiones) y se inyectan en `BuildConfig` de manera segura.
- Se utiliza un interceptor de OkHttpClient (`clienteNube`) que añade automáticamente el encabezado de autorización `Authorization: Bearer <clave>` a cada petición HTTP hacia la nube. Este interceptor está colocado después del interceptor de logging para evitar que la clave secreta aparezca en `Logcat`.

### Comportamiento ante fallos
- Si la red falla o el servidor responde con un error, la operación local en Room se completa con normalidad y se notifica al usuario mediante un aviso flotante (`avisoNube`: *"Guardado en el teléfono. No se pudo copiar a la nube"*), garantizando que la experiencia de usuario sea fluida y robusta sin pérdida de datos.
- Si la descarga de "Traer de la nube" falla a la mitad (por ejemplo, fallan los pasos de una rutina o llega un hábito con un tipo desconocido), no se toca lo que hay en el teléfono: no se guarda nada en Room y solo se muestra el aviso.

## Capas (MVVM)

```text
PlanScreen ─▶ PlanViewModel ─▶ HabitosRepository ──────────────▶ Room (planes, hábitos, pasos)
 (Compose)    (StateFlow)    RecomendacionesRepository ──────┬▶ Room (recomendaciones_cache)
                   │                                         └▶ Retrofit (MyHealthfinder)
                   ├─▶ PersonasRepository (área 1) ───────────▶ Room (personas; solo lectura + siembra)
                   ├─▶ NubePlanRepository ───────────────────▶ Retrofit (SQLite Cloud Edge Functions)
                   └─▶ PreferenciasPlanRepository (interfaz) ─▶ PreferenciasPlan ─▶ DataStore
                                                                (persona seleccionada, mostrar inactivos,
                                                                 hitos, recomendaciones leídas y guardadas)
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Vista | `ui/habitos/PlanScreen.kt`, `HabitoComponentes.kt`, `FormularioHabitoScreen.kt`, `DetalleRecomendacionScreen.kt`, `ColoresPlan.kt` | Dibuja el `PlanUiState` y avisa al ViewModel con callbacks. La lista, el formulario y el detalle se alternan con variables de estado (sin librería de navegación). `PlanContenido` no depende del ViewModel y tiene vista previa. |
| Lógica pura de UI | `ui/habitos/FormularioHabito.kt`, `EncabezadoAdaptable.kt`, `HitosYResumen.kt`, `PersonaDelPlan.kt`, `HabitoEliminado.kt` | `construirHabito()` y `datosDesdeRecomendacion()`; `debeAchicarse()` para el encabezado adaptable; `calcularHitos()`, `organizaElPlan()`, `construirResumenPlan()` y `elegirRecomendacionDelDia()`; `aPersonaDelPlan()`; `HabitoEliminado` para deshacer en memoria. |
| ViewModel | `ui/habitos/PlanViewModel.kt`, `ui/habitos/PlanUiState.kt` | Combina Room, DataStore y el estado de carga en un `StateFlow` (`combine` + `stateIn`). El detalle de una recomendación va en otro `StateFlow` (`EstadoDetalle`: cargando, listo o error). Recibe interfaces por constructor y se crea con `PlanViewModel.Factory`. |
| Repositorios | `data/HabitosRepository.kt` + `Impl`, `data/RecomendacionesRepository.kt` + `Impl`, `data/NubePlanRepository.kt` + `Impl` | Interfaz + implementación (SOLID, D). `HabitosRepositoryImpl.agregarHabito()` usa el método `@Transaction` de `HabitoDao` (`insertarHabitoConPasos`). `NubePlanRepositoryImpl` sincroniza con SQLite Cloud mediante Retrofit. |
| Mapeadores | `data/MapeadoresHabitos.kt` | Convierten DTO ↔ entidad ↔ modelo (`aEntidad()`, `aModelo()`, `aCuerpoNube()`, `crearPlanPara()`). |
| Remoto (Retrofit) | `data/remote/MyHealthfinderApiService.kt`, `data/remote/PlanNubeApiService.kt`, `data/remote/dto/*`, `data/remote/RetrofitClient.kt` | Llamadas a MyHealthfinder y a las Edge Functions de SQLite Cloud (con `clienteNube` y autenticación Bearer). Errores con `util/Resultado` y `util/llamarApi`. |
| Local (Room) | `data/local/AppDatabase.kt`, `data/local/entity/*`, `data/local/dao/PlanDao.kt`, `HabitoDao.kt`, `RecomendacionDao.kt` | `cuidados.db` **v5** con 8 tablas. `HabitoDao` incluye `@Transaction insertarHabitoConPasos()`. |
| Preferencias (DataStore) | `data/datastore/PreferenciasPlanRepository.kt`, `PreferenciasPlan.kt` | Interfaz + implementación sobre DataStore Preferences. |
| Modelo | `model/Habito.kt`, `model/PlanCuidado.kt`, `model/Programacion.kt`, `model/Recomendacion.kt`, `model/DetalleRecomendacion.kt` | Clases del diagrama. |
| Datos de ejemplo | `data/DatosHabitos.kt` | Se guardan en Room la primera vez que se abre la app (`sembrarSiVacio`). |

## Decisiones de diseño

- **Una sola tabla para la clase sellada `Habito`** ("tabla única con columna tipo"): la columna `tipo` dice si es RUTINA, MEDICION o SEGUIMIENTO; las columnas propias de cada tipo quedan en `null` en los demás. Los pasos de las rutinas van en `pasos_rutina`.
- **Inserción atómica con `@Transaction`:** `HabitoDao.insertarHabitoConPasos()` guarda la fila de `habitos` y las filas de `pasos_rutina` en una única transacción.
- **Offline-First con Sincronización en la Nube:** Room es la única fuente de verdad para la UI. Los cambios se replican en la nube asíncronamente; si falla, no se pierde nada y se muestra un aviso flotante. El botón "Traer de la nube" permite restaurar/descargar desde SQLite Cloud.
- **Regla pura para "Espíritu Ayni" (`organizaElPlan`):** al pasar a borrado con Snackbar "Deshacer", eliminar un hábito dejó de sumar progreso en `personasOrganizadasIds`.

## Pruebas

### Pruebas unitarias (`app/src/test`)

Usan JUnit y `kotlinx-coroutines-test` (`Dispatchers.setMain` en `PlanViewModelTest`), con implementaciones falsas en memoria. En el proyecto completo hay **74 pruebas unitarias en 17 archivos** (70 de área 2 y utilidades compartidas, 3 de área 4 y 1 de plantilla):

| Archivo | Pruebas | Qué prueba |
| --- | ---: | --- |
| `data/HabitosRepositoryImplTest.kt` | 3 | Con DAO falso, `agregarHabito()` llama una sola vez a `@Transaction insertarHabitoConPasos` para rutina con pasos y medición, e ignora `HabitoMedicamento` |
| `data/MapeadoresHabitosTest.kt` | 7 | Ida y vuelta `Habito` → `HabitoEntity` → `Habito` (rutina con pasos, medición, seguimiento), DTO nube y cuerpo nube; medicamento → `null`; `TemaDto` → `RecomendacionEntity` con `trim()` |
| `data/NubePlanRepositoryImplTest.kt` | 3 | Con API de la nube y DAO falsos: descarga una rutina con sus pasos; si fallan los pasos, falla toda la descarga; un tipo desconocido devuelve error sin cerrar la app |
| `data/PlanNuevoTest.kt` | 3 | Nombre del plan nuevo y plan vacío unido a la persona |
| `data/RecomendacionesRepositoryImplTest.kt` | 3 | Buscador con un DAO falso en memoria |
| `model/HabitoTest.kt` | 7 | `validar()` y `aceptaValor()` de cada tipo |
| `model/ProgramacionTest.kt` | 7 | `ocurrenciasEn()` para cada frecuencia y `descripcion()` |
| `ui/habitos/DatosDesdeRecomendacionTest.kt` | 2 | Prellenado del formulario desde una recomendación |
| `ui/habitos/EncabezadoAdaptableTest.kt` | 3 | `debeAchicarse()` evita el rebote en listas cortas |
| `ui/habitos/HitosYResumenTest.kt` | 8 | `calcularHitos()`, `organizaElPlan()`, `construirResumenPlan()` y `elegirRecomendacionDelDia()` |
| `ui/habitos/PersonaDelPlanTest.kt` | 4 | `aPersonaDelPlan()` |
| `ui/habitos/PlantillasHabitoTest.kt` | 1 | Plantillas rápidas pasan la validación sin errores |
| `ui/habitos/PlanViewModelTest.kt` | 12 | Con fakes de los 5 repositorios/preferencias, incluyendo pruebas para `agregarHabito` con éxito y fallo de nube, `eliminarHabito` y deshacer sincronizado, y `traerDeLaNube` (guarda en Room, no borra pasos locales si falla, avisa si llega un hábito inválido y no descarga dos veces) |
| `util/LlamarApiTest.kt` | 5 | `llamarApi` con errores y cancelación |
| `util/TextoHtmlTest.kt` | 2 | `quitarEtiquetasHtml()` |
| `data/DatosAgendaTest.kt` (área 4) | 3 | Generación de eventos de agenda del día |
| `ExampleUnitTest.kt` (plantilla) | 1 | Prueba de ejemplo |

### Pruebas instrumentadas (`app/src/androidTest`)

Se ejecutan en dispositivo/emulador con Room en memoria. Hay **5 pruebas instrumentadas en 3 archivos**:

| Archivo | Pruebas | Qué prueba |
| --- | ---: | --- |
| `data/local/HabitoDaoTransaccionTest.kt` | 2 | `@Transaction insertarHabitoConPasos` |
| `data/local/AgendaDatabaseTest.kt` (área 4) | 2 | Observación reactiva entre Plan y Hoy, y persistencia de mediciones |
| `ExampleInstrumentedTest.kt` (plantilla) | 1 | Contexto de la aplicación |

Para correrlas:

- **Pruebas unitarias:** `./gradlew testDebugUnitTest` (en Windows: `gradlew.bat testDebugUnitTest`).
- **Pruebas instrumentadas:** `./gradlew connectedDebugAndroidTest` (en Windows: `gradlew.bat connectedDebugAndroidTest`).
