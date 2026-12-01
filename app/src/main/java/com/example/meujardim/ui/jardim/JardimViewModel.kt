package com.example.meujardim.ui.jardim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.model.prepararCadastro
import com.example.meujardim.data.repository.JardimRepository
import com.example.meujardim.data.repository.ResultadoJardim
import java.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class JardimViewModel(
    private val repositorio: JardimRepository = JardimRepository(),
    private val relogio: Clock = Clock.systemUTC()
) : ViewModel() {
    private val _estado = MutableStateFlow(JardimUiState())
    val estado = _estado.asStateFlow()
    private var consulta: Job? = null

    fun atualizarLista() {
        if (consulta?.isActive == true) return
        _estado.update { it.copy(lista = ListaJardimUiState.Carregando) }
        consulta = viewModelScope.launch {
            val resultado = repositorio.listarPlantas()
            ensureActive()
            val lista = when (resultado) {
                is ResultadoJardim.Erro -> ListaJardimUiState.Erro(resultado.mensagem)
                is ResultadoJardim.Sucesso -> if (resultado.dados.isEmpty()) {
                    ListaJardimUiState.Vazio
                } else {
                    ListaJardimUiState.Plantas(resultado.dados)
                }
            }
            _estado.update { it.copy(lista = lista) }
        }
    }

    fun cadastrar(
        especie: DadosPlantaJardim,
        cuidados: PerenualCuidados?,
        apelido: String,
        localizacao: String,
        observacoes: String
    ) {
        when (_estado.value.cadastro) {
            CadastroJardimUiState.Cadastrando, CadastroJardimUiState.Sucesso -> return
            else -> Unit
        }
        _estado.update { it.copy(cadastro = CadastroJardimUiState.Cadastrando) }
        val dados = especie.prepararCadastro(cuidados, apelido, localizacao, observacoes, relogio.instant())
        viewModelScope.launch {
            when (val resultado = repositorio.cadastrarPlanta(dados)) {
                is ResultadoJardim.Sucesso -> {
                    _estado.update { it.copy(cadastro = CadastroJardimUiState.Sucesso) }
                    // Uma consulta iniciada antes do POST pode conter uma lista desatualizada.
                    consulta?.cancel()
                    consulta = null
                    atualizarLista()
                }
                is ResultadoJardim.Erro -> _estado.update {
                    it.copy(cadastro = CadastroJardimUiState.Erro(resultado.mensagem))
                }
            }
        }
    }

    fun limparCadastro() {
        _estado.update {
            if (it.cadastro == CadastroJardimUiState.Cadastrando) it
            else it.copy(cadastro = CadastroJardimUiState.Inicial)
        }
    }
}
