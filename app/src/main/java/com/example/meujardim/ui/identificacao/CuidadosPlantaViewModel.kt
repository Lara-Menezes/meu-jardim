package com.example.meujardim.ui.identificacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meujardim.data.model.EspecieParaCuidados
import com.example.meujardim.data.repository.ConsultaCuidados
import com.example.meujardim.data.repository.PerenualRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class CuidadosPlantaUiState(
    val especie: EspecieParaCuidados? = null,
    val consulta: ConsultaCuidados = ConsultaCuidados.Carregando
)

internal class CuidadosPlantaViewModel(
    private val repositorio: PerenualRepository = PerenualRepository()
) : ViewModel() {
    private val _estado = MutableStateFlow(CuidadosPlantaUiState())
    val estado = _estado.asStateFlow()
    private var consulta: Job? = null

    fun carregar(especie: EspecieParaCuidados, repetir: Boolean = false) {
        if (_estado.value.especie == especie && (!repetir || consulta?.isActive == true)) return
        consulta?.cancel()
        _estado.value = CuidadosPlantaUiState(especie)
        consulta = viewModelScope.launch {
            val resultado = repositorio.consultar(especie)
            ensureActive()
            _estado.value = CuidadosPlantaUiState(especie, resultado)
        }
    }
}
