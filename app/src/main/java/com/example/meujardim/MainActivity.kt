package com.example.meujardim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
import com.example.meujardim.ui.jardim.EspacoBarraJardim
import com.example.meujardim.ui.jardim.AlturaBarraJardim
import com.example.meujardim.ui.jardim.MargemBarraJardim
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
                    NavegacaoPrincipal(window)
                }
            }
        }
    }
}

@Composable
private fun NavegacaoPrincipal(janela: android.view.Window) {
    var aba by rememberSaveable { mutableStateOf(AbaPrincipal.Jardim) }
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
    BackHandler(enabled = plantaId != null || aba == AbaPrincipal.Identificar) {
        if (!operacaoEmAndamento) {
            when {
                plantaId != null -> voltarAoJardim()
                especie != null -> especie = null
                else -> aba = AbaPrincipal.Jardim
            }
        }
    }

    val barraFlutuante = aba == AbaPrincipal.Jardim && plantaId == null
    AparenciaBarrasJardim(janela, barraFlutuante && !mostrarListaJardim)
    val selecionarAba: (AbaPrincipal) -> Unit = { destino ->
        if (!operacaoEmAndamento && aba != destino) {
            especie = null
            voltarAoJardim()
            aba = destino
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!barraFlutuante) NavigationBar {
                AbaPrincipal.entries.forEach { destino ->
                    NavigationBarItem(
                        selected = aba == destino,
                        onClick = { selecionarAba(destino) },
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
                            reservaInferior = EspacoBarraJardim,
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
            if (barraFlutuante) {
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(bottom = MargemBarraJardim),
                    contentAlignment = Alignment.Center
                ) {
                    BarraFlutuanteJardim(aba, selecionarAba)
                }
            }
        }
    }
}

@Composable
private fun AparenciaBarrasJardim(janela: android.view.Window, ativada: Boolean) {
    val view = LocalView.current
    DisposableEffect(janela, view, ativada) {
        if (!ativada) return@DisposableEffect onDispose {}
        val controle = WindowCompat.getInsetsController(janela, view)
        val statusClaro = controle.isAppearanceLightStatusBars
        val navegacaoClara = controle.isAppearanceLightNavigationBars
        controle.isAppearanceLightStatusBars = false
        controle.isAppearanceLightNavigationBars = false
        onDispose {
            controle.isAppearanceLightStatusBars = statusClaro
            controle.isAppearanceLightNavigationBars = navegacaoClara
        }
    }
}

@Composable
private fun BarraFlutuanteJardim(aba: AbaPrincipal, selecionar: (AbaPrincipal) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val largura = (this.maxWidth * 0.65f).coerceIn(160.dp, 420.dp).coerceAtMost(this.maxWidth)
        Surface(
            modifier = Modifier.width(largura).height(AlturaBarraJardim),
            shape = CircleShape,
            color = VerdeFlorestaJardim.copy(alpha = 0.94f),
            shadowElevation = 4.dp
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 4.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (destino in AbaPrincipal.entries) {
                    val selecionado = aba == destino
                    val cor = if (selecionado) VerdeFlorestaJardim else Color.White
                    Surface(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        color = if (selecionado) VerdeSuaveJardim else Color.Transparent,
                        contentColor = cor,
                        shape = CircleShape
                    ) {
                        Column(
                            Modifier.selectable(
                                selected = selecionado,
                                role = Role.Tab,
                                onClick = { selecionar(destino) }
                            ).heightIn(min = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(painterResource(destino.icone), null, Modifier.size(17.dp))
                            Text(destino.rotulo, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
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
