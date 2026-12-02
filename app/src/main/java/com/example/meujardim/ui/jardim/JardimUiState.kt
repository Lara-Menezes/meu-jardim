package com.example.meujardim.ui.jardim

import com.example.meujardim.data.model.PlantaJardim

internal data class JardimUiState(
    val lista: ListaJardimUiState = ListaJardimUiState.Carregando,
    val cadastro: CadastroJardimUiState = CadastroJardimUiState.Inicial,
    val detalhe: DetalheJardimUiState? = null
)

internal sealed interface ListaJardimUiState {
    data object Carregando : ListaJardimUiState
    data object Vazio : ListaJardimUiState
    data class Plantas(val itens: List<PlantaJardim>, val falhaAoPosicionar: Boolean = false) : ListaJardimUiState
    data class Erro(val mensagem: String) : ListaJardimUiState
}

internal sealed interface CadastroJardimUiState {
    data object Inicial : CadastroJardimUiState
    data object Cadastrando : CadastroJardimUiState
    data object Sucesso : CadastroJardimUiState
    data class Erro(val mensagem: String) : CadastroJardimUiState
}

internal sealed interface DetalheJardimUiState {
    val id: String

    data class Carregando(override val id: String) : DetalheJardimUiState
    data class Erro(override val id: String, val mensagem: String) : DetalheJardimUiState
    data class Planta(
        override val id: String,
        val dados: PlantaJardim,
        val operacao: OperacaoPlantaUiState = OperacaoPlantaUiState.Inicial
    ) : DetalheJardimUiState
    data class Excluida(override val id: String) : DetalheJardimUiState
}

internal sealed interface OperacaoPlantaUiState {
    data object Inicial : OperacaoPlantaUiState
    data object Salvando : OperacaoPlantaUiState
    data object Excluindo : OperacaoPlantaUiState
    data object Editada : OperacaoPlantaUiState
    data class Erro(val mensagem: String) : OperacaoPlantaUiState

    val emAndamento: Boolean
        get() = this == Salvando || this == Excluindo
}
