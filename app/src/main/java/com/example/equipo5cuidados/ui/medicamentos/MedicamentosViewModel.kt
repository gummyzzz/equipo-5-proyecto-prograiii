package com.example.equipo5cuidados.ui.medicamentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.data.DatosMedicamentos
import com.example.equipo5cuidados.data.MedicamentosCacheRepository
import com.example.equipo5cuidados.data.MedicamentosCacheRepositoryImpl
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla Medicamentos (patrón MVVM).
 *
 * Recibe [MedicamentosCacheRepository] por constructor y expone el estado reactivo
 * mediante [uiState] (`StateFlow`). Se instancia con [Factory].
 */
class MedicamentosViewModel(
    private val cacheRepository: MedicamentosCacheRepository
) : ViewModel() {

    private val _medicamentos = MutableStateFlow(DatosMedicamentos.medicamentosIniciales)
    private val _soloStockBajo = MutableStateFlow(false)
    private val _consultaCima = MutableStateFlow("losartan")
    private val _cargandoCima = MutableStateFlow(false)
    private val _mensajeCima = MutableStateFlow<String?>(null)
    private val _errorCima = MutableStateFlow<String?>(null)
    private val _mensajeSnackbar = MutableStateFlow<String?>(null)

    private data class EstadoInterno(
        val medicamentos: List<com.example.equipo5cuidados.model.HabitoMedicamento>,
        val soloStockBajo: Boolean,
        val consultaCima: String,
        val cargandoCima: Boolean,
        val mensajeCima: String?,
        val errorCima: String?,
        val mensajeSnackbar: String?
    )

    private val estadoInterno: StateFlow<EstadoInterno> = combine(
        _medicamentos,
        _soloStockBajo,
        _consultaCima,
        _cargandoCima,
        _mensajeCima,
        _errorCima,
        _mensajeSnackbar
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        EstadoInterno(
            medicamentos = args[0] as List<com.example.equipo5cuidados.model.HabitoMedicamento>,
            soloStockBajo = args[1] as Boolean,
            consultaCima = args[2] as String,
            cargandoCima = args[3] as Boolean,
            mensajeCima = args[4] as String?,
            errorCima = args[5] as String?,
            mensajeSnackbar = args[6] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoInterno(
            medicamentos = _medicamentos.value,
            soloStockBajo = _soloStockBajo.value,
            consultaCima = _consultaCima.value,
            cargandoCima = _cargandoCima.value,
            mensajeCima = _mensajeCima.value,
            errorCima = _errorCima.value,
            mensajeSnackbar = _mensajeSnackbar.value
        )
    )

    /** Estado único observado por `MedicamentosScreen`. */
    val uiState: StateFlow<MedicamentosUiState> = combine(
        estadoInterno,
        cacheRepository.observarCache()
    ) { interno, cache ->
        MedicamentosUiState(
            medicamentos = interno.medicamentos,
            soloStockBajo = interno.soloStockBajo,
            consultaCima = interno.consultaCima,
            cargandoCima = interno.cargandoCima,
            mensajeCima = interno.mensajeCima,
            errorCima = interno.errorCima,
            cacheMedicamentos = cache,
            mensajeSnackbar = interno.mensajeSnackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MedicamentosUiState(medicamentos = DatosMedicamentos.medicamentosIniciales)
    )

    fun actualizarConsultaCima(texto: String) {
        _consultaCima.value = texto
    }

    fun alternarSoloStockBajo() {
        _soloStockBajo.update { !it }
    }

    fun buscarEnCima() {
        if (_cargandoCima.value) return
        val termino = _consultaCima.value.trim()
        if (termino.isBlank()) {
            _errorCima.value = "Escribe un término para buscar en CIMA."
            _mensajeCima.value = null
            return
        }
        viewModelScope.launch {
            _cargandoCima.value = true
            _errorCima.value = null
            _mensajeCima.value = null
            when (val res = cacheRepository.sincronizarPorNombre(termino)) {
                is Resultado.Exito -> {
                    _mensajeCima.value = "Guardados ${res.datos} registros en caché local."
                }
                is Resultado.Error -> {
                    _errorCima.value = res.mensaje
                }
            }
            _cargandoCima.value = false
        }
    }

    fun registrarToma(medicamentoId: Long) {
        var snackbar: String? = null
        _medicamentos.update { lista ->
            lista.map { actual ->
                if (actual.id != medicamentoId) {
                    actual
                } else {
                    val inventarioActual = actual.inventario
                    val nuevoInventario = inventarioActual?.descontar(actual.cantidadPorToma)
                    snackbar = if (nuevoInventario != null && nuevoInventario.estaBajo(actual.cantidadPorToma)) {
                        "Toma registrada de ${actual.nombre}. Stock bajo: quedan ${nuevoInventario.cantidadDisponible} ${actual.unidad}."
                    } else {
                        "Toma registrada de ${actual.nombre}."
                    }
                    actual.copy(inventario = nuevoInventario)
                }
            }
        }
        if (snackbar != null) {
            _mensajeSnackbar.value = snackbar
        }
    }

    fun reponerInventario(medicamentoId: Long, cantidad: Double = 5.0) {
        var snackbar: String? = null
        _medicamentos.update { lista ->
            lista.map { actual ->
                if (actual.id != medicamentoId) {
                    actual
                } else {
                    val inventarioActual = actual.inventario
                    if (inventarioActual != null) {
                        val repuesto = inventarioActual.reponer(cantidad)
                        snackbar = "Se añadieron ${cantidad.toInt()} ${actual.unidad} a ${actual.nombre} (total: ${repuesto.cantidadDisponible})."
                        actual.copy(inventario = repuesto)
                    } else {
                        actual
                    }
                }
            }
        }
        if (snackbar != null) {
            _mensajeSnackbar.value = snackbar
        }
    }

    fun agregarMedicamento(
        nombre: String,
        dosisIndicada: String,
        cantidadPorToma: Double = 1.0,
        unidad: String = "tableta",
        stockInicial: Double = 10.0,
        umbralDosis: Int = 3,
        descripcion: String = "Añadido desde Medicamentos",
        referenciaCima: String? = null
    ): Boolean {
        val nombreLimpio = nombre.trim()
        val dosisLimpia = dosisIndicada.trim()
        val unidadLimpia = unidad.trim().ifBlank { "tableta" }

        if (nombreLimpio.isBlank() || dosisLimpia.isBlank() || cantidadPorToma <= 0.0) {
            _mensajeSnackbar.value = "Completa nombre, dosis y cantidad por toma válida."
            return false
        }

        val nuevoId = (_medicamentos.value.maxOfOrNull { it.id } ?: 300L) + 1L
        val tituloFinal = if (!referenciaCima.isNullOrBlank()) {
            "$nombreLimpio $dosisLimpia (Ref. CIMA: ${referenciaCima.trim()})"
        } else {
            "$nombreLimpio $dosisLimpia"
        }

        val nuevoMedicamento = com.example.equipo5cuidados.model.HabitoMedicamento(
            id = nuevoId,
            titulo = tituloFinal,
            descripcion = descripcion.trim(),
            fechaInicio = java.time.LocalDate.now(),
            fechaFin = null,
            activo = true,
            programacion = com.example.equipo5cuidados.model.Programacion(
                frecuencia = com.example.equipo5cuidados.model.Frecuencia.DIARIA,
                horas = listOf(java.time.LocalTime.of(8, 0))
            ),
            nombre = nombreLimpio,
            dosisIndicada = dosisLimpia,
            cantidadPorToma = cantidadPorToma,
            unidad = unidadLimpia,
            colorIdentificacion = "#2563EB",
            inventario = com.example.equipo5cuidados.model.Inventario(
                cantidadDisponible = stockInicial.coerceAtLeast(0.0),
                umbralDosis = umbralDosis.coerceAtLeast(1)
            )
        )

        _medicamentos.update { actuales -> actuales + nuevoMedicamento }
        _mensajeSnackbar.value = "Se añadió ${nuevoMedicamento.nombre} (${nuevoMedicamento.dosisIndicada})."
        return true
    }

    fun consumirSnackbar() {
        _mensajeSnackbar.value = null
    }

    companion object {
        /**
         * Fábrica del ViewModel: arma [MedicamentosCacheRepositoryImpl] con Room y Retrofit.
         * Uso en la pantalla: `viewModel(factory = MedicamentosViewModel.Factory)`.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                val db = AppDatabase.obtener(app)
                MedicamentosViewModel(
                    cacheRepository = MedicamentosCacheRepositoryImpl(
                        api = RetrofitClient.cimaApi,
                        dao = db.medicamentoCacheDao()
                    )
                )
            }
        }
    }
}
