package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.DetalleRecomendacion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow

/**
 * Recomendaciones de salud preventiva (área 2), con estrategia **cache-first**:
 * - [observarRecomendaciones] siempre lee de Room (funciona sin internet).
 * - [actualizar] pide los temas a la API y, si responde bien, reemplaza la caché.
 *
 * El ViewModel depende de esta interfaz, no de la implementación (principio D de SOLID).
 */
interface RecomendacionesRepository {

    /** Recomendaciones guardadas en el teléfono. Se actualiza sola cuando cambia la caché. */
    fun observarRecomendaciones(): Flow<List<Recomendacion>>

    /**
     * Recomendaciones guardadas en el teléfono cuyo título contiene [texto] (sin internet).
     * Si [texto] está vacío, devuelve todas. Se actualiza sola cuando cambia la caché.
     */
    fun buscarRecomendaciones(texto: String): Flow<List<Recomendacion>>

    /**
     * Descarga los temas y actualiza la caché.
     * @return [Resultado.Exito] con la cantidad guardada, o [Resultado.Error] con un mensaje
     *   (en ese caso la caché anterior se conserva).
     */
    suspend fun actualizar(): Resultado<Int>

    /**
     * Pide a la API el detalle del tema [id] (título y secciones en texto simple).
     * Solo funciona con internet: el detalle NO se guarda en Room.
     */
    suspend fun obtenerDetalle(id: String): Resultado<DetalleRecomendacion>
}
