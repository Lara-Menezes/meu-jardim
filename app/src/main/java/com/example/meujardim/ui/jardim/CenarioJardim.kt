package com.example.meujardim.ui.jardim

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.meujardim.R
import com.example.meujardim.data.model.PlantaJardim

@Composable
internal fun CenarioJardim(ocupantes: Map<Int, PlantaJardim>, onAbrir: (String) -> Unit) {
    val fundo = painterResource(R.drawable.jardim_mobile)
    val proporcao = fundo.intrinsicSize.width / fundo.intrinsicSize.height
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().aspectRatio(proporcao)
                .clip(MaterialTheme.shapes.large)
        ) {
            val larguraCenario = this.maxWidth
            val alturaCenario = this.maxHeight
            Image(fundo, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Fit)
            val diametro = (larguraCenario * 0.145f).coerceIn(40.dp, 64.dp).coerceAtMost(larguraCenario)
            val largura = (larguraCenario * 0.19f).coerceIn(54.dp, 84.dp).coerceAtLeast(diametro)
                .coerceAtMost(larguraCenario)
            val alturaLegenda = with(LocalDensity.current) {
                MaterialTheme.typography.labelSmall.lineHeight.toDp()
            }
            val alturaMarcador = diametro + alturaLegenda + 8.dp

            for ((posicao, planta) in ocupantes) {
                val id = planta.id ?: continue
                val ponto = PosicoesJardim.pontos[posicao]
                val esquerda = (larguraCenario * ponto.x - largura / 2).coerceIn(0.dp, larguraCenario - largura)
                val topo = (alturaCenario * ponto.y - diametro / 2)
                    .coerceIn(0.dp, (alturaCenario - alturaMarcador).coerceAtLeast(0.dp))
                MarcadorPlanta(
                    planta, diametro,
                    Modifier.offset(esquerda, topo).width(largura),
                    onAbrir = { onAbrir(id) }
                )
            }
        }
    }
}

@Composable
private fun MarcadorPlanta(
    planta: PlantaJardim,
    diametro: androidx.compose.ui.unit.Dp,
    modifier: Modifier,
    onAbrir: () -> Unit
) {
    val nome = planta.tituloNoJardim()
    val placeholder = painterResource(R.drawable.ic_folha)
    Column(
        modifier.semantics { contentDescription = "Abrir detalhes de $nome" }
            .clickable(role = Role.Button, onClick = onAbrir),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            Modifier.size(diametro).shadow(3.dp, CircleShape).clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .border(2.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = planta.urlImagem?.takeIf { it.startsWith("https://") },
                contentDescription = null,
                placeholder = placeholder,
                error = placeholder,
                fallback = placeholder,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(2.5.dp).clip(CircleShape)
            )
        }
        Text(
            nome,
            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                .padding(horizontal = 3.dp, vertical = 2.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
