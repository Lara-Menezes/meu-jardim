package com.example.meujardim.ui.identificacao

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.meujardim.data.model.PlantNetResult
import kotlin.math.roundToInt

@Composable
internal fun ResultadoScreen(
    resultados: List<PlantNetResult>,
    onVerDetalhes: (String) -> Unit,
    onNovaIdentificacao: () -> Unit
) = PaginaIdentificacao {
    Text("Resultado da identificação", style = MaterialTheme.typography.headlineLarge)
    Text("A Pl@ntNet sugere possíveis espécies. Use o resultado como ponto de partida para confirmar a identificação.")
    resultados.firstOrNull()?.let { CardEspecie(it, principal = true, onVerDetalhes) }
    if (resultados.size > 1) {
        Text("Outras possibilidades", style = MaterialTheme.typography.titleLarge)
        resultados.drop(1).forEach { CardEspecie(it, principal = false, onVerDetalhes) }
    }
    OutlinedButton(onClick = onNovaIdentificacao, modifier = Modifier.fillMaxWidth()) {
        Text("Nova identificação")
    }
}

@Composable
private fun CardEspecie(resultado: PlantNetResult, principal: Boolean, onVerDetalhes: (String) -> Unit) {
    val especie = resultado.species ?: return
    val imagem = resultado.imagem
    val confianca = resultado.score?.toFloat() ?: return
    val nomePopular = especie.nomePopular.orEmpty()
    val nomeCientifico = especie.nomeCientifico.orEmpty()
    val nomeParaConsulta = especie.nomeParaConsulta
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (principal) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (principal) Text("Melhor correspondência", style = MaterialTheme.typography.labelLarge)
            if (principal || imagem != null) {
                FotoPlanta(imagem?.url?.preferida, "Foto de referência de $nomePopular",
                    Modifier.fillMaxWidth().height(if (principal) 220.dp else 140.dp))
                if (imagem != null) {
                    val credito = listOfNotNull(imagem.author, "Pl@ntNet", imagem.license).joinToString(" · ")
                    Text(credito, style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(nomePopular, style = MaterialTheme.typography.titleLarge)
            if (nomePopular != nomeCientifico) Text(nomeCientifico)
            if (principal) {
                Text("Família: ${especie.family?.nome ?: "Não informada"}")
                Text("Gênero: ${especie.genus?.nome ?: "Não informado"}")
                LinearProgressIndicator(progress = { confianca }, modifier = Modifier.fillMaxWidth())
            }
            Text("${(confianca * 100).roundToInt()}% de confiança")
            if (nomeParaConsulta != null) {
                if (principal) {
                    Button(onClick = { onVerDetalhes(nomeParaConsulta) }) { Text("Ver detalhes da planta") }
                } else {
                    OutlinedButton(onClick = { onVerDetalhes(nomeParaConsulta) }) { Text("Ver detalhes") }
                }
            }
        }
    }
}
