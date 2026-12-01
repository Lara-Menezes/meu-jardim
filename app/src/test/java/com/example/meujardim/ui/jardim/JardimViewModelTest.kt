package com.example.meujardim.ui.jardim

import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.data.remote.JardimApi
import com.example.meujardim.data.repository.JardimRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class JardimViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val api = JardimApiSimulada()
    private val relogio = Clock.fixed(Instant.parse("2026-12-01T13:45:00Z"), ZoneOffset.UTC)
    private val especie = DadosPlantaJardim(nomeCientifico = "Monstera deliciosa")

    @Before
    fun configurarMain() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restaurarMain() {
        Dispatchers.resetMain()
    }

    @Test
    fun `consulta o jardim vazio e atualiza ao acessar novamente`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        vm.atualizarLista()
        assertEquals(ListaJardimUiState.Carregando, vm.estado.value.lista)
        advanceUntilIdle()
        assertEquals(ListaJardimUiState.Vazio, vm.estado.value.lista)

        api.plantas += PlantaJardim(id = "1", nomeCientifico = especie.nomeCientifico)
        vm.atualizarLista()
        advanceUntilIdle()
        assertEquals(ListaJardimUiState.Plantas(api.plantas.toList()), vm.estado.value.lista)
        assertEquals(2, api.consultas)
    }

    @Test
    fun `bloqueia confirmacao duplicada e permite outro exemplar apos sucesso`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        val liberar = CompletableDeferred<Unit>()
        api.liberarCadastro = liberar

        vm.cadastrar(especie, null, "Primeiro", "Sala", "")
        vm.cadastrar(especie, null, "Duplicado", "", "")
        runCurrent()
        assertEquals(CadastroJardimUiState.Cadastrando, vm.estado.value.cadastro)
        assertEquals(1, api.envios.size)

        liberar.complete(Unit)
        advanceUntilIdle()
        assertEquals(CadastroJardimUiState.Sucesso, vm.estado.value.cadastro)
        assertEquals(ListaJardimUiState.Plantas(api.plantas.toList()), vm.estado.value.lista)
        assertEquals("2026-12-01T13:45:00Z", api.envios.single().dataCadastro)

        vm.limparCadastro()
        vm.cadastrar(especie, null, "Segundo", "Varanda", "")
        advanceUntilIdle()
        assertEquals(listOf("Primeiro", "Segundo"), api.plantas.map { it.apelido })
        assertEquals(2, api.consultas)
    }

    @Test
    fun `permite reenviar os dados apos erro de cadastro`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        api.falharCadastro = true

        vm.cadastrar(especie, null, "Minha planta", "Sala", "Vaso novo")
        advanceUntilIdle()
        assertTrue(vm.estado.value.cadastro is CadastroJardimUiState.Erro)
        assertEquals(0, api.consultas)

        api.falharCadastro = false
        vm.cadastrar(especie, null, "Minha planta", "Sala", "Vaso novo")
        advanceUntilIdle()
        assertEquals(api.envios[0], api.envios[1])
        assertEquals(CadastroJardimUiState.Sucesso, vm.estado.value.cadastro)
        assertEquals(1, api.consultas)
    }

    @Test
    fun `mantem sucesso do cadastro quando a atualizacao da lista falha`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        api.falharLista = true
        vm.cadastrar(especie, null, "", "", "")
        advanceUntilIdle()

        assertEquals(CadastroJardimUiState.Sucesso, vm.estado.value.cadastro)
        assertTrue(vm.estado.value.lista is ListaJardimUiState.Erro)

        api.falharLista = false
        vm.atualizarLista()
        advanceUntilIdle()
        assertEquals(ListaJardimUiState.Plantas(api.plantas.toList()), vm.estado.value.lista)
    }

    @Test
    fun `consulta detalhes por id uma vez e permite repetir apos erro`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        vm.abrirDetalhes("2")
        assertEquals(DetalheJardimUiState.Carregando("2"), vm.estado.value.detalhe)
        vm.abrirDetalhes("2")
        advanceUntilIdle()
        assertTrue(vm.estado.value.detalhe is DetalheJardimUiState.Erro)
        assertEquals(listOf("2"), api.idsConsultados)

        api.plantas += plantaCadastrada
        vm.abrirDetalhes("2", recarregar = true)
        advanceUntilIdle()
        assertEquals(DetalheJardimUiState.Planta("2", plantaCadastrada), vm.estado.value.detalhe)
        vm.abrirDetalhes("2")
        advanceUntilIdle()
        assertEquals(listOf("2", "2"), api.idsConsultados)
    }

    @Test
    fun `edita somente dados pessoais e atualiza detalhes e listagem`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        api.plantas += plantaCadastrada
        vm.abrirDetalhes("2")
        advanceUntilIdle()

        vm.editarPlanta("2", "  Aloe da sala ", " ", " Vaso novo ")
        assertEquals(OperacaoPlantaUiState.Salvando, (vm.estado.value.detalhe as DetalheJardimUiState.Planta).operacao)
        vm.editarPlanta("2", "Duplicada", "", "")
        advanceUntilIdle()

        assertEquals(DadosPlantaJardim(apelido = "Aloe da sala", localizacao = "", observacoes = "Vaso novo"),
            api.edicoes.single())
        val editada = plantaCadastrada.copy(apelido = "Aloe da sala", localizacao = "", observacoes = "Vaso novo")
        assertEquals(DetalheJardimUiState.Planta("2", editada, OperacaoPlantaUiState.Editada), vm.estado.value.detalhe)
        assertEquals(ListaJardimUiState.Plantas(listOf(editada)), vm.estado.value.lista)
        assertEquals(1, api.consultas)
    }

    @Test
    fun `mantem os dados se a edicao falhar e permite tentar novamente`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        api.plantas += plantaCadastrada
        api.falharAlteracao = true
        vm.abrirDetalhes("2")
        advanceUntilIdle()

        vm.editarPlanta("2", "Novo", "", "")
        advanceUntilIdle()
        val detalhe = vm.estado.value.detalhe as DetalheJardimUiState.Planta
        assertTrue(detalhe.operacao is OperacaoPlantaUiState.Erro)
        assertEquals(plantaCadastrada, detalhe.dados)
        assertEquals(0, api.consultas)

        api.falharAlteracao = false
        vm.editarPlanta("2", "Novo", "", "")
        advanceUntilIdle()
        assertEquals(OperacaoPlantaUiState.Editada, (vm.estado.value.detalhe as DetalheJardimUiState.Planta).operacao)
    }

    @Test
    fun `mantem a planta se a exclusao falhar e retira da lista apos sucesso`() = runTest(dispatcher) {
        val vm = JardimViewModel(JardimRepository(api), relogio)
        api.plantas += plantaCadastrada
        vm.abrirDetalhes("2")
        vm.atualizarLista()
        advanceUntilIdle()

        api.falharAlteracao = true
        vm.excluirPlanta("2")
        assertEquals(OperacaoPlantaUiState.Excluindo, (vm.estado.value.detalhe as DetalheJardimUiState.Planta).operacao)
        vm.excluirPlanta("2")
        advanceUntilIdle()
        val detalhe = vm.estado.value.detalhe as DetalheJardimUiState.Planta
        assertTrue(detalhe.operacao is OperacaoPlantaUiState.Erro)
        assertEquals(plantaCadastrada, detalhe.dados)
        assertEquals(ListaJardimUiState.Plantas(listOf(plantaCadastrada)), vm.estado.value.lista)
        assertEquals(1, api.exclusoes)

        api.falharAlteracao = false
        vm.excluirPlanta("2")
        advanceUntilIdle()
        assertEquals(DetalheJardimUiState.Excluida("2"), vm.estado.value.detalhe)
        assertEquals(ListaJardimUiState.Vazio, vm.estado.value.lista)
        assertEquals(2, api.exclusoes)
    }

    private val plantaCadastrada = PlantaJardim(
        id = "2",
        nomePopular = "Babosa",
        nomeCientifico = "Aloe vera (L.) Burm.f.",
        nomeCientificoSemAutor = "Aloe vera",
        genero = "Aloe",
        familia = "Asphodelaceae",
        urlImagem = "https://example.org/aloe.jpg",
        autorImagem = "Fotógrafa",
        licencaImagem = "CC BY-SA",
        rega = "Minimum",
        iluminacao = "full sun",
        solo = "well-drained",
        manutencao = "Low",
        nivelDeCuidado = "Easy",
        apelido = "Babosa do quintal",
        localizacao = "Quintal",
        observacoes = "Vaso atual",
        posicaoJardim = 4,
        dataCadastro = "2026-12-01T13:45:00Z",
        dataUltimaRega = "2026-12-02T11:15:00Z"
    )

    private class JardimApiSimulada : JardimApi {
        val plantas = mutableListOf<PlantaJardim>()
        val envios = mutableListOf<DadosPlantaJardim>()
        var consultas = 0
        var liberarCadastro: CompletableDeferred<Unit>? = null
        var falharCadastro = false
        var falharLista = false
        var falharAlteracao = false
        val idsConsultados = mutableListOf<String>()
        val edicoes = mutableListOf<DadosPlantaJardim>()
        var exclusoes = 0

        override suspend fun listarPlantas(): Response<List<PlantaJardim?>> {
            consultas++
            if (falharLista) return Response.error(503, "".toResponseBody())
            return Response.success(plantas.toList())
        }

        override suspend fun cadastrarPlanta(planta: DadosPlantaJardim): Response<PlantaJardim> {
            envios += planta
            liberarCadastro?.await()
            if (falharCadastro) return Response.error(503, "".toResponseBody())
            val cadastrada = PlantaJardim(
                id = (plantas.size + 1).toString(),
                nomeCientifico = planta.nomeCientifico,
                apelido = planta.apelido,
                localizacao = planta.localizacao
            )
            plantas += cadastrada
            return Response.success(cadastrada)
        }

        override suspend fun buscarPlantaPorId(id: String): Response<PlantaJardim> {
            idsConsultados += id
            val planta = plantas.firstOrNull { it.id == id } ?: return Response.error(404, "".toResponseBody())
            return Response.success(planta)
        }

        override suspend fun atualizarPlanta(id: String, planta: DadosPlantaJardim): Response<PlantaJardim> {
            edicoes += planta
            if (falharAlteracao) return Response.error(503, "".toResponseBody())
            val indice = plantas.indexOfFirst { it.id == id }
            if (indice < 0) return Response.error(404, "".toResponseBody())
            val existente = plantas[indice]
            val atualizada = existente.copy(
                apelido = planta.apelido ?: existente.apelido,
                localizacao = planta.localizacao ?: existente.localizacao,
                observacoes = planta.observacoes ?: existente.observacoes
            )
            plantas[indice] = atualizada
            return Response.success(atualizada)
        }

        override suspend fun excluirPlanta(id: String): Response<PlantaJardim> {
            exclusoes++
            if (falharAlteracao) return Response.error(503, "".toResponseBody())
            val indice = plantas.indexOfFirst { it.id == id }
            if (indice < 0) return Response.error(404, "".toResponseBody())
            return Response.success(plantas.removeAt(indice))
        }
    }
}
