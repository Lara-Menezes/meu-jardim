package com.example.meujardim.ui.jardim

import com.example.meujardim.data.model.PlantaJardim

internal const val SEM_POSICAO = -1

internal data class PontoJardim(val x: Float, val y: Float)

internal object PosicoesJardim {
    // O índice de cada ponto é persistido no MockAPI. Preserve a ordem ao ajustar as coordenadas.
    val pontos = listOf(
        PontoJardim(0.27f, 0.53f),
        PontoJardim(0.86f, 0.57f),
        PontoJardim(0.12f, 0.665f),
        PontoJardim(0.56f, 0.64f),
        PontoJardim(0.78f, 0.70f),
        PontoJardim(0.19f, 0.785f),
        PontoJardim(0.89f, 0.815f),
        PontoJardim(0.10f, 0.905f),
        PontoJardim(0.61f, 0.875f),
        PontoJardim(0.80f, 0.94f)
    )

    fun ocupantes(plantas: List<PlantaJardim>): Map<Int, PlantaJardim> = buildMap {
        for (planta in plantas.sortedBy { it.id }) {
            val posicao = planta.posicaoJardim ?: continue
            if (posicao in pontos.indices && posicao !in this) put(posicao, planta)
        }
    }

    fun primeiraLivre(plantas: List<PlantaJardim>): Int {
        val ocupadas = ocupantes(plantas)
        return pontos.indices.firstOrNull { it !in ocupadas } ?: SEM_POSICAO
    }

    fun planejar(plantas: List<PlantaJardim>): Map<String, Int> {
        val ocupadas = ocupantes(plantas)
        val alocadas = ocupadas.values.map { it.id }.toSet()
        val livres = pontos.indices.filterNot { it in ocupadas }.iterator()
        return buildMap {
            for (planta in plantas.sortedBy { it.id }) {
                val id = planta.id ?: continue
                if (id in alocadas) continue
                val destino = if (livres.hasNext()) livres.next() else SEM_POSICAO
                if (planta.posicaoJardim != destino) put(id, destino)
            }
        }
    }
}
