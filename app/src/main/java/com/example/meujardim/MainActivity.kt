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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.meujardim.ui.identificacao.BoasVindasScreen
import com.example.meujardim.ui.identificacao.IdentificacaoScreen
import com.example.meujardim.ui.identificacao.DetalhesPlantaScreen
import com.example.meujardim.ui.jardim.JardimScreen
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
    var especie by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = aba == AbaPrincipal.Jardim || especie != null) {
        if (aba == AbaPrincipal.Jardim) aba = AbaPrincipal.Identificar
        else especie = null
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                AbaPrincipal.entries.forEach { destino ->
                    NavigationBarItem(
                        selected = aba == destino,
                        onClick = {
                            especie = null
                            aba = destino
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
                AbaPrincipal.Jardim -> JardimScreen()
                AbaPrincipal.Identificar -> {
                    val nome = especie
                    if (nome == null) {
                        IdentificacaoScreen(onVerDetalhes = { especie = it })
                    } else {
                        DetalhesPlantaScreen(nome, onVoltar = { especie = null })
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
