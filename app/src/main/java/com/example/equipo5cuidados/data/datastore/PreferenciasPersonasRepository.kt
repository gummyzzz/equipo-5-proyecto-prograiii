package com.example.equipo5cuidados.data.datastore

import kotlinx.coroutines.flow.Flow

/**
 * Preferencias de Personas (área 1): qué cuidador está activo.
 *
 * Es una interfaz para que `PersonasRepositoryImpl` no dependa de DataStore ni de un `Context`:
 * la app usa [PreferenciasPersonas] y las pruebas pueden pasar una versión falsa en memoria.
 */
interface PreferenciasPersonasRepository {

    /** Id del cuidador activo, o null si todavía no se eligió ninguno. */
    val cuidadorActivoId: Flow<Long?>

    /** Guarda [id] como el cuidador activo. */
    suspend fun guardarCuidadorActivo(id: Long)
}
