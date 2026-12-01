package com.example.meujardim.ui.identificacao

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.meujardim.data.model.PlantNetResult
import com.example.meujardim.data.repository.PerenualRepository
import kotlin.math.roundToInt

@Composable
internal fun ResultadoScreen(
    resultados: List<PlantNetResult>,
    onVerDetalhes: (PlantNetResult) -> Unit,
    onNovaIdentificacao: () -> Unit
) = PaginaIdentificacao {
    CabecalhoPagina("Qual parece com a sua?")
    val principal = resultados.firstOrNull()
    if (principal != null) CardEspecie(principal, principal = true, onVerDetalhes)
    OutlinedButton(onClick = onNovaIdentificacao, modifier = Modifier.fillMaxWidth()) {
        Text("Identificar outra planta")
    }
    if (resultados.size > 1) {
        Text("Outras possibilidades", style = MaterialTheme.typography.titleLarge)
        resultados.drop(1).forEach { CardEspecie(it, principal = false, onVerDetalhes) }
    }
}

@Composable
private fun CardEspecie(resultado: PlantNetResult, principal: Boolean, onVerDetalhes: (PlantNetResult) -> Unit) {
    val especie = resultado.species ?: return
    val imagem = resultado.imagem
    val confianca = resultado.score?.times(100)?.roundToInt() ?: return
    val popular = especie.nomePopular.orEmpty()
    val cientifico = especie.nomeCientifico.orEmpty()
    val nomeParaConsulta = especie.nomeParaConsulta
    val semCuidados = nomeParaConsulta == null ||
        PerenualRepository.semCuidadosConhecidos(LocalContext.current, nomeParaConsulta)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (principal) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        if (principal && imagem != null) {
            FotoPlanta(imagem.url?.preferida, "Foto de referência de $popular",
                Modifier.fillMaxWidth().height(216.dp))
        }
        Column(
            Modifier.fillMaxWidth().padding(if (principal) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (principal) {
                Text("Espécie mais provável", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!principal && imagem != null) {
                    FotoPlanta(imagem.url?.preferida, "Foto de referência de $popular", Modifier.size(72.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(popular, style = if (principal) MaterialTheme.typography.headlineSmall
                        else MaterialTheme.typography.titleMedium)
                    if (popular != cientifico) Text(cientifico, fontStyle = FontStyle.Italic)
                    Text("$confianca% de confiança", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (imagem != null) {
                val credito = listOfNotNull(imagem.author, "Pl@ntNet", imagem.license).joinToString(" · ")
                Text(credito, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (semCuidados) {
                Text(
                    "Cuidados indisponíveis para esta espécie",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val rotulo = if (semCuidados) "Ver detalhes" else "Ver cuidados da planta"
            if (principal) {
                Button(
                    onClick = { onVerDetalhes(resultado) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) { Text(rotulo) }
            } else {
                TextButton(onClick = { onVerDetalhes(resultado) }) {
                    Text(if (semCuidados) rotulo else "Ver cuidados")
                }
            }
        }
    }
}
