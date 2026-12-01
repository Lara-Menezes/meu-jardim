package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.ui.identificacao.CabecalhoPagina
import com.example.meujardim.ui.identificacao.ConsultaEmAndamento
import com.example.meujardim.ui.identificacao.FotoPlanta

@Composable
internal fun JardimScreen(estado: ListaJardimUiState, onAtualizar: () -> Unit, onAbrir: (String) -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { CabecalhoPagina("Seu jardim") }
                when (estado) {
                    ListaJardimUiState.Carregando -> item {
                        ConsultaEmAndamento("Carregando o jardim", "Buscando as suas plantas cadastradas.")
                    }
                    ListaJardimUiState.Vazio -> item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Seu jardim está vazio", style = MaterialTheme.typography.titleLarge)
                                Text("Identifique uma planta e adicione o seu primeiro exemplar ao jardim.")
                            }
                        }
                    }
                    is ListaJardimUiState.Erro -> item {
                        Text(estado.mensagem, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = onAtualizar) { Text("Tentar novamente") }
                    }
                    is ListaJardimUiState.Plantas -> items(estado.itens, key = { requireNotNull(it.id) }) {
                        CardPlantaJardim(it, onAbrir = { onAbrir(requireNotNull(it.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPlantaJardim(planta: PlantaJardim, onAbrir: () -> Unit) {
    val especie = planta.nomePopular?.takeUnless(String::isBlank)
        ?: planta.nomeCientifico?.takeUnless(String::isBlank)
        ?: planta.nomeCientificoSemAutor?.takeUnless(String::isBlank)
        ?: "Planta cadastrada"
    val titulo = planta.apelido?.takeUnless(String::isBlank) ?: especie
    Card(onClick = onAbrir, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val foto = planta.urlImagem?.takeIf { it.startsWith("https://") }
            FotoPlanta(foto, "Foto de $especie", Modifier.size(88.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                if (titulo != especie) Text(especie)
                planta.localizacao?.takeUnless(String::isBlank)?.let { Text(it) }
                if (foto != null && (planta.autorImagem != null || planta.licencaImagem != null)) {
                    Text(
                        listOfNotNull(planta.autorImagem?.takeUnless(String::isBlank), "Pl@ntNet", planta.licencaImagem?.takeUnless(String::isBlank)).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
