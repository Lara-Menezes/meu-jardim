package com.example.meujardim.ui.identificacao

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.meujardim.BuildConfig
import com.example.meujardim.data.remote.PlantNetRetrofit
import com.example.meujardim.data.repository.IdentificacaoResultado
import com.example.meujardim.data.repository.PlantNetRepository
import com.example.meujardim.utils.ImageUtils
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class IdentificacaoViewModel(
    app: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(app) {
    private val imagens = ImageUtils(app)
    private val repositorio = PlantNetRepository(PlantNetRetrofit.api, imagens, BuildConfig.PLANTNET_API_KEY)
    private var foto: Uri?
        get() = savedState.get<Uri>("foto")
        set(value) { savedState["foto"] = value }
    private var captura: String?
        get() = savedState.get<String>("captura")
        set(value) { savedState["captura"] = value }
    private var capturaPendente: String?
        get() = savedState.get<String>("capturaPendente")
        set(value) { savedState["capturaPendente"] = value }

    private val _estado = MutableStateFlow(estadoDaFoto())
    val estado = _estado.asStateFlow()

    fun prepararCamera(): Uri? {
        if (_estado.value == IdentificacaoUiState.Carregando || capturaPendente != null) return null
        return try {
            val nome = imagens.criarCaptura()
            capturaPendente = nome
            imagens.uriCaptura(nome)
        } catch (_: IOException) {
            cameraIndisponivel()
            null
        } catch (_: IllegalArgumentException) {
            cameraIndisponivel()
            null
        }
    }

    fun receberCaptura(sucesso: Boolean) {
        val nome = capturaPendente ?: return
        capturaPendente = null
        if (sucesso) {
            trocarFoto(imagens.uriCaptura(nome), nome)
        } else {
            imagens.apagarCaptura(nome)
        }
    }

    fun cameraIndisponivel() {
        receberCaptura(false)
        _estado.value = IdentificacaoUiState.Erro(foto, "Não foi possível abrir a câmera. Use a galeria.")
    }

    fun galeriaIndisponivel() {
        _estado.value = IdentificacaoUiState.Erro(foto, "Não foi possível abrir a galeria. Use a câmera.")
    }

    fun selecionarFoto(uri: Uri?) {
        if (uri != null && _estado.value != IdentificacaoUiState.Carregando) trocarFoto(uri)
    }

    fun removerFoto() {
        if (_estado.value != IdentificacaoUiState.Carregando) trocarFoto(null)
    }

    fun identificar() {
        if (_estado.value == IdentificacaoUiState.Carregando) return
        val selecionada = foto ?: return
        // Publica o estado antes de iniciar a coroutine para bloquear toques duplicados.
        _estado.value = IdentificacaoUiState.Carregando
        viewModelScope.launch {
            _estado.value = when (val resultado = repositorio.identificar(selecionada)) {
                is IdentificacaoResultado.Encontradas -> IdentificacaoUiState.Sucesso(resultado.especies)
                is IdentificacaoResultado.Falha -> IdentificacaoUiState.Erro(selecionada, resultado.mensagem)
                IdentificacaoResultado.Nenhuma -> IdentificacaoUiState.SemResultados(selecionada)
            }
        }
    }

    private fun trocarFoto(uri: Uri?, arquivo: String? = null) {
        captura?.let(imagens::apagarCaptura)
        captura = arquivo
        foto = uri
        _estado.value = estadoDaFoto()
    }

    private fun estadoDaFoto(): IdentificacaoUiState =
        foto?.let { IdentificacaoUiState.FotoSelecionada(it) } ?: IdentificacaoUiState.Inicial

    override fun onCleared() {
        captura?.let(imagens::apagarCaptura)
        capturaPendente?.let(imagens::apagarCaptura)
        super.onCleared()
    }
}
