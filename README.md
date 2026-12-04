# Ayni

> **Hoy te ayudo yo, mañana me ayudas tú.**

*Ayni* es el principio andino de reciprocidad: la ayuda que hoy se da en la familia o la comunidad vuelve mañana cuando uno la necesita.

**Sistema de Cuidados — Equipo 5** · Proyecto académico · Programación III · Aplicación Android

## Descripción

Sistema de Cuidados es una aplicación móvil desarrollada por el **Equipo 5** para apoyar la organización de actividades de cuidado de personas en el hogar. El proyecto reúne información de personas cuidadas, cuidadores, planes de cuidado, rutinas, mediciones, seguimientos y medicamentos.

> **Estado del proyecto: en desarrollo.** No todas las funciones están integradas en la rama `main`; algunos módulos se encuentran en ramas y Pull Requests pendientes de revisión.

## Objetivo

Organizar las tareas de cuidado, visualizar quién necesita atención y facilitar el seguimiento de actividades programadas, aplicando conceptos de **programación orientada a objetos**, como clases, herencia, asociaciones y polimorfismo.

## Tecnologías utilizadas

- **Kotlin** como lenguaje de programación.
- **Android Studio** como entorno de desarrollo.
- **Jetpack Compose y Material 3** para la interfaz.
- **Gradle con Kotlin DSL** para la construcción del proyecto.
- **Android 8.0 (API 26)** como versión mínima configurada.

## Módulos del sistema

