package com.example.meujardim.data.repository

import com.example.meujardim.data.model.EspecieParaCuidados
import com.example.meujardim.data.model.PlantNetResult
import com.example.meujardim.data.model.Species
import com.example.meujardim.data.model.Taxon
import com.example.meujardim.data.model.especieIdentificada
import com.example.meujardim.data.remote.PerenualApi
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PerenualRepositoryTest {
    private val chave = "chave-exclusiva-de-teste"
    private val logs = mutableListOf<String>()
    private val consultas = mutableListOf<Pair<String, Int>>()
    private val detalhes = mutableListOf<String>()
    private val girassol = EspecieParaCuidados("Helianthus annuus", "Helianthus annuus L.",
        nomesPopulares = listOf("Girassol"), genero = "Helianthus")

    @Test
    fun `usa nome sem autor e prefere correspondencia primaria a sinonimo na mesma pagina`() = runBlocking {
        val repositorio = simular(buscar = { _, _ ->
            200 to """{"data":[
                {"id":10,"scientific_name":["Helianthus tuberosus"]},
                {"id":11,"scientific_name":["Helianthus macrocarpus","Helianthus annuus"]},
                {"id":4347,"scientific_name":["helianthus   ANNUUS"]}
            ]}"""
        })

        assertTrue(repositorio.consultar(girassol) is ConsultaCuidados.Sucesso)
        assertEquals(listOf("Helianthus annuus" to 1), consultas)
        assertEquals(listOf("4347"), detalhes)
        assertTrue(logs.any { it.contains("resultado") && it.contains("3") })
    }

    @Test
    fun `mantem nomes populares da identificacao e usa fallback sem repetir termos`() = runBlocking {
        val identificacao = PlantNetResult(
            0.9,
            Species("Helianthus annuus L.", "Helianthus annuus",
                listOf("  Girassol  ", "GIRASSÓL", "Helianthus", "flor-do-sol"),
                Taxon("Helianthus", "Helianthus"), null),
            null
        ).especieIdentificada()
        val repositorio = simular(buscar = { termo, _ ->
            if (termo == "flor-do-sol") 200 to """{"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}"""
            else 200 to """{"data":[]}"""
        })

        assertEquals("Girassol", identificacao.dados.nomePopular?.trim())
        assertEquals(4, identificacao.consulta.nomesPopulares.size)
        assertTrue(repositorio.consultar(identificacao.consulta) is ConsultaCuidados.Sucesso)
        assertEquals(listOf("Helianthus annuus", "Girassol", "flor-do-sol"), consultas.map { it.first })
        assertEquals(listOf("4347"), detalhes)
    }

    @Test
    fun `usa nome em ingles fornecido antes do genero e aceita sinonimo cientifico`() = runBlocking {
        val repositorio = simular(
            buscar = { termo, _ ->
                if (termo == "common sunflower") {
                    200 to """{"data":[{"id":4347,"scientific_name":["Helianthus macrocarpus","Helianthus annuus"]}]}"""
                } else 200 to """{"data":[]}"""
            },
            consultar = { 200 to """{"id":4347,"scientific_name":["Helianthus macrocarpus"],"watering":"Average"}""" }
        )

        val resultado = repositorio.consultar(girassol.copy(nomesPopularesEmIngles = listOf("common sunflower")))
        assertTrue(resultado is ConsultaCuidados.Sucesso)
        assertEquals(listOf("Helianthus annuus", "Girassol", "common sunflower"), consultas.map { it.first })
    }

    @Test
    fun `pagina busca ampla e rejeita especie vizinha e cultivar`() = runBlocking {
        val repositorio = simular(buscar = { termo, pagina ->
            when {
                termo != "Helianthus" -> 200 to """{"data":[]}"""
                pagina == 1 -> 200 to """{"last_page":4,"data":[
                    {"id":19,"scientific_name":["Helianthus petiolaris"]},
                    {"id":20,"scientific_name":["Helianthus annuus"],"cultivar":"Teddy Bear"}
                ]}"""
                else -> 200 to """{"last_page":4,"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}"""
            }
        })

        assertTrue(repositorio.consultar(girassol) is ConsultaCuidados.Sucesso)
        assertEquals(listOf("Helianthus annuus" to 1, "Girassol" to 1, "Helianthus" to 1, "Helianthus" to 2), consultas)
        assertEquals(listOf("4347"), detalhes)
    }

    @Test
    fun `limita paginas e nao abre detalhes de outra especie com nome popular parecido`() = runBlocking {
        val repositorio = simular(buscar = { _, _ ->
            200 to """{"last_page":99,"data":[{"id":19,"scientific_name":["Helianthus petiolaris"]}]}"""
        })

        assertEquals(ConsultaCuidados.SemCorrespondencia, repositorio.consultar(girassol))
        assertEquals(listOf("Helianthus annuus" to 1, "Helianthus annuus" to 2,
            "Girassol" to 1, "Helianthus" to 1, "Helianthus" to 2), consultas)
        assertTrue(detalhes.isEmpty())
        assertTrue(logs.any { it.contains("nenhuma correspondência científica") })
    }

    @Test
    fun `distingue restricao de plano de cota sem registrar corpo ou chave`() = runBlocking {
        val premium = simular(
            buscar = { _, _ -> 200 to """{"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}""" },
            consultar = { 429 to """{"message":"Upgrade to a premium subscription. $chave"}""" }
        ).consultar(girassol) as ConsultaCuidados.Erro
        assertFalse(premium.podeTentarNovamente)
        assertTrue(premium.mensagem.contains("plano"))
        assertTrue(logs.any { it.contains("HTTP=429") && it.contains("restrição") })

        val cota = simular(buscar = { _, _ -> 429 to """{"message":"Too Many Requests"}""" })
            .consultar(girassol) as ConsultaCuidados.Erro
        assertTrue(cota.podeTentarNovamente)
        assertTrue(cota.mensagem.contains("limitadas"))
        assertTrue(logs.none { it.contains(chave) || it.contains("Upgrade") })
    }

    @Test
    fun `trata acesso negado e recurso ausente como falhas HTTP`() = runBlocking {
        val acesso = simular(buscar = { _, _ -> 403 to "{}" }).consultar(girassol) as ConsultaCuidados.Erro
        assertFalse(acesso.podeTentarNovamente)
        assertEquals(1, consultas.size)

        val ausente = simular(
            buscar = { _, _ -> 200 to """{"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}""" },
            consultar = { 404 to "{}" }
        ).consultar(girassol) as ConsultaCuidados.Erro
        assertTrue(ausente.mensagem.contains("não disponibilizou"))
        assertEquals(listOf("4347"), detalhes)
    }

    @Test
    fun `distingue resposta incompleta de uma especie valida sem cuidados`() = runBlocking {
        val incompleta = simular(buscar = { _, _ -> 200 to "{}" }).consultar(girassol)
        assertTrue(incompleta is ConsultaCuidados.Erro)

        val semCuidados = simular(
            buscar = { _, _ -> 200 to """{"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}""" },
            consultar = { 200 to """{"id":4347,"sunlight":[],"soil":[]}""" }
        ).consultar(girassol)
        assertEquals(ConsultaCuidados.SemCorrespondencia, semCuidados)
    }

    @Test
    fun `rejeita detalhes de outra especie mesmo com ID igual`() = runBlocking {
        val resultado = simular(
            buscar = { _, _ -> 200 to """{"data":[{"id":4347,"scientific_name":["Helianthus annuus"]}]}""" },
            consultar = { 200 to """{"id":4347,"scientific_name":["Helianthus petiolaris"],"watering":"Average"}""" }
        ).consultar(girassol)
        assertTrue(resultado is ConsultaCuidados.Erro)
    }

    private fun simular(
        buscar: (String, Int) -> Pair<Int, String>,
        consultar: (String) -> Pair<Int, String> = {
            200 to """{"id":$it,"watering":"Average","sunlight":["full sun"],"soil":["well-drained"]}"""
        }
    ): PerenualRepository {
        val cliente = OkHttpClient.Builder().addInterceptor { cadeia ->
            val pedido = cadeia.request()
            assertEquals(chave, pedido.url.queryParameter("key"))
            val (codigo, json) = when {
                pedido.url.encodedPath == "/api/v2/species-list" -> {
                    val termo = requireNotNull(pedido.url.queryParameter("q"))
                    val pagina = requireNotNull(pedido.url.queryParameter("page")).toInt()
                    consultas += termo to pagina
                    buscar(termo, pagina)
                }
                pedido.url.encodedPath.startsWith("/api/v2/species/details/") -> {
                    val id = pedido.url.pathSegments.last()
                    detalhes += id
                    consultar(id)
                }
                else -> error("Rota inesperada: ${pedido.url.encodedPath}")
            }
            resposta(pedido, codigo, json)
        }.build()
        val api = Retrofit.Builder().baseUrl("https://example.test/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(PerenualApi::class.java)
        return PerenualRepository(api, chave) { logs.add(it) }
    }

    private fun resposta(pedido: Request, codigo: Int, json: String): Response = Response.Builder()
        .request(pedido).protocol(Protocol.HTTP_1_1).code(codigo).message("Simulado")
        .body(json.toResponseBody("application/json".toMediaType())).build()
}
