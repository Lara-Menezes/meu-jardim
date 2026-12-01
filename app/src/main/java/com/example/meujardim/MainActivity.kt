package com.example.meujardim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.meujardim.ui.identificacao.IdentificacaoScreen
import com.example.meujardim.ui.identificacao.PaginaIdentificacao
import com.example.meujardim.ui.theme.MeuJardimTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xFF285943.toInt()),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0xFF285943.toInt())
        )
        setContent {
            MeuJardimTheme {
                var especie by rememberSaveable { mutableStateOf<String?>(null) }
                val nome = especie
                if (nome == null) {
                    IdentificacaoScreen(onVerDetalhes = { especie = it })
                } else {
                    BackHandler { especie = null }
                    PaginaIdentificacao {
                        Text("Detalhes da planta", style = MaterialTheme.typography.headlineMedium)
                        Text(nome, style = MaterialTheme.typography.titleLarge)
                        Text("Esta tela é provisória. A consulta de cuidados e informações botânicas será integrada à Perenual.")
                        Button(onClick = { especie = null }) { Text("Voltar ao resultado") }
                    }
                }
            }
        }
    }
}
