package com.example.equipo5cuidados.data.local

import com.example.equipo5cuidados.data.local.dao.RegistroActividadDao

/**
 * Traslada una copia de los registros de agenda.db una vez que cuidados.db tenga el DAO.
 * Se ejecutará antes de abrir el repositorio de Hoy sobre la base compartida.
 * La base de origen queda intacta y la importación se puede repetir si se interrumpe.
 */
internal suspend fun importarRegistrosAgenda(
    origen: RegistroActividadDao,
    destino: RegistroActividadDao
): Int {
    val registros = origen.leerParaImportar()
    if (registros.isEmpty()) return 0

    // Los IDs autogenerados pertenecen a cada archivo. La clave de ocurrencia es la identidad compartida.
    return destino.insertarImportados(registros.map { it.copy(id = 0) }).count { it != -1L }
}
