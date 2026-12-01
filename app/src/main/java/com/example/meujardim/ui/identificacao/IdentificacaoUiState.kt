package com.example.meujardim.ui.identificacao

import android.net.Uri
import com.example.meujardim.data.model.PlantNetResult

sealed interface IdentificacaoUiState {
    data object Inicial : IdentificacaoUiState
    data class FotoSelecionada(val foto: Uri) : IdentificacaoUiState
    data object Carregando : IdentificacaoUiState
    data class Sucesso(val resultados: List<PlantNetResult>) : IdentificacaoUiState
    data class Erro(val foto: Uri?, val mensagem: String) : IdentificacaoUiState
    data class SemResultados(val foto: Uri) : IdentificacaoUiState
}
