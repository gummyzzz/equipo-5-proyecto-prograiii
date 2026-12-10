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
import com.example.equipo5cuidados.data.NubeMedicamentoRepository
import com.example.equipo5cuidados.data.NubeMedicamentoRepositoryImpl
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.local.dao.MedicamentoGuardadoDao
import com.example.equipo5cuidados.data.local.entity.MedicamentoGuardadoEntity
import com.example.equipo5cuidados.data.remote.MedicamentoNubeApiService
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.model.Inventario
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.util.Resultado
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MedicamentosViewModel(
    private val cacheRepository: MedicamentosCacheRepository,
    private val guardadoDao: MedicamentoGuardadoDao,
    private val nubeRepository: NubeMedicamentoRepository? = null
) : ViewModel() {

    private val _guardadosEnRoom = MutableStateFlow<List<HabitoMedicamento>>(emptyList())
    private val _soloStockBajo = MutableStateFlow(false)
    private val _consultaCima = MutableStateFlow("losartan")
    private val _cargandoCima = MutableStateFlow(false)
    private val _mensajeCima = MutableStateFlow<String?>(null)
    private val _errorCima = MutableStateFlow<String?>(null)
    private val _cargandoNube = MutableStateFlow(false)
    private val _mensajeSnackbar = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            guardadoDao.observarMedicamentosGuardados().collect { entidades ->
                _guardadosEnRoom.value = entidades.map { it.toHabitoMedicamento() }
            }
        }
    }

    private val _medicamentosCombinados: StateFlow<List<HabitoMedicamento>> = _guardadosEnRoom
        .combine(MutableStateFlow(DatosMedicamentos.medicamentosIniciales)) { guardados, iniciales ->
            val porId = LinkedHashMap<Long, HabitoMedicamento>()
            for (med in iniciales) {
                porId[med.id] = med
            }
            for (med in guardados) {
                porId[med.id] = med
            }
            porId.values.toList()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DatosMedicamentos.medicamentosIniciales
        )

    private data class EstadoInterno(
        val medicamentos: List<HabitoMedicamento>,
        val soloStockBajo: Boolean,
        val consultaCima: String,
        val cargandoCima: Boolean,
        val mensajeCima: String?,
        val errorCima: String?,
        val cargandoNube: Boolean,
        val mensajeSnackbar: String?
    )

    private val estadoInterno: StateFlow<EstadoInterno> = combine(
        _medicamentosCombinados,
        _soloStockBajo,
        _consultaCima,
        _cargandoCima,
        _mensajeCima,
        _errorCima,
        _cargandoNube
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        EstadoInterno(
            medicamentos = args[0] as List<HabitoMedicamento>,
            soloStockBajo = args[1] as Boolean,
            consultaCima = args[2] as String,
            cargandoCima = args[3] as Boolean,
            mensajeCima = args[4] as String?,
            errorCima = args[5] as String?,
            cargandoNube = args[6] as Boolean,
            mensajeSnackbar = _mensajeSnackbar.value
        )
    }.combine(_mensajeSnackbar) { base, snackbar ->
        base.copy(mensajeSnackbar = snackbar)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoInterno(
            medicamentos = _medicamentosCombinados.value,
            soloStockBajo = _soloStockBajo.value,
            consultaCima = _consultaCima.value,
            cargandoCima = _cargandoCima.value,
            mensajeCima = _mensajeCima.value,
            errorCima = _errorCima.value,
            cargandoNube = _cargandoNube.value,
            mensajeSnackbar = _mensajeSnackbar.value
        )
    )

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
            cargandoNube = interno.cargandoNube,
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

    fun traerDeLaNube() {
        if (_cargandoNube.value) return
        val repo = nubeRepository ?: return
        viewModelScope.launch {
            _cargandoNube.value = true
            when (val res = repo.traerMedicamentosDeLaNube()) {
                is Resultado.Exito -> {
                    _mensajeSnackbar.value = "Medicamentos sincronizados desde la nube."
                }
                is Resultado.Error -> {
                    _mensajeSnackbar.value = "No se pudo sincronizar con la nube: ${res.mensaje}. Se conservan tus datos locales."
                }
            }
            _cargandoNube.value = false
        }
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
        val actual = _medicamentosCombinados.value.find { it.id == medicamentoId } ?: return
        val inventarioActual = actual.inventario
        val nuevoInventario = inventarioActual?.descontar(actual.cantidadPorToma)
        val actualizado = actual.copy(inventario = nuevoInventario)

        _mensajeSnackbar.value = if (nuevoInventario != null && nuevoInventario.estaBajo(actual.cantidadPorToma)) {
            "Toma registrada de ${actual.nombre}. Stock bajo: quedan ${nuevoInventario.cantidadDisponible} ${actual.unidad}."
        } else {
            "Toma registrada de ${actual.nombre}."
        }

        viewModelScope.launch {
            guardadoDao.insertar(MedicamentoGuardadoEntity.fromHabitoMedicamento(actualizado))
        }
    }

    fun reponerInventario(medicamentoId: Long, cantidad: Double = 5.0) {
        val actual = _medicamentosCombinados.value.find { it.id == medicamentoId } ?: return
        val inventarioActual = actual.inventario ?: return
        val repuesto = inventarioActual.reponer(cantidad)
        val actualizado = actual.copy(inventario = repuesto)

        _mensajeSnackbar.value = "Se añadieron ${cantidad.toInt()} ${actual.unidad} a ${actual.nombre} (total: ${repuesto.cantidadDisponible})."

        viewModelScope.launch {
            guardadoDao.insertar(MedicamentoGuardadoEntity.fromHabitoMedicamento(actualizado))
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

        val nuevoId = (_medicamentosCombinados.value.maxOfOrNull { it.id } ?: 300L) + 1L
        val tituloFinal = if (!referenciaCima.isNullOrBlank()) {
            "$nombreLimpio $dosisLimpia (Ref. CIMA: ${referenciaCima.trim()})"
        } else {
            "$nombreLimpio $dosisLimpia"
        }

        val nuevoMedicamento = HabitoMedicamento(
            id = nuevoId,
            titulo = tituloFinal,
            descripcion = descripcion.trim(),
            fechaInicio = LocalDate.now(),
            fechaFin = null,
            activo = true,
            programacion = Programacion(
                frecuencia = Frecuencia.DIARIA,
                horas = listOf(LocalTime.of(8, 0))
            ),
            nombre = nombreLimpio,
            dosisIndicada = dosisLimpia,
            cantidadPorToma = cantidadPorToma,
            unidad = unidadLimpia,
            colorIdentificacion = "#2563EB",
            inventario = Inventario(
                cantidadDisponible = stockInicial.coerceAtLeast(0.0),
                umbralDosis = umbralDosis.coerceAtLeast(1)
            )
        )

        _mensajeSnackbar.value = "Se añadió ${nuevoMedicamento.nombre} (${nuevoMedicamento.dosisIndicada})."
        viewModelScope.launch {
            guardadoDao.insertar(MedicamentoGuardadoEntity.fromHabitoMedicamento(nuevoMedicamento))
        }
        return true
    }

    fun consumirSnackbar() {
        _mensajeSnackbar.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                val db = AppDatabase.obtener(app)
                MedicamentosViewModel(
                    cacheRepository = MedicamentosCacheRepositoryImpl(
                        api = RetrofitClient.cimaApi,
                        dao = db.medicamentoCacheDao()
                    ),
                    guardadoDao = db.medicamentoGuardadoDao(),
                    nubeRepository = NubeMedicamentoRepositoryImpl(
                        api = RetrofitClient.servicioNube(MedicamentoNubeApiService::class.java),
                        cacheDao = db.medicamentoCacheDao(),
                        guardadoDao = db.medicamentoGuardadoDao()
                    )
                )
            }
        }
    }
}