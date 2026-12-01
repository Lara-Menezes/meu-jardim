package com.example.meujardim.ui.jardim

import com.example.meujardim.data.model.PlantaJardim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PosicoesJardimTest {
    @Test
    fun `distribui livres sem mover quem ja ocupa uma posicao valida`() {
        val plantas = listOf(planta("c", 0), planta("b", -1), planta("a", 3), planta("d", null))
        assertEquals(mapOf("b" to 1, "d" to 2), PosicoesJardim.planejar(plantas))
        assertEquals(1, PosicoesJardim.primeiraLivre(plantas))
    }

    @Test
    fun `resolve duplicatas de forma estavel e corrige valores fora da faixa`() {
        val plantas = listOf(planta("b", 2), planta("c", 20), planta("a", 2), planta("d", -8))
        assertEquals("a", PosicoesJardim.ocupantes(plantas)[2]?.id)
        assertEquals(mapOf("b" to 0, "c" to 1, "d" to 3), PosicoesJardim.planejar(plantas))
        assertEquals(PosicoesJardim.planejar(plantas), PosicoesJardim.planejar(plantas.reversed()))
    }

    @Test
    fun `mantem excedentes em menos um e libera o indice apos exclusao`() {
        val cheias = PosicoesJardim.pontos.indices.map { planta("ocupante-$it", it) }
        val extra = planta("extra", SEM_POSICAO)
        val duplicada = planta("zz", 4)
        assertEquals(SEM_POSICAO, PosicoesJardim.primeiraLivre(cheias))
        assertEquals(mapOf("zz" to SEM_POSICAO), PosicoesJardim.planejar(cheias + extra + duplicada))
        val aposExclusao = cheias.filterNot { it.posicaoJardim == 4 } + extra
        assertEquals(mapOf("extra" to 4), PosicoesJardim.planejar(aposExclusao))
    }

    @Test
    fun `usa dez coordenadas normalizadas e distintas`() {
        assertEquals(10, PosicoesJardim.pontos.distinct().size)
        assertTrue(PosicoesJardim.pontos.all { it.x in 0f..1f && it.y in 0f..1f })
    }

    private fun planta(id: String, posicao: Int?) = PlantaJardim(id = id, posicaoJardim = posicao)
}
