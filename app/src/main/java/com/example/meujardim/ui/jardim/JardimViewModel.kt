package com.example.meujardim.ui.jardim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.model.PlantaJardim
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class JardimViewModel(
    private val repositorio: JardimRepository = JardimRepository(),
    private val relogio: Clock = Clock.systemUTC()
) : ViewModel() {
    private val _estado = MutableStateFlow(JardimUiState())
    val estado = _estado.asStateFlow()
    private val operacoesJardim = Mutex()
    private var consulta: Job? = null
    private var consultaDetalhe: Job? = null

    fun atualizarLista() {
        if (consulta?.isActive == true) return
        _estado.update { it.copy(lista = ListaJardimUiState.Carregando) }
        consulta = viewModelScope.launch {
            operacoesJardim.withLock {
                val lista = when (val resultado = repositorio.listarPlantas()) {
                    is ResultadoJardim.Erro -> ListaJardimUiState.Erro(resultado.mensagem)
                    is ResultadoJardim.Sucesso -> if (resultado.dados.isEmpty()) {
                        ListaJardimUiState.Vazio
                    } else {
                        posicionarPlantas(resultado.dados)
                    }
                }
                _estado.update { it.copy(lista = lista) }
            }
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
            val resultado = operacoesJardim.withLock {
                val plantas = (repositorio.listarPlantas() as? ResultadoJardim.Sucesso)?.dados
                val posicao = plantas?.let(PosicoesJardim::primeiraLivre) ?: SEM_POSICAO
                repositorio.cadastrarPlanta(dados.copy(posicaoJardim = posicao))
            }
            when (resultado) {
                is ResultadoJardim.Sucesso -> {
                    _estado.update { it.copy(cadastro = CadastroJardimUiState.Sucesso) }
                    atualizarListaAposMudanca()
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

    fun abrirDetalhes(id: String, recarregar: Boolean = false) {
        if (_estado.value.detalhe?.id == id && !recarregar) return
        if ((_estado.value.detalhe as? DetalheJardimUiState.Planta)?.operacao?.emAndamento == true) return

        consultaDetalhe?.cancel()
        _estado.update { it.copy(detalhe = DetalheJardimUiState.Carregando(id)) }
        consultaDetalhe = viewModelScope.launch {
            val resultado = repositorio.buscarPlantaPorId(id)
            ensureActive()
            val detalhe = when (resultado) {
                is ResultadoJardim.Sucesso -> DetalheJardimUiState.Planta(id, resultado.dados)
                is ResultadoJardim.Erro -> DetalheJardimUiState.Erro(id, resultado.mensagem)
            }
            _estado.update { it.copy(detalhe = detalhe) }
        }
    }

    fun fecharDetalhes() {
        if ((_estado.value.detalhe as? DetalheJardimUiState.Planta)?.operacao?.emAndamento == true) return
        consultaDetalhe?.cancel()
        _estado.update { it.copy(detalhe = null) }
    }

    fun editarPlanta(id: String, apelido: String, localizacao: String, observacoes: String) {
        val planta = plantaDisponivel(id) ?: return
        mudarOperacao(planta, OperacaoPlantaUiState.Salvando)
        // O PUT do MockAPI atualiza os campos presentes. Campos alheios à edição ficam fora do JSON.
        val dados = DadosPlantaJardim(
            apelido = apelido.trim(),
            localizacao = localizacao.trim(),
            observacoes = observacoes.trim()
        )
        viewModelScope.launch {
            when (val resultado = operacoesJardim.withLock { repositorio.atualizarPlanta(id, dados) }) {
                is ResultadoJardim.Sucesso -> {
                    val detalhe = DetalheJardimUiState.Planta(id, resultado.dados, OperacaoPlantaUiState.Editada)
                    _estado.update { it.copy(detalhe = detalhe) }
                    atualizarListaAposMudanca()
                }
                is ResultadoJardim.Erro -> mudarOperacao(planta, OperacaoPlantaUiState.Erro(resultado.mensagem))
            }
        }
    }

    fun excluirPlanta(id: String) {
        val planta = plantaDisponivel(id) ?: return
        mudarOperacao(planta, OperacaoPlantaUiState.Excluindo)
        viewModelScope.launch {
            when (val resultado = operacoesJardim.withLock { repositorio.excluirPlanta(id) }) {
                is ResultadoJardim.Sucesso -> {
                    _estado.update { it.copy(detalhe = DetalheJardimUiState.Excluida(id)) }
                    atualizarListaAposMudanca()
                }
                is ResultadoJardim.Erro -> mudarOperacao(planta, OperacaoPlantaUiState.Erro(resultado.mensagem))
            }
        }
    }

    fun limparOperacao(id: String) {
        val planta = plantaDisponivel(id) ?: return
        mudarOperacao(planta, OperacaoPlantaUiState.Inicial)
    }

    private fun plantaDisponivel(id: String): DetalheJardimUiState.Planta? =
        (_estado.value.detalhe as? DetalheJardimUiState.Planta)
            ?.takeIf { it.id == id && !it.operacao.emAndamento }

    private fun mudarOperacao(planta: DetalheJardimUiState.Planta, operacao: OperacaoPlantaUiState) {
        _estado.update { it.copy(detalhe = planta.copy(operacao = operacao)) }
    }

    private fun atualizarListaAposMudanca() {
        // Um carregamento pendente aguarda a gravação pelo mesmo mutex.
        atualizarLista()
    }

    private suspend fun posicionarPlantas(plantas: List<PlantaJardim>): ListaJardimUiState.Plantas {
        val confirmadas = mutableMapOf<String, Int>()
        val plano = PosicoesJardim.planejar(plantas)
        for ((id, posicao) in plano) {
            val resultado = repositorio.atualizarPlanta(id, DadosPlantaJardim(posicaoJardim = posicao))
            if (resultado is ResultadoJardim.Sucesso && resultado.dados.posicaoJardim == posicao) {
                confirmadas[id] = posicao
            }
        }
        val itens = plantas.map { planta ->
            confirmadas[planta.id]?.let { planta.copy(posicaoJardim = it) } ?: planta
        }
        return ListaJardimUiState.Plantas(itens, falhaAoPosicionar = confirmadas.size != plano.size)
    }
}
