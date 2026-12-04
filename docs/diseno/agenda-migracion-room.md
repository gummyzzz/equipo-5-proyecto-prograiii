# Integración de Agenda en la base compartida

La rama de Agenda guarda en `agenda.db`. `cuidados.db` sigue en v4 y la propuesta `AppDatabase.MIGRACION_4_5` permanece sin registrar.

## Activación después de la aprobación

1. Verificar que la siguiente versión libre siga siendo 5. Agregar `RegistroActividadEntity` y `registroActividadDao()` a `AppDatabase`, cambiar la versión y registrar `MIGRACION_4_5` junto con las migraciones anteriores. La migración crea la tabla y sus índices.
2. Antes de exponer el repositorio de Hoy, abrir la base compartida migrada. Si existe `agenda.db`, llamar a `importarRegistrosAgenda` con los DAO de origen y destino. Esperar a que termine la transacción antes de leer o guardar desde Hoy. Si falla, conservar el archivo temporal y volver a intentar antes de abrir el repositorio compartido.
3. Construir `AgendaRepositoryImpl` con el DAO de `AppDatabase`. Mantener `agenda.db` durante la verificación de la actualización. La copia se puede ejecutar al inicializar de nuevo y los duplicados se ignoran por `clave`. Los registros existentes en el destino tienen prioridad. Room asigna IDs numéricos nuevos a las filas importadas.
4. Verificar la actualización con una base v4 y una `agenda.db` que contenga mediciones, omisiones y autorregistros. Confirmar la persistencia después de un reinicio, la conservación de las tablas previas y la ausencia de duplicados al ejecutar otra vez la importación.
