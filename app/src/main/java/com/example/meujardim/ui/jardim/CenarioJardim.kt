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
    reservaInferior: Dp = 0.dp,
    controles: @Composable BoxScope.() -> Unit
) {
    val fundo = painterResource(R.drawable.jardim_mobile)
    val proporcao = fundo.intrinsicSize.width / fundo.intrinsicSize.height
    BoxWithConstraints(modifier.fillMaxWidth().clip(androidx.compose.ui.graphics.RectangleShape)) {
        val larguraDisponivel = this.maxWidth
        val alturaDisponivel = this.maxHeight
        val alturaImagem = maxOf(alturaDisponivel, larguraDisponivel / proporcao)
        val larguraImagem = alturaImagem * proporcao
        val recorteHorizontal = (larguraImagem - larguraDisponivel) / 2
        val recorteVertical = (alturaImagem - alturaDisponivel) / 2

        Image(fundo, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        val diametro = (minOf(larguraImagem, larguraDisponivel) * 0.145f).coerceIn(40.dp, 64.dp)
            .coerceAtMost(larguraDisponivel).coerceAtMost(alturaDisponivel / 2)
        val largura = (larguraDisponivel * 0.19f).coerceIn(54.dp, 84.dp)
            .coerceAtLeast(diametro).coerceAtMost(larguraDisponivel)
        val alturaLegenda = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() }
        val alturaMarcador = diametro + alturaLegenda + 8.dp

        fun esquerdaOriginal(ponto: PontoJardim) = larguraImagem * ponto.x - recorteHorizontal - largura / 2
        fun topoOriginal(ponto: PontoJardim) = alturaImagem * ponto.y - recorteVertical - diametro / 2

        // Use os dez pontos como referência para manter a composição estável ao incluir ou remover uma planta.
        val pontos = PosicoesJardim.pontos
        val limiteX = (larguraDisponivel - largura).coerceAtLeast(0.dp)
        val limiteY = (alturaDisponivel - alturaMarcador - reservaInferior).coerceAtLeast(0.dp)
        val margemSuperior = (if (temAviso) 144.dp else 60.dp).coerceAtMost(limiteY)
        val esquerdaMin = pontos.minOf(::esquerdaOriginal)
        val esquerdaMax = pontos.maxOf(::esquerdaOriginal)
        val topoMin = pontos.minOf(::topoOriginal)
        val topoMax = pontos.maxOf(::topoOriginal)
        val inicioX = esquerdaMin.coerceIn(0.dp, limiteX)
        val fimX = esquerdaMax.coerceIn(inicioX, limiteX)
        val inicioY = topoMin.coerceIn(margemSuperior, limiteY)
        val fimY = topoMax.coerceIn(inicioY, limiteY)

        for ((posicao, planta) in ocupantes) {
            val id = planta.id ?: continue
            val ponto = pontos[posicao]
            val esquerda = projetar(esquerdaOriginal(ponto), esquerdaMin, esquerdaMax, inicioX, fimX)
            val topo = projetar(topoOriginal(ponto), topoMin, topoMax, inicioY, fimY)
            MarcadorPlanta(
                planta, diametro,
                Modifier.absoluteOffset(esquerda, topo).width(largura),
                onAbrir = { onAbrir(id) }
            )
        }
        controles()
    }
}

private fun projetar(valor: Dp, minimo: Dp, maximo: Dp, inicio: Dp, fim: Dp): Dp =
    if (maximo > minimo) inicio + (fim - inicio) * ((valor - minimo) / (maximo - minimo)) else inicio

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
