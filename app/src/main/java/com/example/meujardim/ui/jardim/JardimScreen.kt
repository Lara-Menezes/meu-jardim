package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import com.example.meujardim.R
import androidx.compose.runtime.remember
import com.example.meujardim.data.model.PlantaJardim
import com.example.meujardim.ui.identificacao.FotoPlanta

internal val AlturaBarraJardim = 54.dp
internal val MargemBarraJardim = 8.dp
internal val EspacoBarraJardim = AlturaBarraJardim + MargemBarraJardim + 6.dp

internal val VerdeFlorestaJardim = Color(0xFF214E39)
internal val VerdeFolhaJardim = Color(0xFF376B45)
internal val VerdeSuaveJardim = Color(0xFFDCE9D2)
internal val VerdeClaroJardim = Color(0xFFF4F8EF)

@Composable
internal fun JardimScreen(
    estado: ListaJardimUiState,
    mostrarLista: Boolean,
    reservaInferior: Dp,
    onMudarVisualizacao: (Boolean) -> Unit,
    onAtualizar: () -> Unit,
    onAbrir: (String) -> Unit
) {
    val plantas = (estado as? ListaJardimUiState.Plantas)?.itens.orEmpty()
    val ocupantes = remember(plantas) { PosicoesJardim.ocupantes(plantas) }
    val total = plantas.size.takeIf { estado is ListaJardimUiState.Plantas || estado == ListaJardimUiState.Vazio }
    val alternar = { onMudarVisualizacao(!mostrarLista) }

    Surface(
        Modifier.fillMaxSize(),
        color = if (mostrarLista) VerdeClaroJardim else VerdeFlorestaJardim,
        contentColor = VerdeFlorestaJardim
    ) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Surface(color = VerdeFlorestaJardim, contentColor = Color.White) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Meu Jardim", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (mostrarLista) {
                        total?.let { IndicadorPlantas(it) }
                        AlternarJardim(true, alternar)
                    }
                }
            }
            if (mostrarLista) {
                LazyColumn(
                    modifier = Modifier.weight(1f).widthIn(max = 680.dp)
                        .fillMaxWidth().align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + reservaInferior),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (estado !is ListaJardimUiState.Plantas || estado.falhaAoPosicionar) {
                        item { AvisoJardim(estado, onAtualizar) }
                    }
                    items(plantas, key = { requireNotNull(it.id) }) {
                        CardPlantaJardim(it, onAbrir = { onAbrir(requireNotNull(it.id)) })
                    }
                }
            } else {
                val temAviso = estado !is ListaJardimUiState.Plantas || estado.falhaAoPosicionar
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val avisoSobreImagem = temAviso &&
                        (estado !is ListaJardimUiState.Plantas || this.maxHeight >= 340.dp)
                    val alturaMinima = maxOf(600.dp, this.maxWidth * 1.48f)
                    val janelaBaixa = this.maxHeight < alturaMinima
                    val coluna = if (janelaBaixa) Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        else Modifier.fillMaxSize()
                    Column(coluna, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (temAviso && !avisoSobreImagem) AvisoJardim(estado, onAtualizar)
                        CenarioJardim(
                            ocupantes, onAbrir,
                            if (janelaBaixa) Modifier.height(alturaMinima) else Modifier.weight(1f),
                            temAviso = avisoSobreImagem && ocupantes.isNotEmpty(),
                            reservaInferior = reservaInferior
                        ) {
                            total?.let {
                                Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { IndicadorPlantas(it) }
                            }
                            Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                AlternarJardim(false, alternar, plantas.size - ocupantes.size)
                            }
                            if (avisoSobreImagem) {
                                Box(Modifier.align(Alignment.TopCenter).padding(start = 12.dp, top = 58.dp, end = 12.dp)) {
                                    AvisoJardim(estado, onAtualizar)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicadorPlantas(total: Int) {
    Surface(shape = CircleShape, color = VerdeFlorestaJardim.copy(alpha = 0.9f), contentColor = Color.White) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(15.dp))
            Text(if (total == 1) "1 planta" else "$total plantas", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun AlternarJardim(mostrarLista: Boolean, onClick: () -> Unit, semPosicao: Int = 0) {
    val descricao = when {
        mostrarLista -> "Mostrar jardim virtual"
        semPosicao == 1 -> "Mostrar lista. 1 planta sem posição no cenário."
        semPosicao > 1 -> "Mostrar lista. $semPosicao plantas sem posição no cenário."
        else -> "Mostrar plantas em lista"
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = VerdeFolhaJardim, contentColor = Color.White)
    ) {
        Icon(painterResource(if (mostrarLista) R.drawable.ic_folha else R.drawable.ic_lista_jardim),
            descricao, Modifier.size(20.dp))
    }
}

@Composable
private fun AvisoJardim(estado: ListaJardimUiState, onAtualizar: () -> Unit) {
    if (estado == ListaJardimUiState.Carregando) {
        Surface(shape = CircleShape, color = VerdeClaroJardim, contentColor = VerdeFlorestaJardim) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = VerdeFolhaJardim)
                Text("Carregando o jardim", style = MaterialTheme.typography.labelMedium)
            }
        }
        return
    }
    val mensagem = when (estado) {
        ListaJardimUiState.Vazio -> "Identifique e adicione sua primeira planta."
        is ListaJardimUiState.Erro -> estado.mensagem
        is ListaJardimUiState.Plantas -> "Algumas posições não foram salvas. As plantas continuam na lista."
        else -> return
    }
    Surface(
        Modifier.widthIn(max = 360.dp),
        shape = MaterialTheme.shapes.medium,
        color = VerdeClaroJardim.copy(alpha = 0.96f),
        contentColor = VerdeFlorestaJardim
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(mensagem, style = MaterialTheme.typography.bodySmall)
            if (estado != ListaJardimUiState.Vazio) {
                TextButton(onClick = onAtualizar) { Text("Tentar novamente") }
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
