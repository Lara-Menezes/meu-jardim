package com.example.meujardim.ui.identificacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.repository.ConsultaCuidados
import com.example.meujardim.ui.jardim.CadastroJardimUiState
import com.example.meujardim.ui.jardim.CadastroPlantaDialog
import com.example.meujardim.data.repository.PerenualRepository

@Composable
internal fun DetalhesPlantaScreen(
    especie: DadosPlantaJardim,
    estadoCadastro: CadastroJardimUiState,
    onCadastrar: (PerenualCuidados?, String, String, String) -> Unit,
    onFecharCadastro: () -> Unit,
    onVoltar: () -> Unit,
    onAbrirJardim: () -> Unit
) {
    val contexto = LocalContext.current.applicationContext
    val nomeParaConsulta = especie.nomeCientificoSemAutor
    val nomeExibido = especie.nomePopular ?: especie.nomeCientifico ?: "Planta identificada"
    var tentativa by remember(nomeParaConsulta) { mutableIntStateOf(0) }
    var cadastroAberto by rememberSaveable { mutableStateOf(false) }
    val estado = if (nomeParaConsulta.isNullOrBlank()) {
        ConsultaCuidados.SemCorrespondencia
    } else {
        key(nomeParaConsulta, tentativa) {
            val consulta by produceState<ConsultaCuidados>(ConsultaCuidados.Carregando) {
                value = PerenualRepository.consultar(contexto, nomeParaConsulta)
            }
            consulta
        }
    }
    val cuidados = (estado as? ConsultaCuidados.Sucesso)?.cuidados

    PaginaIdentificacao {
        TextButton(onClick = onVoltar) { Text("‹ Voltar ao resultado") }
        CabecalhoPagina("Cuidados com a planta")
        Text(especie.nomeCientifico ?: nomeExibido, style = MaterialTheme.typography.titleLarge)
        Button(
            onClick = { cadastroAberto = true },
            enabled = estado != ConsultaCuidados.Carregando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Adicionar ao meu jardim")
        }
        when (estado) {
            ConsultaCuidados.Carregando ->
                ConsultaEmAndamento("Buscando os cuidados", "Estamos procurando orientações de rega, luz e solo para esta espécie.")
            ConsultaCuidados.SemCorrespondencia -> Text("Ainda não temos orientações de cuidado para essa espécie. Você pode voltar ao resultado para rever a identificação.")
            is ConsultaCuidados.Erro -> {
                Text(estado.mensagem)
                if (estado.podeTentarNovamente) {
                    Button(onClick = { tentativa++ }) { Text("Tentar novamente") }
                }
            }
            is ConsultaCuidados.Sucesso -> {
                val cuidados = estado.cuidados
                val campos = listOf(
                    "Rega" to cuidados.watering?.let(::traduzir),
                    "Luz" to formatarLista(cuidados.sunlight),
                    "Solo" to formatarLista(cuidados.soil),
                    "Manutenção" to cuidados.maintenance?.let(::traduzir),
                    "Nível de cuidado" to cuidados.nivelDeCuidado?.let(::traduzir)
                ).filter { (_, valor) -> !valor.isNullOrBlank() }

                campos.forEach { (titulo, valor) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                titulo, style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(valor.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                Text("Fonte: Perenual", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    if (cadastroAberto) {
        val fechar = {
            cadastroAberto = false
            onFecharCadastro()
        }
        CadastroPlantaDialog(
            nome = nomeExibido,
            estado = estadoCadastro,
            podeConfirmar = estado != ConsultaCuidados.Carregando,
            onAdicionar = { apelido, localizacao, observacoes ->
                onCadastrar(cuidados, apelido, localizacao, observacoes)
            },
            onFechar = fechar,
            onAbrirJardim = {
                fechar()
                onAbrirJardim()
            }
        )
    }
}

internal fun formatarLista(valores: List<String?>?) = valores.orEmpty().filterNotNull()
    .filter { it.isNotBlank() }.joinToString(", ", transform = ::traduzir)

internal fun traduzir(valor: String): String = when (valor.trim().lowercase().replace('_', ' ')) {
    "frequent" -> "Frequente"
    "average" -> "Moderada"
    "minimum" -> "Mínima"
    "none" -> "Nenhuma"
    "full sun" -> "Sol pleno"
    "part shade", "partial shade" -> "Meia-sombra"
    "sun-part shade" -> "Sol pleno a meia-sombra"
    "full shade" -> "Sombra"
    "low" -> "Baixa"
    "medium", "moderate" -> "Média"
    "high" -> "Alta"
    "easy" -> "Fácil"
    "hard", "difficult" -> "Difícil"
    "well-drained", "well drained" -> "Bem drenado"
    "dry" -> "Seco"
    "rocky" -> "Rochoso"
    else -> valor
}
