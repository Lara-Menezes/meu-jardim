package com.example.meujardim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.meujardim.data.model.EspecieIdentificada
import com.example.meujardim.data.model.especieIdentificada
import com.example.meujardim.ui.identificacao.BoasVindasScreen
import com.example.meujardim.ui.identificacao.IdentificacaoScreen
import com.example.meujardim.ui.identificacao.DetalhesPlantaScreen
import com.example.meujardim.ui.jardim.DetalheJardimUiState
import com.example.meujardim.ui.jardim.DetalhesJardimScreen
import com.example.meujardim.ui.jardim.JardimScreen
import com.example.meujardim.ui.jardim.JardimViewModel
import com.example.meujardim.ui.jardim.VerdeFlorestaJardim
import com.example.meujardim.ui.jardim.VerdeSuaveJardim
import androidx.compose.ui.graphics.Color
import com.example.meujardim.ui.theme.MeuJardimTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xFF285943.toInt()),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xFF285943.toInt())
        )
        val preferencias = getSharedPreferences("boas_vindas", MODE_PRIVATE)
        setContent {
            MeuJardimTheme {
                var boasVindasConcluidas by rememberSaveable {
                    mutableStateOf(preferencias.getBoolean("concluidas", false))
                }
                if (!boasVindasConcluidas) {
                    BoasVindasScreen(onComecar = {
                        preferencias.edit().putBoolean("concluidas", true).apply()
                        boasVindasConcluidas = true
                    })
                } else {
                    NavegacaoPrincipal()
                }
            }
        }
    }
}

@Composable
private fun NavegacaoPrincipal() {
    var aba by rememberSaveable { mutableStateOf(AbaPrincipal.Identificar) }
    var especie by key("especie-com-consulta") {
        rememberSaveable { mutableStateOf<EspecieIdentificada?>(null) }
    }
    var plantaId by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarListaJardim by rememberSaveable { mutableStateOf(false) }
    val jardim: JardimViewModel = viewModel()
    val estadoJardim by jardim.estado.collectAsStateWithLifecycle()

    val operacaoEmAndamento = (estadoJardim.detalhe as? DetalheJardimUiState.Planta)
        ?.operacao?.emAndamento == true
    val voltarAoJardim = {
        plantaId = null
        jardim.fecharDetalhes()
    }
    LaunchedEffect(aba) {
        if (aba == AbaPrincipal.Jardim) jardim.atualizarLista()
    }
    BackHandler(enabled = aba == AbaPrincipal.Jardim || especie != null) {
        if (!operacaoEmAndamento) {
            when {
                plantaId != null -> voltarAoJardim()
                aba == AbaPrincipal.Jardim -> aba = AbaPrincipal.Identificar
                else -> especie = null
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val abaJardim = aba == AbaPrincipal.Jardim
            NavigationBar(containerColor = if (abaJardim) VerdeSuaveJardim else NavigationBarDefaults.containerColor) {
                AbaPrincipal.entries.forEach { destino ->
                    NavigationBarItem(
                        selected = aba == destino,
                        colors = if (abaJardim) NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = VerdeFlorestaJardim,
                            indicatorColor = VerdeFlorestaJardim,
                            unselectedIconColor = VerdeFlorestaJardim,
                            unselectedTextColor = VerdeFlorestaJardim
                        ) else NavigationBarItemDefaults.colors(),
                        onClick = {
                            if (!operacaoEmAndamento) {
                                especie = null
                                voltarAoJardim()
                                aba = destino
                            }
                        },
                        icon = { Icon(painterResource(destino.icone), contentDescription = null) },
                        label = { Text(destino.rotulo) }
                    )
                }
            }
        }
    ) { espacoDaBarra ->
        Box(Modifier.fillMaxSize().padding(espacoDaBarra).consumeWindowInsets(espacoDaBarra)) {
            when (aba) {
                AbaPrincipal.Jardim -> {
                    val id = plantaId
                    if (id == null) {
                        JardimScreen(
                            estadoJardim.lista,
                            mostrarLista = mostrarListaJardim,
                            onMudarVisualizacao = { mostrarListaJardim = it },
                            onAtualizar = jardim::atualizarLista,
                            onAbrir = { plantaId = it }
                        )
                    } else {
                        key(id) {
                            LaunchedEffect(id) { jardim.abrirDetalhes(id) }
                            DetalhesJardimScreen(
                                estado = estadoJardim.detalhe?.takeIf { it.id == id }
                                    ?: DetalheJardimUiState.Carregando(id),
                                onVoltar = voltarAoJardim,
                                onTentarNovamente = { jardim.abrirDetalhes(id, recarregar = true) },
                                onSalvar = { apelido, localizacao, observacoes ->
                                    jardim.editarPlanta(id, apelido, localizacao, observacoes)
                                },
                                onExcluir = { jardim.excluirPlanta(id) },
                                onLimparOperacao = { jardim.limparOperacao(id) }
                            )
                        }
                    }
                }
                AbaPrincipal.Identificar -> {
                    val selecionada = especie
                    if (selecionada == null) {
                        IdentificacaoScreen(onVerDetalhes = { especie = it.especieIdentificada() })
                    } else {
                        DetalhesPlantaScreen(
                            especie = selecionada,
                            estadoCadastro = estadoJardim.cadastro,
                            onCadastrar = { cuidados, apelido, localizacao, observacoes ->
                                jardim.cadastrar(selecionada.dados, cuidados, apelido, localizacao, observacoes)
                            },
                            onFecharCadastro = jardim::limparCadastro,
                            onVoltar = { especie = null },
                            onAbrirJardim = {
                                especie = null
                                aba = AbaPrincipal.Jardim
                            }
                        )
                    }
                }
            }
        }
    }
}

private enum class AbaPrincipal(val rotulo: String, val icone: Int) {
    Identificar("Identificar", R.drawable.ic_camera),
    Jardim("Meu Jardim", R.drawable.ic_folha)
}
