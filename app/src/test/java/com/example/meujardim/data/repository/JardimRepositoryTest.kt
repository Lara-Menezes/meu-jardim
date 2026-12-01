package com.example.meujardim.data.repository

import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.data.remote.JardimApi
import com.example.meujardim.data.remote.JardimRetrofit
import com.google.gson.JsonParser
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class JardimRepositoryTest {
    @Test
    fun `lista plantas e aceita campos opcionais ausentes ou nulos`() = runBlocking {
        val (repositorio, chamadas) = simular(200, """[{"id":"2","nomePopular":"Lírio","familia":null}]""")

        val resultado = repositorio.listarPlantas()
        assertEquals(ResultadoJardim.Sucesso(listOf(PlantaJardim(id = "2", nomePopular = "Lírio"))), resultado)
        conferirRota(chamadas.single(), "GET", "/api/v1/plantas")
        assertEquals(ResultadoJardim.Sucesso(emptyList<PlantaJardim>()), simular(200, "[]").first.listarPlantas())
    }

    @Test
    fun `busca uma planta pelo id fornecido`() = runBlocking {
        val (repositorio, chamadas) = simular(200, """{"id":"2","posicaoJardim":4}""")

        assertEquals(ResultadoJardim.Sucesso(PlantaJardim(id = "2", posicaoJardim = 4)), repositorio.buscarPlantaPorId("2"))
        conferirRota(chamadas.single(), "GET", "/api/v1/plantas/2")
    }

    @Test
    fun `cadastra com os campos do schema e usa o id retornado pelo servidor`() = runBlocking {
        val (repositorio, chamadas) = simular(201, """{"id":"17","apelido":"Monstera da sala"}""")

        val resultado = repositorio.cadastrarPlanta(dados)
        assertEquals(ResultadoJardim.Sucesso(PlantaJardim(id = "17", apelido = dados.apelido)), resultado)
        val requisicao = chamadas.single()
        conferirRota(requisicao, "POST", "/api/v1/plantas")
        val json = lerJson(requisicao)
        assertEquals(setOf(
            "nomePopular", "nomeCientifico", "nomeCientificoSemAutor", "genero", "familia",
            "urlImagem", "autorImagem", "licencaImagem", "rega", "iluminacao",
            "solo", "manutencao", "nivelDeCuidado", "apelido", "localizacao",
            "observacoes", "posicaoJardim", "dataCadastro", "dataUltimaRega"
        ), json.keySet())
        assertEquals(dados.iluminacao, json.get("iluminacao").asString)
        assertEquals(dados.solo, json.get("solo").asString)
        assertTrue(json.getAsJsonPrimitive("posicaoJardim").isNumber)
    }

    @Test
    fun `envia textos opcionais vazios no JSON do cadastro`() = runBlocking {
        val (repositorio, chamadas) = simular(201, """{"id":"21","nomeCientifico":"Aloe vera"}""")
        repositorio.cadastrarPlanta(DadosPlantaJardim(nomeCientifico = "Aloe vera", posicaoJardim = -1))

        val json = lerJson(chamadas.single())
        assertEquals("Aloe vera", json.get("nomeCientifico").asString)
        assertEquals(-1, json.get("posicaoJardim").asInt)
        assertFalse(json.has("id"))
        val opcionais = setOf(
            "nomePopular", "nomeCientificoSemAutor", "genero", "familia", "urlImagem", "autorImagem",
            "licencaImagem", "rega", "iluminacao", "solo", "manutencao", "nivelDeCuidado", "apelido",
            "localizacao", "observacoes", "dataCadastro", "dataUltimaRega"
        )
        assertEquals(opcionais + setOf("nomeCientifico", "posicaoJardim"), json.keySet())
        opcionais.forEach { campo ->
            assertTrue(campo, json.getAsJsonPrimitive(campo).isString)
            assertEquals(campo, "", json.get(campo).asString)
        }
    }

    @Test
    fun `atualiza a planta e envia o id somente no caminho`() = runBlocking {
        val (repositorio, chamadas) = simular(200, """{"id":"2","apelido":"Novo apelido"}""")

        val resultado = repositorio.atualizarPlanta(
            "2", DadosPlantaJardim(apelido = "Novo apelido", localizacao = "", observacoes = "Vaso novo")
        )
        assertEquals(ResultadoJardim.Sucesso(PlantaJardim(id = "2", apelido = "Novo apelido")), resultado)
        val requisicao = chamadas.single()
        conferirRota(requisicao, "PUT", "/api/v1/plantas/2")
        val json = lerJson(requisicao)
        assertEquals(setOf("apelido", "localizacao", "observacoes"), json.keySet())
        assertEquals("Novo apelido", json.get("apelido").asString)
        assertEquals("", json.get("localizacao").asString)
        assertEquals("Vaso novo", json.get("observacoes").asString)
    }

    @Test
    fun `posicionamento modifica somente a posicao no JSON do PUT`() = runBlocking {
        val (repositorio, chamadas) = simular(200, """{"id":"2","posicaoJardim":3,"nomeCientifico":"Aloe vera"}""")
        val resultado = repositorio.atualizarPlanta("2", DadosPlantaJardim(posicaoJardim = 3))
        assertEquals(ResultadoJardim.Sucesso(PlantaJardim(id = "2", posicaoJardim = 3, nomeCientifico = "Aloe vera")), resultado)
        val requisicao = chamadas.single()
        conferirRota(requisicao, "PUT", "/api/v1/plantas/2")
        val json = lerJson(requisicao)
        assertEquals(setOf("posicaoJardim"), json.keySet())
        assertEquals(3, json.get("posicaoJardim").asInt)
    }

    @Test
    fun `exclui a planta com retorno em objeto ou sem conteudo`() = runBlocking {
        val (repositorio, chamadas) = simular(200, """{"id":"2"}""")
        assertEquals(ResultadoJardim.Sucesso(Unit), repositorio.excluirPlanta("2"))
        conferirRota(chamadas.single(), "DELETE", "/api/v1/plantas/2")
        assertEquals(ResultadoJardim.Sucesso(Unit), simular(204, "").first.excluirPlanta("2"))
    }

    @Test
    fun `preserva o codigo HTTP e trata falhas de rede`() = runBlocking {
        val ausencia = simular(404, """{"mensagem":"Registro ausente"}""").first.buscarPlantaPorId("2")
        assertEquals(404, (ausencia as ResultadoJardim.Erro).codigoHttp)
        val limite = simular(429, "").first.listarPlantas()
        assertEquals(429, (limite as ResultadoJardim.Erro).codigoHttp)

        val semRede = simularFalha(UnknownHostException()).listarPlantas() as ResultadoJardim.Erro
        assertNull(semRede.codigoHttp)
        assertTrue(semRede.mensagem.contains("conexão"))
        val timeout = simularFalha(SocketTimeoutException()).listarPlantas() as ResultadoJardim.Erro
        assertTrue(timeout.mensagem.contains("demorou demais"))
    }

    @Test
    fun `rejeita respostas inesperadas e id vazio`() = runBlocking {
        assertTrue(simular(200, "{}").first.listarPlantas() is ResultadoJardim.Erro)
        assertTrue(simular(200, "[null]").first.listarPlantas() is ResultadoJardim.Erro)
        assertTrue(simular(200, "").first.buscarPlantaPorId("2") is ResultadoJardim.Erro)
        assertTrue(simular(201, """{"apelido":"Sem id"}""").first.cadastrarPlanta(dados) is ResultadoJardim.Erro)
        assertTrue(simular(200, """{"id":"3"}""").first.atualizarPlanta("2", dados) is ResultadoJardim.Erro)

        val (repositorio, chamadas) = simular(200, """{"id":"2"}""")
        assertTrue(repositorio.excluirPlanta(" ") is ResultadoJardim.Erro)
        assertTrue(chamadas.isEmpty())
    }

    private fun simular(codigo: Int, json: String): Pair<JardimRepository, List<Request>> {
        val chamadas = mutableListOf<Request>()
        val repositorio = criarRepositorio { requisicao ->
            chamadas.add(requisicao)
            Response.Builder()
                .request(requisicao)
                .protocol(Protocol.HTTP_1_1)
                .code(codigo)
                .message("Simulado")
                .body(json.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return repositorio to chamadas
    }

    private fun simularFalha(erro: java.io.IOException) = criarRepositorio { throw erro }

    private fun criarRepositorio(responder: (Request) -> Response): JardimRepository {
        val cliente = OkHttpClient.Builder()
            .addInterceptor { responder(it.request()) }
            .build()
        val api = Retrofit.Builder()
            .baseUrl(JardimRetrofit.URL_BASE)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JardimApi::class.java)
        return JardimRepository(api)
    }

    private fun conferirRota(requisicao: Request, metodo: String, caminho: String) {
        assertEquals(metodo, requisicao.method)
        assertEquals(caminho, requisicao.url.encodedPath)
        assertNull(requisicao.url.query)
    }

    private fun lerJson(requisicao: Request) = Buffer().let { buffer ->
        requireNotNull(requisicao.body).writeTo(buffer)
        JsonParser.parseString(buffer.readUtf8()).asJsonObject
    }

    private val dados = DadosPlantaJardim(
        nomePopular = "Costela-de-adão",
        nomeCientifico = "Monstera deliciosa Liebm.",
        nomeCientificoSemAutor = "Monstera deliciosa",
        genero = "Monstera",
        familia = "Araceae",
        urlImagem = "https://example.org/foto.jpg",
        autorImagem = "Fotógrafa",
        licencaImagem = "CC BY-SA",
        rega = "Moderada",
        iluminacao = "Meia-sombra, luz indireta",
        solo = "Bem drenado, rico em matéria orgânica",
        manutencao = "Baixa",
        nivelDeCuidado = "Fácil",
        apelido = "Monstera da sala",
        localizacao = "Sala",
        observacoes = "Vaso grande",
        posicaoJardim = 2,
        dataCadastro = "2026-12-01",
        dataUltimaRega = "2026-12-04"
    )
}
