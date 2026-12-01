package com.example.meujardim.data.repository

import android.content.Context
import com.example.meujardim.BuildConfig
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.remote.PerenualRetrofit
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

internal sealed interface ConsultaCuidados {
    data object Carregando : ConsultaCuidados
    data object SemCorrespondencia : ConsultaCuidados
    data class Sucesso(val cuidados: PerenualCuidados) : ConsultaCuidados
    data class Erro(val mensagem: String, val podeTentarNovamente: Boolean = true) : ConsultaCuidados
}

internal object PerenualRepository {
    private const val VALIDADE_AUSENCIA_MS = 7 * 24 * 60 * 60 * 1000L

    fun semCuidadosConhecidos(contexto: Context, nomeCientifico: String): Boolean =
        preferencias(contexto).getLong(chaveEspecie(nomeCientifico), 0L) > System.currentTimeMillis()

    suspend fun consultar(contexto: Context, nomeCientifico: String): ConsultaCuidados {
        if (semCuidadosConhecidos(contexto, nomeCientifico)) return ConsultaCuidados.SemCorrespondencia
        val chave = BuildConfig.PERENUAL_API_KEY
        if (chave.isBlank()) {
            return ConsultaCuidados.Erro("A consulta de cuidados está indisponível no momento.", false)
        }

        return try {
            val api = PerenualRetrofit.api
            val nome = normalizar(nomeCientifico)
            val lista = api.buscar(chave, nome).corpo() ?: return respostaInvalida()
            val resultado = lista.data?.filterNotNull() ?: return respostaInvalida()
            val id = resultado.firstNotNullOfOrNull { especie ->
                especie.id?.takeIf { id ->
                    id > 0 && especie.nomesCientificos.orEmpty().any {
                        it != null && normalizar(it).equals(nome, ignoreCase = true)
                    }
                }
            } ?: return registrarAusencia(contexto, nome)

            val detalhes = api.consultar(id, chave)
            if (detalhes.code() == 404) {
                detalhes.errorBody()?.close()
                return registrarAusencia(contexto, nome)
            }
            if (detalhes.code() == 429 &&
                detalhes.headers()["X-RateLimit-Remaining"]?.toIntOrNull()?.let { it > 0 } == true
            ) {
                val mensagem = detalhes.errorBody()?.use { it.string() }.orEmpty()
                if (Regex("upgrade|premium|subscription", RegexOption.IGNORE_CASE).containsMatchIn(mensagem)) {
                    return registrarAusencia(contexto, nome)
                }
                return limiteTemporario()
            }
            val cuidados = detalhes.corpo() ?: return respostaInvalida()
            if (cuidados.temOrientacoes) ConsultaCuidados.Sucesso(cuidados)
            else registrarAusencia(contexto, nome)
        } catch (erro: HttpException) {
            erro.response()?.errorBody()?.close()
            when (erro.code()) {
                401, 403 -> ConsultaCuidados.Erro("As orientações de cuidado estão indisponíveis no momento.", false)
                404 -> ConsultaCuidados.SemCorrespondencia
                429 -> limiteTemporario()
                else -> ConsultaCuidados.Erro("Não foi possível buscar os cuidados agora. Tente novamente.")
            }
        } catch (_: IOException) {
            ConsultaCuidados.Erro("Não foi possível buscar os cuidados. Verifique sua conexão e tente novamente.")
        } catch (_: JsonParseException) {
            respostaInvalida()
        } catch (erro: IllegalStateException) {
            if (erro is CancellationException) throw erro
            respostaInvalida()
        }
    }

    private fun registrarAusencia(contexto: Context, nome: String): ConsultaCuidados {
        preferencias(contexto).edit()
            .putLong(chaveEspecie(nome), System.currentTimeMillis() + VALIDADE_AUSENCIA_MS)
            .apply()
        return ConsultaCuidados.SemCorrespondencia
    }

    private fun preferencias(contexto: Context) =
        contexto.getSharedPreferences("perenual_sem_cuidados", Context.MODE_PRIVATE)

    private fun chaveEspecie(nome: String) = normalizar(nome).lowercase()

    private fun <T> Response<T>.corpo(): T? {
        if (!isSuccessful) throw HttpException(this)
        return body()
    }

    private fun normalizar(nome: String) = nome.trim().replace(Regex("\\s+"), " ")

    private fun limiteTemporario() =
        ConsultaCuidados.Erro("As consultas de cuidados estão temporariamente limitadas. Tente mais tarde.")

    private fun respostaInvalida() = ConsultaCuidados.Erro("Não foi possível carregar os cuidados. Tente novamente.")
}
