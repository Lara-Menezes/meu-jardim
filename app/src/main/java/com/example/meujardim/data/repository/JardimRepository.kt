package com.example.meujardim.data.repository

import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.data.model.comTextosDeCadastro
import com.example.meujardim.data.remote.JardimApi
import com.example.meujardim.data.remote.JardimRetrofit
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import retrofit2.Response

internal sealed interface ResultadoJardim<out T> {
    data class Sucesso<T>(val dados: T) : ResultadoJardim<T>
    data class Erro(val mensagem: String, val codigoHttp: Int? = null) : ResultadoJardim<Nothing>
}

internal class JardimRepository(private val api: JardimApi = JardimRetrofit.api) {
    suspend fun listarPlantas(): ResultadoJardim<List<PlantaJardim>> =
        executar(api::listarPlantas) { resposta ->
            val plantas = resposta.body() ?: return@executar null
            val validas = plantas.filterNotNull()
            validas.takeIf { it.size == plantas.size && it.all { planta -> !planta.id.isNullOrBlank() } }
        }

    suspend fun buscarPlantaPorId(id: String): ResultadoJardim<PlantaJardim> =
        executarComId(id, api::buscarPlantaPorId)

    suspend fun cadastrarPlanta(planta: DadosPlantaJardim): ResultadoJardim<PlantaJardim> =
        executar({ api.cadastrarPlanta(planta.comTextosDeCadastro()) }) { resposta ->
            resposta.body()?.takeIf { !it.id.isNullOrBlank() }
        }

    suspend fun atualizarPlanta(id: String, planta: DadosPlantaJardim): ResultadoJardim<PlantaJardim> =
        executarComId(id) { api.atualizarPlanta(it, planta) }

    suspend fun excluirPlanta(id: String): ResultadoJardim<Unit> =
        comIdValido(id) {
            executar({ api.excluirPlanta(id) }) { resposta ->
                Unit.takeIf { resposta.code() == 204 || resposta.body()?.id == id }
            }
        }

    private suspend fun executarComId(
        id: String,
        requisicao: suspend (String) -> Response<PlantaJardim>
    ): ResultadoJardim<PlantaJardim> = comIdValido(id) {
        executar({ requisicao(id) }) { resposta -> resposta.body()?.takeIf { it.id == id } }
    }

    private suspend fun <T> comIdValido(
        id: String,
        operacao: suspend () -> ResultadoJardim<T>
    ): ResultadoJardim<T> {
        if (id.isBlank()) return ResultadoJardim.Erro("O identificador da planta está vazio.")
        return operacao()
    }

    private suspend fun <Corpo, Dados> executar(
        requisicao: suspend () -> Response<Corpo>,
        extrairDados: (Response<Corpo>) -> Dados?
    ): ResultadoJardim<Dados> {
        return try {
            val resposta = requisicao()
            if (!resposta.isSuccessful) {
                resposta.errorBody()?.close()
                return erroHttp(resposta.code())
            }

            val dados = extrairDados(resposta) ?: return respostaInvalida()
            ResultadoJardim.Sucesso(dados)
        } catch (erro: CancellationException) {
            throw erro
        } catch (_: EOFException) {
            respostaInvalida()
        } catch (_: MalformedJsonException) {
            respostaInvalida()
        } catch (_: JsonParseException) {
            respostaInvalida()
        } catch (_: IllegalStateException) {
            respostaInvalida()
        } catch (_: InterruptedIOException) {
            ResultadoJardim.Erro("A operação no jardim demorou demais. Tente novamente.")
        } catch (_: IOException) {
            ResultadoJardim.Erro("Não foi possível acessar o jardim. Verifique sua conexão e tente novamente.")
        }
    }

    private fun erroHttp(codigo: Int): ResultadoJardim.Erro {
        val mensagem = when (codigo) {
            400, 422 -> "Os dados da planta não foram aceitos."
            404 -> "Não foi possível encontrar a planta ou o recurso do jardim."
            429 -> "O limite de consultas ao jardim foi atingido. Tente mais tarde."
            else -> "Não foi possível concluir a operação no jardim (HTTP $codigo)."
        }
        return ResultadoJardim.Erro(mensagem, codigo)
    }

    private fun respostaInvalida() =
        ResultadoJardim.Erro("O servidor enviou uma resposta inválida para o jardim.")
}
