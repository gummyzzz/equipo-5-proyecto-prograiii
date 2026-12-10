package com.example.equipo5cuidados.data.repository

import com.example.equipo5cuidados.data.datastore.PreferenciasPersonasRepository
import com.example.equipo5cuidados.data.local.dao.PersonaDao
import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
import com.example.equipo5cuidados.data.remote.GeminiApiService
import com.example.equipo5cuidados.data.remote.PersonasNubeApiService
import com.example.equipo5cuidados.data.remote.dto.ContactoNubeDto
import com.example.equipo5cuidados.data.remote.dto.GeminiRequest
import com.example.equipo5cuidados.data.remote.dto.GeminiResponse
import com.example.equipo5cuidados.data.remote.dto.PersonaNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Pruebas unitarias de [PersonasRepositoryImpl.traerDeLaNube] (área 1) con la API de la nube,
 * el DAO, las preferencias y Gemini falsos en memoria.
 */
class PersonasRepositoryImplTest {

    /** API de la nube falsa: devuelve [personas] y [contactos], o falla en los contactos si se pide. */
    private class FakePersonasNubeApi(
        val personas: List<PersonaNubeDto> = emptyList(),
        val contactos: List<ContactoNubeDto> = emptyList(),
        val fallarContactos: Boolean = false
    ) : PersonasNubeApiService {
        override suspend fun listarPersonas(): RespuestaNube<List<PersonaNubeDto>> =
            RespuestaNube(personas)

        override suspend fun listarContactos(): RespuestaNube<List<ContactoNubeDto>> {
            if (fallarContactos) throw IOException("Sin red al pedir contactos")
            return RespuestaNube(contactos)
        }
    }

    /** DAO falso: solo registra lo que recibe [guardarDesdeNube]. */
    private class FakePersonaDao : PersonaDao {
        var personasGuardadas: List<PersonaEntity>? = null
        var contactosGuardados: List<ContactoEmergenciaEntity>? = null

        override fun observarPersonas(): Flow<List<PersonaEntity>> = MutableStateFlow(emptyList())
        override fun observarContactos(): Flow<List<ContactoEmergenciaEntity>> = MutableStateFlow(emptyList())
        override suspend fun contarPersonas(): Int = 0
        override suspend fun insertarPersonas(personas: List<PersonaEntity>) = Unit
        override suspend fun insertarPersona(persona: PersonaEntity) = Unit
        override suspend fun insertarContactos(contactos: List<ContactoEmergenciaEntity>) = Unit
        override suspend fun eliminarPersona(id: Long) = Unit

        override suspend fun guardarDesdeNube(
            personas: List<PersonaEntity>,
            contactos: List<ContactoEmergenciaEntity>
        ) {
            personasGuardadas = personas
            contactosGuardados = contactos
        }
    }

    private class FakePreferenciasPersonas : PreferenciasPersonasRepository {
        override val cuidadorActivoId: Flow<Long?> = MutableStateFlow(null)
        override suspend fun guardarCuidadorActivo(id: Long) = Unit
    }

    private class FakeGemini : GeminiApiService {
        override suspend fun generarContenido(apiKey: String, request: GeminiRequest): GeminiResponse =
            throw IOException("No se usa en estas pruebas")
    }

    private fun repositorio(api: PersonasNubeApiService, dao: PersonaDao) = PersonasRepositoryImpl(
        personaDao = dao,
        preferenciasPersonas = FakePreferenciasPersonas(),
        geminiApi = FakeGemini(),
        geminiApiKey = "",
        nubeApi = api
    )

    private val rosaNube = PersonaNubeDto(
        id = 1L, nombre = "Rosa", telefono = "70000001", fotoUri = null,
        esCuidador = 0, rolCuidador = null, pinHash = null, cuidadorActivo = 0,
        esPersonaCuidada = 1, colorPerfil = "#7E57C2", notas = "Usa bastón",
        consentimientoRegistrado = 1, cuidadoPorIds = "3"
    )

    private val contactoRosaNube = ContactoNubeDto(
        id = 10L, personaCuidadaId = 1L, nombre = "Carla", telefono = "70000010",
        parentesco = "Hija", esPrincipal = 1
    )

    @Test
    fun traerDeLaNube_exito_guardaPersonasYContactosConvertidos() = runBlocking {
        val dao = FakePersonaDao()
        val api = FakePersonasNubeApi(personas = listOf(rosaNube), contactos = listOf(contactoRosaNube))

        val resultado = repositorio(api, dao).traerDeLaNube()

        assertEquals(Resultado.Exito(Unit), resultado)
        val rosa = dao.personasGuardadas!!.single()
        assertEquals("Rosa", rosa.nombre)
        assertFalse(rosa.esCuidador)            // 0 -> false
        assertFalse(rosa.cuidadorActivo)        // 0 -> false
        assertTrue(rosa.esPersonaCuidada)       // 1 -> true
        assertTrue(rosa.consentimientoRegistrado)
        val contacto = dao.contactosGuardados!!.single()
        assertEquals(1L, contacto.personaCuidadaId)
        assertTrue(contacto.esPrincipal)        // 1 -> true
    }

    @Test
    fun traerDeLaNube_siFallanLosContactos_devuelveErrorYNoGuardaNada() = runBlocking {
        val dao = FakePersonaDao()
        val api = FakePersonasNubeApi(personas = listOf(rosaNube), fallarContactos = true)

        val resultado = repositorio(api, dao).traerDeLaNube()

        assertTrue(resultado is Resultado.Error)
        assertNull(dao.personasGuardadas)
        assertNull(dao.contactosGuardados)
    }
}
