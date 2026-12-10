package com.example.equipo5cuidados.data.repository

import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
import com.example.equipo5cuidados.data.remote.dto.ContactoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PersonaNubeDto

/*
 * Área 1 · Mapeadores de la nube (SQLite Cloud) a las entidades de Room.
 *
 * SQLite no tiene tipo booleano: la nube manda 0 o 1. Aquí se convierte a Boolean
 * con `== 1` (cualquier otro número cuenta como false).
 */

/** Convierte una persona recibida de la nube en su fila de `personas`. */
fun PersonaNubeDto.aEntidad(): PersonaEntity = PersonaEntity(
    id = id,
    nombre = nombre,
    telefono = telefono,
    fotoUri = fotoUri,
    esCuidador = esCuidador == 1,
    rolCuidador = rolCuidador,
    pinHash = pinHash,
    cuidadorActivo = cuidadorActivo == 1,
    esPersonaCuidada = esPersonaCuidada == 1,
    colorPerfil = colorPerfil,
    notas = notas,
    consentimientoRegistrado = consentimientoRegistrado == 1,
    cuidadoPorIds = cuidadoPorIds
)

/** Convierte un contacto de emergencia recibido de la nube en su fila de `contactos_emergencia`. */
fun ContactoNubeDto.aEntidad(): ContactoEmergenciaEntity = ContactoEmergenciaEntity(
    id = id,
    personaCuidadaId = personaCuidadaId,
    nombre = nombre,
    telefono = telefono,
    parentesco = parentesco,
    esPrincipal = esPrincipal == 1
)
