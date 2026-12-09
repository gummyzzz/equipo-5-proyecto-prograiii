package com.example.equipo5cuidados.data.repository

import com.example.equipo5cuidados.BuildConfig
import com.example.equipo5cuidados.data.DatosPersonas
import com.example.equipo5cuidados.data.datastore.PreferenciasPersonas
import com.example.equipo5cuidados.data.local.dao.PersonaDao
import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
import com.example.equipo5cuidados.data.remote.GeminiApiService
import com.example.equipo5cuidados.data.remote.PersonasNubeApiService
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.data.remote.dto.GeminiContent
import com.example.equipo5cuidados.data.remote.dto.GeminiPart
import com.example.equipo5cuidados.data.remote.dto.GeminiRequest
import com.example.equipo5cuidados.model.ContactoEmergencia
import com.example.equipo5cuidados.model.Cuidador
import com.example.equipo5cuidados.model.Persona
import com.example.equipo5cuidados.model.PersonaCuidada
import com.example.equipo5cuidados.model.RolCuidador
import com.example.equipo5cuidados.util.Resultado
import com.example.equipo5cuidados.util.llamarApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

interface PersonasRepository {
    fun observarPersonas(): Flow<List<Persona>>
    fun observarContactos(): Flow<List<ContactoEmergencia>>
    fun observarCuidadorActivo(): Flow<Persona?>
    suspend fun sembrarSiVacio()
    suspend fun cambiarCuidadorActivo(personaId: Long)
    suspend fun insertarPersona(persona: Persona)
    suspend fun eliminarPersona(id: Long)
    suspend fun resumirSemanaParaCita(resumenRegistros: String, personas: List<Persona>): Resultado<String>
    suspend fun explicarTerminoMedico(termino: String): Resultado<String>
    suspend fun traerDeLaNube(): Resultado<Unit>
}

class PersonasRepositoryImpl(
    private val personaDao: PersonaDao,
    private val preferenciasPersonas: PreferenciasPersonas,
    private val geminiApi: GeminiApiService,
    private val geminiApiKey: String
) : PersonasRepository {

    override fun observarPersonas(): Flow<List<Persona>> =
        combine(
            personaDao.observarPersonas(),
            personaDao.observarContactos()
        ) { entidadesPersona, entidadesContacto ->
            val contactosPorPersona = entidadesContacto.groupBy { it.personaCuidadaId }
            entidadesPersona.map { entidad ->
                entidad.aModelo(contactosPorPersona[entidad.id].orEmpty())
            }
        }

    override fun observarContactos(): Flow<List<ContactoEmergencia>> =
        personaDao.observarContactos().map { lista ->
            lista.map { it.aModelo() }
        }

    override fun observarCuidadorActivo(): Flow<Persona?> =
        combine(
            observarPersonas(),
            preferenciasPersonas.cuidadorActivoId
        ) { personas, activoId ->
            personas.find { it.id == activoId } ?: personas.firstOrNull { it.esCuidador() }
        }

    override suspend fun sembrarSiVacio() {
        if (personaDao.contarPersonas() > 0) return
        val personasModelo = DatosPersonas.personas
        personaDao.insertarPersonas(personasModelo.map { it.aEntidad() })
        val contactos = personasModelo.flatMap { p ->
            p.personaCuidada?.contactos?.map { c -> c.aEntidad(p.id) }.orEmpty()
        }
        if (contactos.isNotEmpty()) {
            personaDao.insertarContactos(contactos)
        }
        val primerCuidador = personasModelo.firstOrNull { it.esCuidador() }
        if (primerCuidador != null) {
            preferenciasPersonas.guardarCuidadorActivo(primerCuidador.id)
        }
    }

    override suspend fun cambiarCuidadorActivo(personaId: Long) {
        preferenciasPersonas.guardarCuidadorActivo(personaId)
    }

    override suspend fun insertarPersona(persona: Persona) {
        personaDao.insertarPersona(persona.aEntidad())
        persona.personaCuidada?.contactos?.let { contactos ->
            personaDao.insertarContactos(contactos.map { it.aEntidad(persona.id) })
        }
    }

    override suspend fun eliminarPersona(id: Long) {
        personaDao.eliminarPersona(id)
    }

    override suspend fun traerDeLaNube(): Resultado<Unit> {
        val apiKey = BuildConfig.SQLITECLOUD_API_KEY
        if (apiKey.isBlank()) {
            return Resultado.Error("API Key de SQLite Cloud no configurada.")
        }
        val api = RetrofitClient.servicioNube(PersonasNubeApiService::class.java)

        val resultadoPersonas = llamarApi { api.listarPersonas(apiKey) }
        val resultadoContactos = llamarApi { api.listarContactos(apiKey) }

        return when {
            resultadoPersonas is Resultado.Error -> resultadoPersonas
            resultadoContactos is Resultado.Error -> resultadoContactos
            resultadoPersonas is Resultado.Exito && resultadoContactos is Resultado.Exito -> {
                val personasDto = resultadoPersonas.datos.data
                val contactosDto = resultadoContactos.datos.data

                val personasEntity = personasDto.map { dto ->
                    PersonaEntity(
                        id = dto.id,
                        nombre = dto.nombre,
                        telefono = dto.telefono,
                        fotoUri = dto.fotoUri,
                        esCuidador = dto.esCuidador == 1,
                        rolCuidador = dto.rolCuidador,
                        pinHash = dto.pinHash,
                        cuidadorActivo = dto.cuidadorActivo == 1,
                        esPersonaCuidada = dto.esPersonaCuidada == 1,
                        colorPerfil = dto.colorPerfil,
                        notas = dto.notas,
                        consentimientoRegistrado = dto.consentimientoRegistrado == 1,
                        cuidadoPorIds = dto.cuidadoPorIds
                    )
                }

                val contactosEntity = contactosDto.map { dto ->
                    ContactoEmergenciaEntity(
                        id = dto.id,
                        personaCuidadaId = dto.personaCuidadaId,
                        nombre = dto.nombre,
                        telefono = dto.telefono,
                        parentesco = dto.parentesco,
                        esPrincipal = dto.esPrincipal == 1
                    )
                }

                personaDao.insertarPersonas(personasEntity)
                if (contactosEntity.isNotEmpty()) {
                    personaDao.insertarContactos(contactosEntity)
                }
                Resultado.Exito(Unit)
            }
            else -> Resultado.Error("Error al sincronizar con la nube.")
        }
    }

    override suspend fun resumirSemanaParaCita(resumenRegistros: String, personas: List<Persona>): Resultado<String> {
        var textoAnonimizado = resumenRegistros
        personas.forEachIndexed { index, persona ->
            val label = "Persona ${('A' + index)}"
            textoAnonimizado = textoAnonimizado.replace(persona.nombre, label, ignoreCase = true)
            textoAnonimizado = textoAnonimizado.replace(persona.telefono, "[teléfono omitido]")
            persona.personaCuidada?.notas?.let { notas ->
                if (notas.isNotBlank()) {
                    textoAnonimizado = textoAnonimizado.replace(notas, "[notas omitidas]")
                }
            }
            persona.personaCuidada?.contactos?.forEach { contacto ->
                textoAnonimizado = textoAnonimizado.replace(contacto.nombre, "Contacto de $label", ignoreCase = true)
                textoAnonimizado = textoAnonimizado.replace(contacto.telefono, "[teléfono omitido]")
            }
        }

        val prompt = "A partir de los siguientes registros anonimizados de cuidados, redacta un único párrafo objetivo para la cita médica, sin diagnosticar ni sugerir dosis:\n\n$textoAnonimizado"
        val request = GeminiRequest(contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))))

        val resultado = llamarApi {
            geminiApi.generarContenido(apiKey = geminiApiKey, request = request)
        }

        return when (resultado) {
            is Resultado.Exito -> {
                val textoRespuesta = resultado.datos.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!textoRespuesta.isNullOrBlank()) {
                    Resultado.Exito(textoRespuesta.trim())
                } else {
                    Resultado.Error("No se pudo obtener respuesta de la IA.")
                }
            }
            is Resultado.Error -> resultado
        }
    }

    override suspend fun explicarTerminoMedico(termino: String): Resultado<String> {
        val prompt = "Explica el siguiente término médico en máximo 3 oraciones simples, sin diagnosticar ni sugerir dosis:\n\n$termino"
        val request = GeminiRequest(contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))))

        val resultado = llamarApi {
            geminiApi.generarContenido(apiKey = geminiApiKey, request = request)
        }

        return when (resultado) {
            is Resultado.Exito -> {
                val textoRespuesta = resultado.datos.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!textoRespuesta.isNullOrBlank()) {
                    Resultado.Exito(textoRespuesta.trim())
                } else {
                    Resultado.Error("No se pudo obtener explicación de la IA.")
                }
            }
            is Resultado.Error -> resultado
        }
    }
}

