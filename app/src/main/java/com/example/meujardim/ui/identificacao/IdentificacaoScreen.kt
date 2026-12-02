package com.example.meujardim.ui.identificacao

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import com.example.meujardim.R
import com.example.meujardim.data.model.PlantNetResult

@Composable
fun IdentificacaoScreen(
    onVerDetalhes: (PlantNetResult) -> Unit,
    viewModel: IdentificacaoViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), viewModel::receberCaptura)
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), viewModel::selecionarFoto)
    when (val atual = estado) {
        IdentificacaoUiState.Carregando -> PaginaIdentificacao {
            CabecalhoPagina("Identificando sua planta")
            ConsultaEmAndamento("Analisando a foto", "Estamos procurando espécies parecidas com a sua planta.")
        }
        is IdentificacaoUiState.Sucesso -> ResultadoScreen(atual.resultados, onVerDetalhes, viewModel::removerFoto)
        else -> {
            val foto = when (atual) {
                is IdentificacaoUiState.FotoSelecionada -> atual.foto
                is IdentificacaoUiState.Erro -> atual.foto
                is IdentificacaoUiState.SemResultados -> atual.foto
                else -> null
            }
            val mensagem = when (atual) {
                is IdentificacaoUiState.Erro -> atual.mensagem
                is IdentificacaoUiState.SemResultados ->
                    "Nenhuma espécie foi encontrada. Tente uma foto mais nítida de folhas ou flores."
                else -> null
            }
            SelecaoFoto(
                foto = foto,
                mensagem = mensagem,
                onCamera = {
                    viewModel.prepararCamera()?.let { uri ->
                        try {
                            camera.launch(uri)
                        } catch (_: ActivityNotFoundException) {
                            viewModel.cameraIndisponivel()
                        } catch (_: SecurityException) {
                            viewModel.cameraIndisponivel()
                        }
                    }
                },
                onGaleria = {
                    try {
                        galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.galeriaIndisponivel()
                    } catch (_: SecurityException) {
                        viewModel.galeriaIndisponivel()
                    }
                },
                onRemover = viewModel::removerFoto,
                onIdentificar = viewModel::identificar
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelecaoFoto(
    foto: Uri?,
    mensagem: String?,
    onCamera: () -> Unit,
    onGaleria: () -> Unit,
    onRemover: () -> Unit,
    onIdentificar: () -> Unit
) = PaginaIdentificacao {
    CabecalhoPagina(if (foto == null) "Que planta é essa?" else "Confira sua foto")
    if (foto == null) {
        Text(
            "Uma foto de perto das folhas ou flores ajuda a identificar a espécie.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(88.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.large
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(44.dp))
                    }
                }
                Text("Adicione uma foto", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = onCamera,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tirar foto")
                }
                TextButton(
                    onClick = onGaleria,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Icon(painterResource(R.drawable.ic_foto), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Escolher da galeria")
                }
            }
        }
    } else {
        FotoPlanta(foto, "Foto selecionada", Modifier.fillMaxWidth().heightIn(max = 360.dp).aspectRatio(1.25f))
    }
    if (mensagem != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Text(mensagem, Modifier.padding(16.dp))
        }
    }
    if (foto != null) {
        Button(
            onClick = onIdentificar,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) {
            Text("Identificar planta")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCamera) { Text("Tirar outra foto") }
            OutlinedButton(onClick = onGaleria) { Text("Escolher da galeria") }
            TextButton(onClick = onRemover) { Text("Remover foto") }
        }
    }
}

@Composable
internal fun ConsultaEmAndamento(titulo: String, mensagem: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(68.dp).clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(48.dp), strokeWidth = 3.dp)
                Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(23.dp),
                    tint = MaterialTheme.colorScheme.primary)
            }
            Text(titulo, style = MaterialTheme.typography.titleLarge)
            Text(mensagem, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
internal fun CabecalhoPagina(titulo: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_folha), null, Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                "Meu Jardim", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(titulo, style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
internal fun PaginaIdentificacao(conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = conteudo
            )
        }
    }
}

@Composable
internal fun FotoPlanta(modelo: Any?, descricao: String, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (modelo == null) {
            FotoIndisponivel()
        } else {
            SubcomposeAsyncImage(
                model = modelo,
                contentDescription = descricao,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(32.dp))
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        FotoIndisponivel()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun FotoIndisponivel() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(32.dp))
        Text("Imagem indisponível", Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium)
    }
}
