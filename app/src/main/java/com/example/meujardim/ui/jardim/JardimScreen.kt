package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.ui.identificacao.CabecalhoPagina
import com.example.meujardim.ui.identificacao.ConsultaEmAndamento
import com.example.meujardim.ui.identificacao.FotoPlanta

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JardimScreen(
    estado: ListaJardimUiState,
    mostrarLista: Boolean,
    onMudarVisualizacao: (Boolean) -> Unit,
    onAtualizar: () -> Unit,
    onAbrir: (String) -> Unit
) {
    val plantas = (estado as? ListaJardimUiState.Plantas)?.itens.orEmpty()
    val ocupantes = remember(plantas) { PosicoesJardim.ocupantes(plantas) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CabecalhoPagina("Seu jardim")
                        if (estado == ListaJardimUiState.Vazio || estado is ListaJardimUiState.Plantas) {
                            val total = plantas.size
                            Text(if (total == 1) "1 planta cadastrada" else "$total plantas cadastradas")
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(!mostrarLista, { onMudarVisualizacao(false) }, { Text("Jardim virtual") })
                            FilterChip(mostrarLista, { onMudarVisualizacao(true) }, { Text("Em lista") })
                        }
                    }
                }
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
                    is ListaJardimUiState.Plantas -> {
                        if (estado.falhaAoPosicionar) item {
                            Text("Algumas posições não foram salvas. As plantas continuam disponíveis na lista.",
                                color = MaterialTheme.colorScheme.error)
                            OutlinedButton(onClick = onAtualizar) { Text("Tentar novamente") }
                        }
                        if (mostrarLista) {
                            items(plantas, key = { requireNotNull(it.id) }) {
                                CardPlantaJardim(it, onAbrir = { onAbrir(requireNotNull(it.id)) })
                            }
                        } else {
                            val foraDoCenario = plantas.size - ocupantes.size
                            if (foraDoCenario > 0) item {
                                Text(
                                    if (foraDoCenario == 1) "1 planta sem posição está disponível na lista."
                                    else "$foraDoCenario plantas sem posição estão disponíveis na lista."
                                )
                            }
                        }
                    }
                }
                if (!mostrarLista) item { CenarioJardim(ocupantes, onAbrir) }
            }
        }
    }
}

@Composable
private fun CardPlantaJardim(planta: PlantaJardim, onAbrir: () -> Unit) {
    val especie = planta.nomeDaEspecie()
    val titulo = planta.tituloNoJardim()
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

internal fun PlantaJardim.tituloNoJardim(): String =
    apelido?.takeUnless(String::isBlank) ?: nomeDaEspecie()

private fun PlantaJardim.nomeDaEspecie(): String =
    nomePopular?.takeUnless(String::isBlank)
        ?: nomeCientifico?.takeUnless(String::isBlank)
        ?: nomeCientificoSemAutor?.takeUnless(String::isBlank)
        ?: "Planta cadastrada"
