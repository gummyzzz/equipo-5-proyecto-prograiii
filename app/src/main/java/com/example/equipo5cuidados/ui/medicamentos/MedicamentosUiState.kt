package com.example.equipo5cuidados.ui.medicamentos

import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.model.HabitoMedicamento

/**
 * Estado observable de la pantalla de Medicamentos (patrón MVVM).
 */
data class MedicamentosUiState(
    val medicamentos: List<HabitoMedicamento> = emptyList(),
    val soloStockBajo: Boolean = false,
    val consultaCima: String = "losartan",
    val cargandoCima: Boolean = false,
    val mensajeCima: String? = null,
    val errorCima: String? = null,
    val cacheMedicamentos: List<MedicamentoCacheEntity> = emptyList(),
    val mensajeSnackbar: String? = null,
    val cargandoNube: Boolean = false,
) {
    val listaVisible: List<HabitoMedicamento>
        get() = if (soloStockBajo) {
            medicamentos.filter { med -> med.inventario?.estaBajo(med.cantidadPorToma) == true }
        } else {
            medicamentos
        }

    val cantidadStockBajo: Int
        get() = medicamentos.count { med -> med.inventario?.estaBajo(med.cantidadPorToma) == true }
}
