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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.meujardim.R
import com.example.meujardim.data.model.PlantaJardim

@Composable
internal fun CenarioJardim(
    ocupantes: Map<Int, PlantaJardim>,
    onAbrir: (String) -> Unit,
    modifier: Modifier = Modifier,
    temAviso: Boolean = false,
    controles: @Composable BoxScope.() -> Unit
) {
    val fundo = painterResource(R.drawable.jardim_mobile)
    val proporcao = fundo.intrinsicSize.width / fundo.intrinsicSize.height
    BoxWithConstraints(modifier.fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)) {
        val larguraDisponivel = this.maxWidth
        val alturaDisponivel = this.maxHeight
        val margemSuperior = if (temAviso) 144.dp else 64.dp
        val primeiraFoto = PosicoesJardim.pontos.minOf { it.y }
        // Corte apenas no céu. Reserve espaço acima da primeira foto para os controles.
        val maximoSemCobrirFotos =
            ((alturaDisponivel - margemSuperior - 32.dp) / (1f - primeiraFoto)).coerceAtLeast(alturaDisponivel)
        val alturaImagem = (larguraDisponivel / proporcao)
            .coerceAtMost(maximoSemCobrirFotos)
            .coerceAtMost(alturaDisponivel / 0.64f)
        val larguraImagem = alturaImagem * proporcao
        val alturaVisivel = alturaImagem.coerceAtMost(alturaDisponivel)
        val recorteSuperior = alturaImagem - alturaVisivel

        Box(
            Modifier.align(Alignment.Center).size(larguraImagem, alturaVisivel)
                .clip(androidx.compose.ui.graphics.RectangleShape)
        ) {
            // A imagem mantém a altura escalada dentro da janela recortada.
            Image(
                fundo,
                contentDescription = null,
                modifier = Modifier.offset(y = -recorteSuperior)
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .size(larguraImagem, alturaImagem),
                contentScale = ContentScale.Fit
            )
            val diametro = (larguraImagem * 0.145f).coerceIn(40.dp, 64.dp)
                .coerceAtMost(larguraImagem).coerceAtMost(alturaVisivel / 2)
            val largura = (larguraImagem * 0.19f).coerceIn(54.dp, 84.dp)
                .coerceAtLeast(diametro).coerceAtMost(larguraImagem)
            val alturaLegenda = with(LocalDensity.current) {
                MaterialTheme.typography.labelSmall.lineHeight.toDp()
            }
            val alturaMarcador = diametro + alturaLegenda + 8.dp

            for ((posicao, planta) in ocupantes) {
                val id = planta.id ?: continue
                val ponto = PosicoesJardim.pontos[posicao]
                val esquerda = (larguraImagem * ponto.x - largura / 2).coerceIn(0.dp, larguraImagem - largura)
                val topo = (alturaImagem * ponto.y - recorteSuperior - diametro / 2)
                    .coerceIn(0.dp, (alturaVisivel - alturaMarcador).coerceAtLeast(0.dp))
                MarcadorPlanta(
                    planta, diametro,
                    Modifier.offset(esquerda, topo).width(largura),
                    onAbrir = { onAbrir(id) }
                )
            }
            if (larguraImagem >= 160.dp) controles()
        }
        if (larguraImagem < 160.dp) {
            // Em janelas baixas, use as margens laterais para manter os dois controles acessíveis.
            Box(Modifier.matchParentSize(), content = controles)
        }
    }
}

@Composable
private fun MarcadorPlanta(
    planta: PlantaJardim,
    diametro: Dp,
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
                .background(VerdeClaroJardim.copy(alpha = 0.94f))
                .padding(horizontal = 3.dp, vertical = 2.dp),
            color = VerdeFlorestaJardim,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
