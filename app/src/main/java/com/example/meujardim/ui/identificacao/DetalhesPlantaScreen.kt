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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.meujardim.data.model.EspecieIdentificada
import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.repository.ConsultaCuidados
import com.example.meujardim.ui.jardim.CadastroJardimUiState
import com.example.meujardim.ui.jardim.CadastroPlantaDialog

@Composable
internal fun DetalhesPlantaScreen(
    especie: EspecieIdentificada,
    estadoCadastro: CadastroJardimUiState,
    onCadastrar: (PerenualCuidados?, String, String, String) -> Unit,
    onFecharCadastro: () -> Unit,
    onVoltar: () -> Unit,
    onAbrirJardim: () -> Unit,
    cuidadosViewModel: CuidadosPlantaViewModel = viewModel()
) {
    val dados = especie.dados
    val nomeExibido = dados.nomePopular?.takeUnless(String::isBlank)
        ?: dados.nomeCientifico?.takeUnless(String::isBlank)
        ?: dados.nomeCientificoSemAutor?.takeUnless(String::isBlank)
        ?: "Espécie identificada"
    var cadastroAberto by rememberSaveable { mutableStateOf(false) }
    val estadoConsulta by cuidadosViewModel.estado.collectAsStateWithLifecycle()
    val estado = estadoConsulta.takeIf { it.especie == especie.consulta }?.consulta ?: ConsultaCuidados.Carregando
    LaunchedEffect(especie.consulta) { cuidadosViewModel.carregar(especie.consulta) }
    val cuidados = (estado as? ConsultaCuidados.Sucesso)?.cuidados

    PaginaIdentificacao {
        TextButton(onClick = onVoltar) { Text("‹ Voltar ao resultado") }
        CabecalhoPagina(nomeExibido)
        val cientifico = dados.nomeCientifico?.takeUnless(String::isBlank)
        if (cientifico != null && cientifico != nomeExibido) {
            Text(cientifico, style = MaterialTheme.typography.titleLarge)
        }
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
                Text(
                    if (estado.restricaoPlano) {
                        "As informações de cuidados desta espécie estão indisponíveis no momento. Você ainda pode adicioná-la ao seu jardim."
                    } else estado.mensagem
                )
                if (estado.podeTentarNovamente) {
                    Button(onClick = { cuidadosViewModel.carregar(especie.consulta, repetir = true) }) { Text("Tentar novamente") }
                }
            }
            is ConsultaCuidados.Sucesso -> Unit
        }
        if (estado != ConsultaCuidados.Carregando) CamposCuidados(cuidados)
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

@Composable
private fun CamposCuidados(cuidados: PerenualCuidados?) {
    val campos = listOf(
        "Rega" to cuidados?.watering?.let(::traduzir),
        "Luz" to formatarLista(cuidados?.sunlight),
        "Solo" to formatarLista(cuidados?.soil),
        "Manutenção" to cuidados?.maintenance?.let(::traduzir),
        "Nível de cuidado" to cuidados?.nivelDeCuidado?.let(::traduzir)
    )
    campos.forEach { (titulo, valor) ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(valor?.takeUnless(String::isBlank) ?: "Não informado", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
    if (cuidados != null) Text("Fonte: Perenual", style = MaterialTheme.typography.labelMedium)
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
