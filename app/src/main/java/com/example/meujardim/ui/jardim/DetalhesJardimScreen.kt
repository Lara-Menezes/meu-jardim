package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.meujardim.ui.identificacao.CabecalhoPagina
import com.example.meujardim.ui.identificacao.ConsultaEmAndamento
import com.example.meujardim.ui.identificacao.FotoPlanta
import com.example.meujardim.ui.identificacao.PaginaIdentificacao
import com.example.meujardim.ui.identificacao.formatarLista
import com.example.meujardim.ui.identificacao.traduzir
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun DetalhesJardimScreen(
    estado: DetalheJardimUiState,
    onVoltar: () -> Unit,
    onTentarNovamente: () -> Unit,
    onSalvar: (String, String, String) -> Unit,
    onExcluir: () -> Unit,
    onLimparOperacao: () -> Unit
) {
    var dialogo by rememberSaveable { mutableStateOf<DialogoPlanta?>(null) }

    when (estado) {
        is DetalheJardimUiState.Excluida -> LaunchedEffect(estado.id) { onVoltar() }
        is DetalheJardimUiState.Carregando -> PaginaIdentificacao {
            TextButton(onClick = onVoltar) { Text("‹ Voltar ao jardim") }
            ConsultaEmAndamento("Carregando a planta", "Buscando os dados cadastrados.")
        }
        is DetalheJardimUiState.Erro -> PaginaIdentificacao {
            TextButton(onClick = onVoltar) { Text("‹ Voltar ao jardim") }
            CabecalhoPagina("Detalhes da planta")
            Text(estado.mensagem, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onTentarNovamente) { Text("Tentar novamente") }
        }
        is DetalheJardimUiState.Planta -> {
            val planta = estado.dados
            val nome = planta.apelido?.takeUnless(String::isBlank)
                ?: planta.nomePopular?.takeUnless(String::isBlank)
                ?: planta.nomeCientifico?.takeUnless(String::isBlank)
                ?: planta.nomeCientificoSemAutor?.takeUnless(String::isBlank)
                ?: "Planta cadastrada"
            val operacao = estado.operacao
            val mensagem = (operacao as? OperacaoPlantaUiState.Erro)?.mensagem
            val fechar = {
                dialogo = null
                onLimparOperacao()
            }
            LaunchedEffect(operacao) {
                if (operacao == OperacaoPlantaUiState.Editada) fechar()
            }

            PaginaIdentificacao {
                TextButton(onClick = onVoltar, enabled = !operacao.emAndamento) { Text("‹ Voltar ao jardim") }
                CabecalhoPagina(nome)
                FotoPlanta(planta.urlImagem?.takeIf { it.startsWith("https://") }, "Foto de $nome",
                    Modifier.fillMaxWidth().height(220.dp))
                if (!planta.urlImagem.isNullOrBlank()) {
                    InfoPlanta("Crédito da foto", planta.autorImagem)
                    InfoPlanta("Licença da foto", planta.licencaImagem)
                }

                Button(onClick = { dialogo = DialogoPlanta.Edicao }, enabled = !operacao.emAndamento,
                    modifier = Modifier.fillMaxWidth()) { Text("Editar planta") }
                OutlinedButton(onClick = { dialogo = DialogoPlanta.Exclusao }, enabled = !operacao.emAndamento,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("Excluir planta", color = MaterialTheme.colorScheme.error)
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoPlanta("Apelido", planta.apelido)
                        InfoPlanta("Nome popular", planta.nomePopular)
                        InfoPlanta("Nome científico", planta.nomeCientifico?.takeUnless(String::isBlank)
                            ?: planta.nomeCientificoSemAutor)
                        InfoPlanta("Gênero", planta.genero)
                        InfoPlanta("Família", planta.familia)
                        InfoPlanta("Rega", planta.rega?.let(::traduzir))
                        InfoPlanta("Iluminação", formatarLista(planta.iluminacao?.split(',')?.map(String::trim)))
                        InfoPlanta("Solo", formatarLista(planta.solo?.split(',')?.map(String::trim)))
                        InfoPlanta("Manutenção", planta.manutencao?.let(::traduzir))
                        val nivel = planta.nivelDeCuidado?.takeUnless { it == "nivelDeCuidado ${planta.id}" }
                        InfoPlanta("Nível de cuidado", nivel?.let(::traduzir))
                        InfoPlanta("Localização", planta.localizacao)
                        InfoPlanta("Observações", planta.observacoes)
                        InfoPlanta("Data de cadastro", formatarData(planta.dataCadastro))
                        if (!planta.dataUltimaRega.isNullOrBlank()) {
                            InfoPlanta("Última rega", formatarData(planta.dataUltimaRega))
                        }
                    }
                }
            }

            when (dialogo) {
                DialogoPlanta.Edicao -> FormularioPlantaDialog(
                    titulo = "Editar planta",
                    nome = nome,
                    textoConfirmar = "Salvar",
                    textoProgresso = "Salvando…",
                    enviando = operacao == OperacaoPlantaUiState.Salvando,
                    mensagemErro = mensagem,
                    onConfirmar = onSalvar,
                    onFechar = fechar,
                    apelidoInicial = planta.apelido.orEmpty(),
                    localizacaoInicial = planta.localizacao.orEmpty(),
                    observacoesIniciais = planta.observacoes.orEmpty()
                )
                DialogoPlanta.Exclusao -> ConfirmarExclusaoDialog(
                    nome = nome,
                    excluindo = operacao == OperacaoPlantaUiState.Excluindo,
                    mensagem = mensagem,
                    onExcluir = onExcluir,
                    onFechar = fechar
                )
                null -> Unit
            }
        }
    }
}

@Composable
private fun InfoPlanta(rotulo: String, valor: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(rotulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(valor?.takeUnless(String::isBlank) ?: "Não informado")
    }
}

@Composable
private fun ConfirmarExclusaoDialog(
    nome: String,
    excluindo: Boolean,
    mensagem: String?,
    onExcluir: () -> Unit,
    onFechar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!excluindo) onFechar() },
        properties = DialogProperties(dismissOnBackPress = !excluindo, dismissOnClickOutside = !excluindo),
        title = { Text("Excluir planta?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Esta ação removerá a planta $nome do seu jardim.")
                mensagem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (excluindo) CircularProgressIndicator()
            }
        },
        confirmButton = {
            Button(onClick = onExcluir, enabled = !excluindo) {
                Text(if (excluindo) "Excluindo…" else "Excluir")
            }
        },
        dismissButton = { TextButton(onClick = onFechar, enabled = !excluindo) { Text("Cancelar") } }
    )
}

private enum class DialogoPlanta { Edicao, Exclusao }

private val formatoData = DateTimeFormatter.ofPattern("dd/MM/uuuu")

private fun formatarData(valor: String?): String? {
    if (valor.isNullOrBlank()) return null
    val data = try {
        Instant.parse(valor).atZone(ZoneId.systemDefault()).toLocalDate()
    } catch (_: DateTimeException) {
        try {
            LocalDate.parse(valor)
        } catch (_: DateTimeException) {
            return valor
        }
    }
    return data.format(formatoData)
}
