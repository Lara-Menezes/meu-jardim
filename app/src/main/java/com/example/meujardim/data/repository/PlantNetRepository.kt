package com.example.meujardim.data.repository

import android.net.Uri
import com.example.meujardim.data.model.PlantNetResult
import com.example.meujardim.data.remote.PlantNetApi
import com.example.meujardim.utils.FotoInvalida
import com.example.meujardim.utils.FotoMuitoGrande
import com.example.meujardim.utils.ImageUtils
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

sealed interface IdentificacaoResultado {
    data class Encontradas(val especies: List<PlantNetResult>) : IdentificacaoResultado
    data object Nenhuma : IdentificacaoResultado
    data class Falha(val mensagem: String) : IdentificacaoResultado
}

class PlantNetRepository(
    private val api: PlantNetApi,
    private val imagens: ImageUtils,
    private val apiKey: String
) {
    suspend fun identificar(uri: Uri): IdentificacaoResultado = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext falha("A identificação por foto está indisponível no momento.")
        try {
            imagens.comFotoMultipart(uri) { foto ->
                val orgao = "auto".toRequestBody("text/plain".toMediaType())
                val resposta = api.identificar(apiKey, foto, orgao)
                if (!resposta.isSuccessful) {
                    resposta.errorBody()?.close()
                    return@comFotoMultipart when (resposta.code()) {
                        400, 415, 422 -> falha("Não conseguimos analisar essa foto. Escolha outra imagem.")
                        401, 403 -> falha("A identificação por foto está indisponível no momento.")
                        404 -> IdentificacaoResultado.Nenhuma
                        413 -> falha("A imagem é grande demais. Escolha uma foto menor.")
                        429 -> falha("As identificações estão temporariamente limitadas. Tente mais tarde.")
                        else -> falha("Não foi possível identificar a planta agora. Tente novamente.")
                    }
                }
                val corpo = resposta.body()
                    ?: return@comFotoMultipart falha("Não foi possível carregar o resultado. Tente novamente.")
                val especies = corpo.melhoresResultados()
                if (especies.isEmpty()) IdentificacaoResultado.Nenhuma
                else IdentificacaoResultado.Encontradas(especies)
            }
        } catch (_: FotoInvalida) {
            falha("Não foi possível ler a foto. Escolha outra imagem.")
        } catch (_: SecurityException) {
            falha("O acesso à foto expirou. Selecione a imagem novamente.")
        } catch (_: FotoMuitoGrande) {
            falha("A imagem é grande demais. Escolha uma foto de até 50 MB.")
        } catch (_: UnknownHostException) {
            falha("Não foi possível conectar. Verifique sua internet e tente novamente.")
        } catch (_: ConnectException) {
            falha("Não foi possível conectar. Verifique sua conexão e tente novamente.")
        } catch (_: InterruptedIOException) {
            falha("A identificação demorou demais. Tente novamente.")
        } catch (_: EOFException) {
            falha("Não foi possível carregar o resultado. Tente novamente.")
        } catch (_: MalformedJsonException) {
            respostaInvalida()
        } catch (_: JsonParseException) {
            respostaInvalida()
        } catch (erro: IllegalStateException) {
            if (erro is kotlinx.coroutines.CancellationException) throw erro
            respostaInvalida()
        } catch (_: IOException) {
            falha("Não foi possível concluir a identificação. Verifique a conexão e tente novamente.")
        }
    }

    private fun falha(mensagem: String) = IdentificacaoResultado.Falha(mensagem)

    private fun respostaInvalida() = falha("Não foi possível carregar o resultado. Tente novamente.")
}
