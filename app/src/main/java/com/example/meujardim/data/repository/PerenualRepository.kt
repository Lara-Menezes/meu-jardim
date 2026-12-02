package com.example.meujardim.data.repository

import android.util.Log
import com.example.meujardim.BuildConfig
import com.example.meujardim.data.model.EspecieParaCuidados
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.model.PerenualEspecie
import com.example.meujardim.data.remote.PerenualApi
import com.example.meujardim.data.remote.PerenualRetrofit
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.text.Normalizer
import kotlinx.coroutines.CancellationException
import retrofit2.Response


//* Reúne os estados da consulta de cuidados na Perenual.
//* [Carregando] indica que a consulta está em andamento.
//* [SemCorrespondencia] indica que a espécie não foi encontrada
//* ou que os detalhes retornados não têm orientações de cuidado.
//* [Sucesso] contém as orientações encontradas.
//* [Erro] informa a falha, se é possível tentar novamente
//* e se o acesso foi limitado pelo plano da Perenual.
internal sealed interface ConsultaCuidados {
    data object Carregando : ConsultaCuidados
    data object SemCorrespondencia : ConsultaCuidados
    data class Sucesso(val cuidados: PerenualCuidados) : ConsultaCuidados
    data class Erro(
        val mensagem: String,
        val podeTentarNovamente: Boolean = true,
        val restricaoPlano: Boolean = false
    ) : ConsultaCuidados
}

