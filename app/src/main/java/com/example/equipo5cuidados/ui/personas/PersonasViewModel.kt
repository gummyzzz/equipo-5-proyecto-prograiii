package com.example.equipo5cuidados.ui.personas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.BuildConfig
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.datastore.PreferenciasPersonas
import com.example.equipo5cuidados.data.remote.PersonasNubeApiService
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.data.repository.PersonasRepository
import com.example.equipo5cuidados.data.repository.PersonasRepositoryImpl
import com.example.equipo5cuidados.model.Persona
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TipoIa {
    RESUMEN, EXPLICAR
}

data class PersonasUiState(
    val personas: List<Persona> = emptyList(),
    val cuidadorActivo: Persona? = null,
    val cargandoIa: Boolean = false,
    val resultadoIa: String? = null,
    val errorIa: String? = null,
    val errorPin: String? = null,
    val mostrarDialogoPin: Boolean = false,
    val personaSeleccionadaParaPin: Persona? = null,
    val mostrarDialogoRegistro: Boolean = false,
    val mostrarDialogoIa: Boolean = false,
    val tipoIa: TipoIa = TipoIa.RESUMEN,
    val cargandoNube: Boolean = false,
    val mensajeNube: String? = null
)

class PersonasViewModel(
    private val repository: PersonasRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.sembrarSiVacio()
        }
    }

    private val _cargandoIa = MutableStateFlow(false)
    private val _resultadoIa = MutableStateFlow<String?>(null)
    private val _errorIa = MutableStateFlow<String?>(null)
    private val _errorPin = MutableStateFlow<String?>(null)
    private val _mostrarDialogoPin = MutableStateFlow(false)
    private val _personaSeleccionadaParaPin = MutableStateFlow<Persona?>(null)
    private val _mostrarDialogoRegistro = MutableStateFlow(false)
    private val _mostrarDialogoIa = MutableStateFlow(false)
    private val _tipoIa = MutableStateFlow(TipoIa.RESUMEN)
    private val _cargandoNube = MutableStateFlow(false)
    private val _mensajeNube = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PersonasUiState> = combine(
        repository.observarPersonas(),
        repository.observarCuidadorActivo(),
        _cargandoIa,
        _resultadoIa,
        _errorIa,
        _errorPin,
        _mostrarDialogoPin,
        _personaSeleccionadaParaPin,
        _mostrarDialogoRegistro,
        _mostrarDialogoIa,
        _tipoIa,
        _cargandoNube,
        _mensajeNube
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val personas = flows[0] as List<Persona>
        val cuidadorActivo = flows[1] as Persona?
        val cargandoIa = flows[2] as Boolean
        val resultadoIa = flows[3] as String?
        val errorIa = flows[4] as String?
        val errorPin = flows[5] as String?
        val mostrarDialogoPin = flows[6] as Boolean
        val personaSelPin = flows[7] as Persona?
        val mostrarReg = flows[8] as Boolean
        val mostrarIa = flows[9] as Boolean
        val tipoIa = flows[10] as TipoIa
        val cargandoNube = flows[11] as Boolean
        val mensajeNube = flows[12] as String?

        PersonasUiState(
            personas = personas,
            cuidadorActivo = cuidadorActivo,
            cargandoIa = cargandoIa,
            resultadoIa = resultadoIa,
            errorIa = errorIa,
            errorPin = errorPin,
            mostrarDialogoPin = mostrarDialogoPin,
            personaSeleccionadaParaPin = personaSelPin,
            mostrarDialogoRegistro = mostrarReg,
            mostrarDialogoIa = mostrarIa,
            tipoIa = tipoIa,
            cargandoNube = cargandoNube,
            mensajeNube = mensajeNube
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PersonasUiState()
    )

    fun solicitarCambioCuidador(persona: Persona) {
        _errorPin.value = null
        _personaSeleccionadaParaPin.value = persona
        _mostrarDialogoPin.value = true
    }

    fun cerrarDialogoPin() {
        _mostrarDialogoPin.value = false
        _personaSeleccionadaParaPin.value = null
        _errorPin.value = null
    }

    fun cambiarCuidadorActivo(pinIngresado: String) {
        val persona = _personaSeleccionadaParaPin.value ?: return
        val cuidador = persona.cuidador
        if (cuidador != null && cuidador.verificarPin(pinIngresado)) {
            viewModelScope.launch {
                repository.cambiarCuidadorActivo(persona.id)
                cerrarDialogoPin()
            }
        } else {
            _errorPin.value = "PIN incorrecto"
        }
    }

    fun mostrarDialogoRegistro(mostrar: Boolean) {
        _mostrarDialogoRegistro.value = mostrar
    }

    fun registrarPersona(persona: Persona) {
        viewModelScope.launch {
            repository.insertarPersona(persona)
            _mostrarDialogoRegistro.value = false
        }
    }

    fun abrirDialogoIa(tipo: TipoIa) {
        _tipoIa.value = tipo
        _resultadoIa.value = null
        _errorIa.value = null
        _mostrarDialogoIa.value = true
    }

    fun cerrarDialogoIa() {
        _mostrarDialogoIa.value = false
    }

    fun resumirSemana(resumenRegistros: String) {
        viewModelScope.launch {
            _cargandoIa.value = true
            _errorIa.value = null
            _resultadoIa.value = null
            when (val resultado = repository.resumirSemanaParaCita(resumenRegistros, uiState.value.personas)) {
                is Resultado.Exito -> _resultadoIa.value = resultado.datos
                is Resultado.Error -> _errorIa.value = resultado.mensaje
            }
            _cargandoIa.value = false
        }
    }

    fun explicarTermino(termino: String) {
        viewModelScope.launch {
            _cargandoIa.value = true
            _errorIa.value = null
            _resultadoIa.value = null
            when (val resultado = repository.explicarTerminoMedico(termino)) {
                is Resultado.Exito -> _resultadoIa.value = resultado.datos
                is Resultado.Error -> _errorIa.value = resultado.mensaje
            }
            _cargandoIa.value = false
        }
    }

    /**
     * Trae personas y contactos desde SQLite Cloud y deja el resultado en `mensajeNube`.
     * Si ya hay una descarga en curso, no hace nada (evita llamadas dobles).
     */
    fun traerDeLaNube() {
        if (_cargandoNube.value) return
        // Se marca antes de lanzar la corrutina para que un segundo toque inmediato ya lo vea.
        _cargandoNube.value = true
        _mensajeNube.value = null
        viewModelScope.launch {
            try {
                when (val resultado = repository.traerDeLaNube()) {
                    is Resultado.Exito -> _mensajeNube.value = "Datos sincronizados correctamente desde la nube."
                    is Resultado.Error -> _mensajeNube.value = resultado.mensaje
                }
            } finally {
                _cargandoNube.value = false
            }
        }
    }

    fun limpiarMensajeNube() {
        _mensajeNube.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
                val db = AppDatabase.obtener(app)
                val preferencias = PreferenciasPersonas(app)
                val repository = PersonasRepositoryImpl(
                    personaDao = db.personaDao(),
                    preferenciasPersonas = preferencias,
                    geminiApi = RetrofitClient.geminiApi,
                    geminiApiKey = BuildConfig.GEMINI_API_KEY,
                    nubeApi = RetrofitClient.servicioNube(PersonasNubeApiService::class.java)
                )
                PersonasViewModel(repository)
            }
        }
    }
}
