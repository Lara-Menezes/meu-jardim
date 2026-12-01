package com.example.meujardim.ui.identificacao

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.meujardim.R

@Composable
internal fun BoasVindasScreen(onComecar: () -> Unit) = PaginaIdentificacao {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.size(112.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primary
        ) {
            Image(painterResource(R.drawable.ic_jardim_launcher), contentDescription = null)
        }
        Text(
            "Bem-vindo ao Meu Jardim",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Text(
            "Descubra o nome da sua planta e encontre orientações para cuidar dela.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Passo(R.drawable.ic_camera, "Adicione uma foto", "Use a câmera ou escolha uma imagem da galeria.")
            Passo(R.drawable.ic_foto, "Compare as sugestões", "Veja qual das espécies sugeridas mais se parece com a sua planta.")
            Passo(R.drawable.ic_folha, "Veja como cuidar", "Confira rega, luz e solo quando houver orientações para a espécie.")
        }
    }
    Button(onClick = onComecar, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text("Começar")
    }
}

@Composable
private fun Passo(icone: Int, titulo: String, descricao: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icone), null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(descricao, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
