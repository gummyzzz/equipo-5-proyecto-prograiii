# Ayni

> **Hoy te ayudo yo, mañana me ayudas tú.**

*Ayni* es el principio andino de reciprocidad: la ayuda que hoy se da en la familia o la comunidad vuelve mañana cuando uno la necesita.

**Sistema de Cuidados — Equipo 5** · Proyecto académico · Programación III · Aplicación Android

## Descripción

Sistema de Cuidados es una aplicación móvil desarrollada por el **Equipo 5** para apoyar la organización de actividades de cuidado de personas en el hogar. El proyecto reúne información de personas cuidadas, cuidadores, planes de cuidado, rutinas, mediciones, seguimientos y medicamentos.

## Integrantes

| Integrante | Área |
| --- | --- |
| [gummyzzz](https://github.com/gummyzzz) | 1 · Personas |
| [Nox4dr1](https://github.com/Nox4dr1) | 2 · Plan de hábitos |
| [Schwoppies](https://github.com/Schwoppies) | 3 · Medicamentos |
| [YerkoQuelali](https://github.com/YerkoQuelali) | 4 · Hoy |

## Objetivo

Organizar las tareas de cuidado, visualizar quién necesita atención y facilitar el seguimiento de actividades programadas, aplicando conceptos de **programación orientada a objetos**, como clases, herencia, asociaciones y polimorfismo.

## Tecnologías utilizadas

- **Kotlin** como lenguaje de programación.
- **Android Studio** como entorno de desarrollo.
- **Jetpack Compose y Material 3** para la interfaz.
- **Gradle con Kotlin DSL** para la construcción del proyecto.
- **Android 8.0 (API 26)** como versión mínima configurada.
- **MVVM** con `ViewModel` + `StateFlow` (la pantalla solo dibuja el estado que expone el ViewModel).
- **Room** (con **KSP**) para la base local `cuidados.db`, con **migraciones** por versión.
- **Retrofit + Gson** para consumir APIs REST (MyHealthfinder, CIMA y Gemini).
- **DataStore Preferences** para guardar preferencias pequeñas (clave-valor).
- **Corrutinas de Kotlin** (`suspend`, `Flow`, `viewModelScope`) para el trabajo en segundo plano.

## Módulos del sistema

Las cuatro áreas están integradas en `main`.

| Área | Responsable | Pantalla | Funcionalidades | Cómo está hecha |
| --- | --- | --- | --- | --- |
| **1. Personas** | [gummyzzz](https://github.com/gummyzzz) | `PersonasScreen` | Personas cuidadas y cuidadores, roles, notas y contactos de emergencia; registro de personas; cambio de cuidador activo con PIN; resumen semanal y explicación de términos médicos con IA. | MVVM (`PersonasViewModel` + `StateFlow`), Room (`personas`, `contactos_emergencia`), DataStore (cuidador activo) y Retrofit (Gemini). |
| **2. Plan de hábitos** | [Nox4dr1](https://github.com/Nox4dr1) | `PlanScreen` | Planes por persona; crear, activar/desactivar y eliminar hábitos (rutinas, mediciones, seguimientos); recomendaciones de salud preventiva con buscador y detalle (API MyHealthfinder). | MVVM (`PlanViewModel` + `StateFlow`), Room (planes, hábitos, pasos y caché de recomendaciones), Retrofit (MyHealthfinder) y DataStore (preferencias). Ver [detalle del área 2](docs/AREA2_PLAN_HABITOS.md). |
| **3. Medicamentos** | [Schwoppies](https://github.com/Schwoppies) | `MedicamentosScreen` | Medicamentos por persona, registro de tomas, inventario con aviso de stock bajo y búsqueda de medicamentos en CIMA. | MVVM (`MedicamentosViewModel` + `StateFlow`), Retrofit (CIMA) y Room (`medicamentos_cache`). El inventario y las tomas usan datos de ejemplo en memoria (`DatosMedicamentos`). |
| **4. Hoy** | [YerkoQuelali](https://github.com/YerkoQuelali) | `HoyScreen` | Agenda diaria, filtros por persona, avance, franjas horarias, tareas realizadas, omitidas o pospuestas y validación de mediciones. | Estado de Compose (`remember`, `mutableStateListOf`) con datos de ejemplo (`DatosAgenda`, que lee `DatosHabitos` y `DatosMedicamentos`). |

La navegación principal tiene cuatro pestañas: **Hoy, Plan, Medicamentos y Personas**.

## Área 2 — Plan de hábitos

Pestaña **Plan**: el plan de cada persona cuidada con sus hábitos (rutinas, mediciones y seguimientos), que se pueden crear, activar o desactivar y eliminar.
Incluye recomendaciones de salud preventiva de la API MyHealthfinder, con buscador sin internet, recomendación del día e hitos del cuidador.
Usa MVVM (`PlanViewModel` + `StateFlow`), Room, Retrofit y DataStore, y tiene 45 pruebas unitarias. Detalle completo (funciones, capas, decisiones y pruebas): [`docs/AREA2_PLAN_HABITOS.md`](docs/AREA2_PLAN_HABITOS.md).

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
│   ├── AREA2_PLAN_HABITOS.md     # Detalle del área 2 (funciones, capas, pruebas)
│   ├── BASE_COMPARTIDA.md        # Cómo agregar APIs, tablas y migraciones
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