fun Persona.aEntidad(): PersonaEntity = PersonaEntity(
    id = id,
    nombre = nombre,
    telefono = telefono,
    fotoUri = fotoUri,
    esCuidador = esCuidador(),
    rolCuidador = cuidador?.rol?.name,
    pinHash = cuidador?.pinHash,
    cuidadorActivo = cuidador?.activo ?: false,
    esPersonaCuidada = esPersonaCuidada(),
    colorPerfil = personaCuidada?.colorPerfil,
    notas = personaCuidada?.notas,
    consentimientoRegistrado = personaCuidada?.consentimientoRegistrado ?: false,
    cuidadoPorIds = personaCuidada?.cuidadoPor?.joinToString(",") ?: ""
)

fun PersonaEntity.aModelo(contactosEntidades: List<ContactoEmergenciaEntity>): Persona = Persona(
    id = id,
    nombre = nombre,
    telefono = telefono,
    fotoUri = fotoUri,
    cuidador = if (esCuidador) Cuidador(
        personaId = id,
        rol = RolCuidador.valueOf(rolCuidador ?: "COLABORADOR"),
        pinHash = pinHash ?: "",
        activo = cuidadorActivo
    ) else null,
    personaCuidada = if (esPersonaCuidada) PersonaCuidada(
        personaId = id,
        colorPerfil = colorPerfil ?: "#7E57C2",
        notas = notas ?: "",
        consentimientoRegistrado = consentimientoRegistrado,
        contactos = contactosEntidades.map { it.aModelo() },
        cuidadoPor = cuidadoPorIds.split(",").mapNotNull { it.toLongOrNull() }
    ) else null
)

fun ContactoEmergencia.aEntidad(personaCuidadaId: Long): ContactoEmergenciaEntity = ContactoEmergenciaEntity(
    id = id,
    personaCuidadaId = personaCuidadaId,
    nombre = nombre,
    telefono = telefono,
    parentesco = parentesco,
    esPrincipal = esPrincipal
)

fun ContactoEmergenciaEntity.aModelo(): ContactoEmergencia = ContactoEmergencia(
    id = id,
    nombre = nombre,
    telefono = telefono,
    parentesco = parentesco,
    esPrincipal = esPrincipal
)
