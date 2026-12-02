package com.example.meujardim.ui.identificacao

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.meujardim.R

internal val VerdeBotanico = Color(0xFF173C2B)
internal val VerdeOrvalho = Color(0xFFE5EFDD)
internal val VerdeLimaSuave = Color(0xFFDCEBAE)

@Composable
internal fun BoasVindasScreen(onComecar: () -> Unit) = PaginaIdentificacao {
    Box(Modifier.fillMaxWidth().heightIn(min = 300.dp).clip(RoundedCornerShape(30.dp))) {
        Image(
            painterResource(R.drawable.jardim_mobile),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to VerdeBotanico.copy(alpha = 0.28f),
                    0.4f to VerdeBotanico.copy(alpha = 0.68f),
                    1f to VerdeBotanico
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = CircleShape, color = VerdeLimaSuave, contentColor = VerdeBotanico) {
                Icon(painterResource(R.drawable.ic_folha), null, Modifier.padding(10.dp).size(22.dp))
            }
            Text(
                "Bem-vindo ao Meu Jardim",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                "Descubra que planta é essa e aprenda a cuidar dela.",
                style = MaterialTheme.typography.bodyLarge,
                color = VerdeOrvalho
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VerdeOrvalho,
        contentColor = VerdeBotanico,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Passo(R.drawable.ic_camera, "Adicione uma foto", "Use a câmera ou escolha da galeria.")
            Passo(R.drawable.ic_foto, "Compare as espécies", "Veja qual se parece mais com a sua planta.")
            Passo(R.drawable.ic_folha, "Monte seu jardim", "Salve suas plantas e consulte os cuidados disponíveis.")
        }
    }
    Button(onClick = onComecar, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
        Text("Começar")
    }
}

@Composable
private fun Passo(icone: Int, titulo: String, descricao: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, contentColor = VerdeBotanico) {
            Icon(painterResource(icone), null, Modifier.padding(10.dp).size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(descricao, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
