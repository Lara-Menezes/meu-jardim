package com.example.meujardim.data.model

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CadastroPlantaJardimTest {
    private val agora = Instant.parse("2026-12-01T13:45:00Z")

    @Test
    fun `preserva taxonomia e creditos da foto exibida`() {
        val identificacao = PlantNetResult(
            score = 0.9,
            species = Species(
                "Monstera deliciosa Liebm.", "Monstera deliciosa", listOf(null, "", "Costela-de-adão"),
                Taxon("Monstera", "Monstera"), Taxon("Araceae", "Araceae")
            ),
            images = listOf(
                RelatedImage(null, "Outra autora", null),
                RelatedImage(ImageUrls(null, "https://example.org/monstera.jpg", null), "Autora", "CC BY-SA")
            )
        )

        assertEquals(
            DadosPlantaJardim(
                nomePopular = "Costela-de-adão",
                nomeCientifico = "Monstera deliciosa Liebm.",
                nomeCientificoSemAutor = "Monstera deliciosa",
                genero = "Monstera",
                familia = "Araceae",
                urlImagem = "https://example.org/monstera.jpg",
                autorImagem = "Autora",
                licencaImagem = "CC BY-SA"
            ),
            identificacao.dadosParaJardim()
        )
    }

    @Test
    fun `armazena cuidados originais e inicializa a ficha do jardim`() {
        val especie = DadosPlantaJardim(nomeCientifico = "Monstera deliciosa")
        val cuidados = PerenualCuidados(
            "Average", listOf("part shade", null, "", "full sun"),
            listOf("well-drained", "rich"), "Low", "Easy"
        )
        val dados = especie.prepararCadastro(cuidados, "  Sala  ", " ", " Vaso novo ", agora)

        assertEquals("Average", dados.rega)
        assertEquals("part shade, full sun", dados.iluminacao)
        assertEquals("well-drained, rich", dados.solo)
        assertEquals("Low", dados.manutencao)
        assertEquals("Easy", dados.nivelDeCuidado)
        assertEquals("Sala", dados.apelido)
        assertNull(dados.localizacao)
        assertEquals("Vaso novo", dados.observacoes)
        assertEquals("Monstera deliciosa", dados.nomeCientifico)
        assertEquals(-1, dados.posicaoJardim)
        assertEquals("2026-12-01T13:45:00Z", dados.dataCadastro)
        assertEquals("", dados.dataUltimaRega)
    }

    @Test
    fun `permite cadastro sem cuidados nem nome popular`() {
        val especie = PlantNetResult(
            0.8, Species("Rosa canina", null, null, null, null), null
        ).dadosParaJardim()
        val dados = especie.prepararCadastro(null, "", "", "", agora)

        assertEquals("Rosa canina", dados.nomeCientifico)
        assertNull(dados.nomePopular)
        assertNull(dados.nomeCientificoSemAutor)
        assertNull(dados.urlImagem)
        assertNull(dados.rega)
        assertNull(dados.iluminacao)
        assertNull(dados.solo)
        assertNull(dados.manutencao)
        assertNull(dados.nivelDeCuidado)
    }
}
