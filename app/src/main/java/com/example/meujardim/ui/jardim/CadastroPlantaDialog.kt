package com.example.meujardim.ui.jardim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun CadastroPlantaDialog(
    nome: String,
    estado: CadastroJardimUiState,
    podeConfirmar: Boolean,
    onAdicionar: (String, String, String) -> Unit,
    onFechar: () -> Unit,
    onAbrirJardim: () -> Unit
) {
    if (estado == CadastroJardimUiState.Sucesso) {
        AlertDialog(
            onDismissRequest = onFechar,
            title = { Text("Planta adicionada") },
            text = { Text("A planta foi cadastrada no seu jardim.") },
            confirmButton = { Button(onClick = onAbrirJardim) { Text("Ir para Meu Jardim") } },
            dismissButton = { TextButton(onClick = onFechar) { Text("Fechar") } }
        )
        return
    }

    FormularioPlantaDialog(
        titulo = "Adicionar ao meu jardim",
        nome = nome,
        textoConfirmar = "Adicionar",
        textoProgresso = "Adicionando…",
        enviando = estado == CadastroJardimUiState.Cadastrando,
        mensagemErro = (estado as? CadastroJardimUiState.Erro)?.mensagem,
        podeConfirmar = podeConfirmar,
        onConfirmar = onAdicionar,
        onFechar = onFechar
    )
}

@Composable
internal fun FormularioPlantaDialog(
    titulo: String,
    nome: String,
    textoConfirmar: String,
    textoProgresso: String,
    enviando: Boolean,
    mensagemErro: String?,
    onConfirmar: (String, String, String) -> Unit,
    onFechar: () -> Unit,
    apelidoInicial: String = "",
    localizacaoInicial: String = "",
    observacoesIniciais: String = "",
    podeConfirmar: Boolean = true
) {
    var apelido by rememberSaveable { mutableStateOf(apelidoInicial) }
    var localizacao by rememberSaveable { mutableStateOf(localizacaoInicial) }
    var observacoes by rememberSaveable { mutableStateOf(observacoesIniciais) }

    AlertDialog(
        onDismissRequest = { if (!enviando) onFechar() },
        properties = DialogProperties(dismissOnBackPress = !enviando, dismissOnClickOutside = !enviando),
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(nome, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = apelido, onValueChange = { apelido = it },
                    label = { Text("Apelido (opcional)") }, singleLine = true,
                    enabled = !enviando, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = localizacao, onValueChange = { localizacao = it },
                    label = { Text("Localização (opcional)") }, singleLine = true,
                    enabled = !enviando, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = observacoes, onValueChange = { observacoes = it },
                    label = { Text("Observações (opcional)") }, maxLines = 4,
                    enabled = !enviando, modifier = Modifier.fillMaxWidth()
                )
                mensagemErro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (enviando) CircularProgressIndicator()
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(apelido, localizacao, observacoes) },
                enabled = podeConfirmar && !enviando
            ) { Text(if (enviando) textoProgresso else textoConfirmar) }
        },
        dismissButton = { TextButton(onClick = onFechar, enabled = !enviando) { Text("Cancelar") } }
    )
}
