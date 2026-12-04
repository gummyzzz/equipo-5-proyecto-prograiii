package com.example.equipo5cuidados.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStorePersonas by preferencesDataStore(name = "preferencias_personas")

class PreferenciasPersonas(private val contexto: Context) {
    val cuidadorActivoId: Flow<Long?> =
        contexto.dataStorePersonas.data.map { preferencias ->
            preferencias[LLAVE_CUIDADOR_ACTIVO_ID]
        }

    suspend fun guardarCuidadorActivo(id: Long) {
        contexto.dataStorePersonas.edit { preferencias ->
            preferencias[LLAVE_CUIDADOR_ACTIVO_ID] = id
        }
    }

    companion object {
        private val LLAVE_CUIDADOR_ACTIVO_ID = longPreferencesKey("cuidador_activo_id")
    }
}