| Área | Pantalla | Funcionalidades | Estado |
| --- | --- | --- | --- |
| **1. Personas** | `PersonasScreen` | Consulta de personas cuidadas y cuidadores, roles, notas y contactos; botón para abrir el marcador telefónico. | Disponible en `main` con datos de ejemplo. |
| **2. Plan de cuidados** | `PlanScreen` | Planes por persona; crear, activar/desactivar y eliminar hábitos (rutinas, mediciones, seguimientos); recomendaciones de salud preventiva con su detalle (API MyHealthfinder). | MVVM + Room + Retrofit + DataStore (ver [Área 2 — Plan de hábitos](#área-2--plan-de-hábitos)). |
| **3. Medicamentos** | `MedicamentosScreen` | Gestión visual de medicamentos, avisos e inventario. | En desarrollo, en el [Pull Request #2](https://github.com/gummyzzz/equipo-5-proyecto-prograiii/pull/2); aún no integrado en `main`. |
| **4. Hoy** | `HoyScreen` | Agenda diaria, filtros por persona, avance, franjas horarias, tareas realizadas, omitidas o pospuestas y validación de mediciones. | En desarrollo, en el [Pull Request #3](https://github.com/gummyzzz/equipo-5-proyecto-prograiii/pull/3); aún no integrado en `main`. |

La navegación principal tiene cuatro pestañas: **Hoy, Plan, Medicamentos y Personas**. En la rama `main`, las pantallas Hoy y Medicamentos aún son provisionales.

## Área 2 — Plan de hábitos

**Responsable:** Adriana Milenka Torrico Cardoso

La pestaña **Plan** muestra el plan de cuidados de cada persona en dos pestañas: **Mis hábitos** y **Recomendaciones**. Las recomendaciones vienen de la API **MyHealthfinder v4** (gobierno de EE. UU., gratuita, sin clave, en español). Son información general: la app no da consejos médicos.

### Funciones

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

### Capas (MVVM)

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

### Decisiones de diseño

- **Una sola tabla para la clase sellada `Habito`** ("tabla única con columna tipo"): la columna `tipo` dice si es RUTINA, MEDICION o SEGUIMIENTO; las columnas propias de cada tipo quedan en `null` en los demás. Los pasos de las rutinas van en `pasos_rutina`.
- **`HabitoMedicamento` no se guarda aquí:** es del área 3. `Habito.aEntidad()` devuelve `null` para él y al guardar se usa `mapNotNull`.
- **Fechas y horas como texto ISO** (`"2026-12-03"`, `"09:00"`), sin TypeConverters.
- **Room vs. DataStore:** Room guarda datos (tablas); DataStore guarda preferencias pequeñas (clave-valor).
- **Migraciones:** cada tabla nueva sube la versión con su `MIGRACION_X_Y`. Ver [`docs/BASE_COMPARTIDA.md`](docs/BASE_COMPARTIDA.md).
- **El detalle de una recomendación no se guarda:** es texto largo que cambia en la fuente; se pide en línea cada vez (sin tabla ni migración nueva).

### Pruebas unitarias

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

## Diagrama de clases

Se conservan los diagramas de los dos momentos para mostrar cómo evolucionó el diseño.

### Primer momento · Modelo inicial

Diagrama UML usado como referencia para las entidades, sus atributos, métodos y relaciones (datos en memoria).

![Diagrama de clases · primer momento](docs/Diagrama_Clases_Momento1.png)

### Segundo momento · Modelo de dominio

El mismo modelo del primer momento, más las recomendaciones de salud (`Recomendacion`, `DetalleRecomendacion`, `SeccionRecomendacion`). Incluye las reglas de negocio de cada área.

![Diagrama de clases · segundo momento · modelo](docs/diseno/Diagrama_Clases_Momento2_Modelo.png)

Fuente PlantUML: [`Diagrama_Clases_Momento2_Modelo.puml`](docs/diseno/Diagrama_Clases_Momento2_Modelo.puml)

### Segundo momento · Arquitectura por capas

Muestra cómo se conectan las capas en cada área: pantalla (Compose) → ViewModel (StateFlow) → repositorios (interfaz + implementación) → Room (`cuidados.db` v4), Retrofit (APIs remotas) y DataStore (preferencias).

![Diagrama de clases · segundo momento · arquitectura](docs/diseno/Diagrama_Clases_Momento2_Arquitectura.svg)

Fuente PlantUML: [`Diagrama_Clases_Momento2_Arquitectura.puml`](docs/diseno/Diagrama_Clases_Momento2_Arquitectura.puml) · también en [PNG](docs/diseno/Diagrama_Clases_Momento2_Arquitectura.png)

### Conceptos de POO aplicados

- **Clases y objetos:** `Persona`, `Cuidador`, `PersonaCuidada`, `PlanCuidado` y `RegistroActividad`, entre otros.
- **Abstracción y herencia:** `Habito` se define como clase sellada y se especializa en rutinas, mediciones y seguimientos.
- **Polimorfismo:** los distintos hábitos implementan comportamientos como `tipo()` y `aceptaValor()`.
- **Relaciones entre clases:** cada evento de agenda se asocia con una persona, un hábito y, cuando corresponde, un registro.

## Diseño de interfaces

Los documentos de diseño están en [`docs/diseno/`](docs/diseno/).

**Boceto del Área 4 — Hoy** (incluido en la rama `modulo-agenda`):

![Boceto de la pantalla Hoy](docs/diseno/hoy_boceto.png)

*Este es un boceto de referencia, no una captura de la aplicación terminada.*

## Organización del proyecto

```text
equipo-5-proyecto-prograiii/
├── app/
│   └── src/main/
│       ├── java/com/example/equipo5cuidados/
│       │   ├── data/          # Datos y generadores de ejemplo
│       │   ├── model/         # Clases y reglas del dominio
│       │   ├── navigation/    # Destinos de navegación
│       │   ├── ui/            # Pantallas y tema visual
│       │   └── MainActivity.kt
│       └── res/               # Recursos de Android
├── docs/
│   ├── Diagrama_Clases_Momento1.png   # Diagrama del primer momento
│   └── diseno/                # Diseños, bocetos y diagramas del segundo momento
├── gradle/
└── README.md
```

Las carpetas anteriores describen la estructura general. Algunos archivos nuevos están disponibles únicamente en sus respectivas ramas mientras se revisan los Pull Requests.

## Cómo abrir y ejecutar la aplicación

1. Instalar **Android Studio** y configurar el SDK de Android correspondiente.
2. Clonar el repositorio:

   ```bash
   git clone https://github.com/gummyzzz/equipo-5-proyecto-prograiii.git
   ```

3. Abrir la carpeta descargada en Android Studio.
4. Sincronizar el proyecto con Gradle.
5. Seleccionar un emulador o dispositivo Android compatible y pulsar **Run**.

Para probar un módulo todavía no fusionado, seleccionar su rama correspondiente en Git. Su funcionamiento conjunto con otras ramas requiere integración y pruebas adicionales.

## Estado actual y pendientes

**Ya guardado en Room** (`cuidados.db` v4):

- **Personas** y contactos de emergencia (área 1).
- **Planes, hábitos y pasos** de rutina (área 2).
- **Recomendaciones** de MyHealthfinder como caché (área 2).
- Caché de medicamentos de CIMA (área 3).

La primera vez que se abre la app, los datos de ejemplo se guardan en Room (`sembrarSiVacio`); desde ahí, las pantallas de Personas y Plan leen y escriben en la base.

**Pendiente:**

- **Hoy** todavía arma el día con `DatosAgenda`, que lee `DatosHabitos` y `DatosMedicamentos` (datos de ejemplo en memoria), en vez de leer los planes guardados con `HabitosRepository.observarPlanes()`. Por eso un hábito nuevo creado en Plan todavía no aparece en Hoy.
- En **Medicamentos**, el inventario y las tomas están en memoria (`DatosMedicamentos`); solo la caché de CIMA está en Room.
- Es necesario realizar pruebas de integración entre las áreas antes de considerar terminada la aplicación.

## Trabajo colaborativo

Cada integrante desarrolla su módulo en una rama, utiliza commits descriptivos y solicita revisión mediante un **Pull Request** antes de integrar los cambios a `main`.

**Repositorio:** [equipo-5-proyecto-prograiii](https://github.com/gummyzzz/equipo-5-proyecto-prograiii)

---

**Proyecto con fines académicos.** La aplicación no sustituye la orientación de profesionales de la salud.
