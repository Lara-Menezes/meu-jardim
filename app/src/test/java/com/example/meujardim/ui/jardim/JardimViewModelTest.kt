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

    private class JardimApiSimulada : JardimApi {
        val plantas = mutableListOf<PlantaJardim>()
        val envios = mutableListOf<DadosPlantaJardim>()
        var consultas = 0
        var liberarCadastro: CompletableDeferred<Unit>? = null
        var falharCadastro = false
        var falharLista = false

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

        override suspend fun buscarPlantaPorId(id: String) = error("Operação fora deste fluxo")
        override suspend fun atualizarPlanta(id: String, planta: DadosPlantaJardim) = error("Operação fora deste fluxo")
        override suspend fun excluirPlanta(id: String) = error("Operação fora deste fluxo")
    }
}