//* Busca espécies na Perenual e consulta suas orientações de
//cuidado.
//*
//* @param api Interface usada para fazer as chamadas à
//Perenual.
//* @param chave Chave usada para autenticar as requisições.
//* @param diagnostico Função que recebe as mensagens de
//diagnóstico.
//* Por padrão, registra no Logcat em builds de debug.
internal class PerenualRepository(
    private val api: PerenualApi = PerenualRetrofit.api,
    private val chave: String = BuildConfig.PERENUAL_API_KEY,
    private val diagnostico: (String) -> Unit = { mensagem ->
        if (BuildConfig.DEBUG) Log.d("BuscaPerenual", mensagem)
    }
) {
    suspend fun consultar(especie: EspecieParaCuidados): ConsultaCuidados {
        if (chave.isBlank()) return falha("chave ausente", "A consulta de cuidados está indisponível no momento.", false)
        val alvos = listOfNotNull(especie.nomeSemAutor, especie.nomeCompleto)
            .map(::normalizar).filter(String::isNotBlank).toSet()
        if (alvos.isEmpty()) return semCorrespondencia("identificação sem nome científico")

        val nomePrincipal = compactar(especie.nomeSemAutor).ifBlank { compactar(especie.nomeCompleto) }
        val especieSemSubdivisao = nomePrincipal.split(' ').size == 2
        return try {
            for (busca in montarBuscas(especie, nomePrincipal)) {
                var pagina = 1
                while (pagina <= busca.limitePaginas) {
                    registrar("buscando estratégia=${busca.estrategia} termo=${busca.termo} página=$pagina")
                    val resposta = api.buscar(chave, busca.termo, pagina)
                    registrar("estratégia=${busca.estrategia} termo=${busca.termo} página=$pagina HTTP=${resposta.code()}")
                    if (!resposta.isSuccessful) return tratarHttp(resposta, "listagem")
                    val lista = resposta.body() ?: return respostaInvalida("listagem sem corpo")
                    val candidatos = lista.data ?: return respostaInvalida("listagem sem campo data")
                    registrar("estratégia=${busca.estrategia} página=$pagina resultados=${candidatos.size}")
                    val candidata = candidatos.filterNotNull()
                        .filter { it.corresponde(alvos, especieSemSubdivisao) }
                        .maxByOrNull { if (it.nomesCientificos.orEmpty().firstOrNull()?.let(::normalizar) in alvos) 1 else 0 }
                    if (candidata != null) {
                        registrar("espécie selecionada=${candidata.nomesCientificos.orEmpty().firstOrNull()} id=${candidata.id}")
                        return consultarDetalhes(candidata)
                    }
                    if (pagina >= (lista.ultimaPagina ?: 1)) break
                    if (pagina == busca.limitePaginas) registrar("limite de páginas para estratégia=${busca.estrategia}")
                    pagina++
                }
            }
            semCorrespondencia("nenhuma correspondência científica nas páginas consultadas")
        } catch (erro: CancellationException) {
            throw erro
        } catch (_: EOFException) {
            respostaInvalida("corpo vazio ou truncado")
        } catch (_: MalformedJsonException) {
            respostaInvalida("JSON malformado")
        } catch (_: JsonParseException) {
            respostaInvalida("JSON incompatível com o modelo")
        } catch (_: IllegalStateException) {
            respostaInvalida("tipo inesperado na resposta")
        } catch (_: IOException) {
            falha("falha de transporte", "Não foi possível buscar os cuidados. Verifique sua conexão e tente novamente.")
        }
    }

    private suspend fun consultarDetalhes(especie: PerenualEspecie): ConsultaCuidados {
        val id = requireNotNull(especie.id)
        val resposta = api.consultar(id, chave)
        registrar("detalhes id=$id HTTP=${resposta.code()}")
        if (!resposta.isSuccessful) return tratarHttp(resposta, "detalhes")
        val cuidados = resposta.body() ?: return respostaInvalida("detalhes sem corpo")
        if (cuidados.id != null && cuidados.id != id) return respostaInvalida("ID diferente nos detalhes")

        val nomesLista = especie.nomesCientificos.orEmpty().filterNotNull().map(::normalizar).toSet()
        val nomesDetalhe = cuidados.nomesCientificos.orEmpty().filterNotNull().map(::normalizar).filter(String::isNotBlank)
        if (nomesDetalhe.isNotEmpty() && nomesDetalhe.none { it in nomesLista }) {
            return respostaInvalida("nome científico divergente nos detalhes")
        }
        return if (cuidados.temOrientacoes) ConsultaCuidados.Sucesso(cuidados)
        else semCorrespondencia("espécie encontrada, detalhes sem orientações")
    }

    private fun PerenualEspecie.corresponde(alvos: Set<String>, especieSemSubdivisao: Boolean): Boolean {
        if (id == null || id <= 0) return false
        if (especieSemSubdivisao && listOf(cultivar, subspecies, variety).any { !it.isNullOrBlank() }) return false
        // A Perenual pode trazer mais de um nome científico no mesmo registro.
        return nomesCientificos.orEmpty().filterNotNull().any { normalizar(it) in alvos }
    }

    private fun montarBuscas(especie: EspecieParaCuidados, nomePrincipal: String): List<Busca> {
        val termosVistos = mutableSetOf<String>()
        val genero = compactar(especie.genero)
        return buildList {
            fun incluir(termo: String, estrategia: String, limitePaginas: Int) {
                val limpo = compactar(termo)
                if (limpo.isNotBlank() && termosVistos.add(normalizar(limpo))) {
                    add(Busca(limpo, estrategia, limitePaginas))
                }
            }
            incluir(nomePrincipal, "científico", 2)
            // Reserva a busca mais ampla para o fim, mesmo se o gênero vier na lista de nomes comuns.
            especie.nomesPopulares.asSequence().map(::compactar)
                .filter { it.isNotBlank() && normalizar(it) != normalizar(genero) && normalizar(it) !in termosVistos }
                .distinctBy(::normalizar).take(3).forEach { incluir(it, "popular", 1) }
            especie.nomesPopularesEmIngles.asSequence().map(::compactar)
                .filter { it.isNotBlank() && normalizar(it) != normalizar(genero) && normalizar(it) !in termosVistos }
                .take(1).forEach { incluir(it, "popular em inglês", 1) }
            incluir(genero, "gênero", 2)
        }
    }

    private fun tratarHttp(resposta: Response<*>, etapa: String): ConsultaCuidados {
        val codigo = resposta.code()
        val mensagem = resposta.errorBody()?.use {
            // O corpo é usado só para classificar a falha e nunca vai para o Logcat.
            if (codigo in setOf(402, 403, 429)) {
                val fonte = it.source()
                fonte.request(4096)
                fonte.readUtf8(minOf(4096L, fonte.buffer.size))
            } else ""
        }.orEmpty()
        val motivo = "$etapa HTTP=$codigo"
        return when {
            codigo == 402 || (codigo in setOf(403, 429) && restricaoPlano.containsMatchIn(mensagem)) ->
                falha("$motivo restrição do plano", "O plano da Perenual não dá acesso a estes cuidados.", false)
                    .copy(restricaoPlano = true)
            codigo == 401 || codigo == 403 ->
                falha("$motivo acesso negado", "O acesso à consulta da Perenual foi negado.", false)
            codigo == 429 ->
                falha("$motivo limite de consultas", "As consultas de cuidados estão temporariamente limitadas. Tente mais tarde.")
            codigo == 404 ->
                falha("$motivo recurso indisponível", "A Perenual não disponibilizou o recurso de cuidados solicitado.")
            else -> falha(motivo, "Não foi possível buscar os cuidados agora. Tente novamente.")
        }
    }

    private fun registrar(mensagem: String) {
        diagnostico(if (chave.isBlank()) mensagem else mensagem.replace(chave, "[oculta]"))
    }

    private fun semCorrespondencia(motivo: String): ConsultaCuidados {
        registrar("cuidados indisponíveis: $motivo")
        return ConsultaCuidados.SemCorrespondencia
    }

    private fun respostaInvalida(motivo: String): ConsultaCuidados =
        falha(motivo, "Não foi possível carregar os cuidados. Tente novamente.")

    private fun falha(motivo: String, mensagem: String, repetir: Boolean = true): ConsultaCuidados.Erro {
        registrar("consulta interrompida: $motivo")
        return ConsultaCuidados.Erro(mensagem, repetir)
    }

    private data class Busca(val termo: String, val estrategia: String, val limitePaginas: Int)

    private companion object {
        val espacos = Regex("[\\s\\p{Z}]+")
        val diacriticos = Regex("\\p{M}+")
        val restricaoPlano = Regex("upgrade|premium|subscription|paid plan", RegexOption.IGNORE_CASE)

        fun compactar(nome: String?): String = nome.orEmpty().replace(espacos, " ").trim()

        fun normalizar(nome: String): String =
            Normalizer.normalize(compactar(nome), Normalizer.Form.NFD).replace(diacriticos, "").lowercase()
    }
}
