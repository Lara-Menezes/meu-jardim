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

@Composable
fun IdentificacaoScreen(
    onVerDetalhes: (String) -> Unit,
    viewModel: IdentificacaoViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture(), viewModel::receberCaptura)
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), viewModel::selecionarFoto)
    when (val atual = estado) {
        IdentificacaoUiState.Carregando -> PaginaIdentificacao {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator()
                Text("Identificando sua planta...", style = MaterialTheme.typography.titleLarge)
                Text("A análise pode levar alguns segundos.")
            }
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
    Text("Identificar planta", style = MaterialTheme.typography.headlineLarge)
    Text("Descubra qual é a sua planta com uma fotografia", style = MaterialTheme.typography.bodyLarge)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        val area = Modifier.fillMaxWidth().height(240.dp)
        if (foto == null) {
            Column(
                area.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Icon(painterResource(R.drawable.ic_folha), null, Modifier.size(54.dp))
                Text("Adicione uma foto da planta", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            FotoPlanta(foto, "Fotografia selecionada", area)
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onCamera) {
            Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tirar foto")
        }
        OutlinedButton(onClick = onGaleria) {
            Icon(painterResource(R.drawable.ic_foto), null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Abrir galeria")
        }
        if (foto != null) TextButton(onClick = onRemover) { Text("Remover foto") }
    }
    if (mensagem != null) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Text(mensagem, Modifier.padding(16.dp))
        }
    }
    Button(onClick = onIdentificar, enabled = foto != null, modifier = Modifier.fillMaxWidth()) {
        Text("Identificar planta")
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Dicas para uma boa foto", style = MaterialTheme.typography.titleMedium)
            Text("Fotografe folhas ou flores com boa iluminação. Aproxime a câmera e enquadre uma planta por vez.")
        }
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
