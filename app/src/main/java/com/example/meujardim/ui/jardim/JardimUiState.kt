package com.example.meujardim.ui.jardim

import com.example.meujardim.data.model.PlantaJardim

internal data class JardimUiState(
    val lista: ListaJardimUiState = ListaJardimUiState.Carregando,
    val cadastro: CadastroJardimUiState = CadastroJardimUiState.Inicial
)

internal sealed interface ListaJardimUiState {
    data object Carregando : ListaJardimUiState
    data object Vazio : ListaJardimUiState
    data class Plantas(val itens: List<PlantaJardim>) : ListaJardimUiState
    data class Erro(val mensagem: String) : ListaJardimUiState
}

internal sealed interface CadastroJardimUiState {
    data object Inicial : CadastroJardimUiState
    data object Cadastrando : CadastroJardimUiState
    data object Sucesso : CadastroJardimUiState
    data class Erro(val mensagem: String) : CadastroJardimUiState
}
