package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.remote.MyHealthfinderApiService
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.util.Resultado
import com.example.equipo5cuidados.util.llamarApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación cache-first de [RecomendacionesRepository].
 *
 * @param api servicio Retrofit de MyHealthfinder (fuente remota).
 * @param dao tabla `recomendaciones_cache` (fuente local; es la que ve la pantalla).
 */
class RecomendacionesRepositoryImpl(
    private val api: MyHealthfinderApiService,
    private val dao: RecomendacionDao
) : RecomendacionesRepository {

    /** Lee de Room y convierte cada fila al modelo. */
    override fun observarRecomendaciones(): Flow<List<Recomendacion>> =
        dao.observarTodas().map { filas -> filas.map { it.aModelo() } }

    /**
     * Llama a la API con [llamarApi] (que atrapa los errores de red).
     * - Si la API dice `"Error": "True"` o no trae temas, devuelve un error y NO toca la caché.
     * - Si trae temas, reemplaza la caché; la pantalla se entera sola por el Flow de Room.
     */
    override suspend fun actualizar(): Resultado<Int> =
        when (val respuesta = llamarApi { api.obtenerTemas() }) {
            is Resultado.Error -> respuesta
            is Resultado.Exito -> {
                val resultado = respuesta.datos.result
                val temas = resultado?.items?.item.orEmpty().mapNotNull { it.aEntidad() }
                when {
                    resultado?.error.equals("True", ignoreCase = true) ->
                        Resultado.Error("MyHealthfinder informó un error. Inténtalo más tarde.")
                    temas.isEmpty() ->
                        Resultado.Error("MyHealthfinder no devolvió recomendaciones.")
                    else -> {
                        dao.reemplazarTodas(temas)
                        Resultado.Exito(temas.size)
                    }
                }
            }
        }
}
