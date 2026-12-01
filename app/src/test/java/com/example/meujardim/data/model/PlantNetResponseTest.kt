package com.example.meujardim.data.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantNetResponseTest {
    private val gson = Gson()

    @Test
    fun `le especie taxonomia e imagem do formato da PlantNet`() {
        val resposta = ler("""
            {
              "results": [{
                "score": 0.91,
                "species": {
                  "scientificName": "Monstera deliciosa Liebm.",
                  "scientificNameWithoutAuthor": "Monstera deliciosa",
                  "commonNames": [null, "", "Costela-de-adão"],
                  "genus": {"scientificNameWithoutAuthor": "Monstera"},
                  "family": {"scientificName": "Araceae"}
                },
                "images": [null, {"url": null}, {
                  "author": "Autor da foto",
                  "license": "CC BY-SA",
                  "url": {"m": "https://example.org/media.jpg", "s": "https://example.org/pequena.jpg"}
                }]
              }]
            }
        """)
        val melhor = resposta.melhoresResultados().single()
        assertEquals(0.91, melhor.score!!, 0.0)
        assertEquals("Costela-de-adão", melhor.species?.nomePopular)
        assertEquals("Monstera deliciosa Liebm.", melhor.species?.nomeCientifico)
        assertEquals("Monstera deliciosa", melhor.species?.nomeParaConsulta)
        assertEquals("Monstera", melhor.species?.genus?.nome)
        assertEquals("Araceae", melhor.species?.family?.nome)
        assertEquals("https://example.org/media.jpg", melhor.imagem?.url?.preferida)
        assertEquals("Autor da foto", melhor.imagem?.author)
        assertEquals("CC BY-SA", melhor.imagem?.license)
    }

    @Test
    fun `ordena limita a cinco e ignora entradas invalidas`() {
        val validas = listOf(0.3, 0.9, 0.1, 0.4, 0.8, 0.7).joinToString(",") { score ->
            """{"score": $score, "species": {"scientificNameWithoutAuthor": "Monstera deliciosa"}}"""
        }
        val lista = ler("""
            {"results": [
              null, {"score": 1.0, "species": null}, {"species": {"scientificName": "Rosa"}},
              {"score": 3, "species": {"scientificName": "Rosa"}}, $validas
            ]}
        """).melhoresResultados()
        assertEquals(listOf(0.9, 0.8, 0.7, 0.4, 0.3), lista.map { it.score })
        assertEquals("Monstera deliciosa", lista.first().species?.nomePopular)
        assertNull(lista.first().imagem)
    }

    @Test
    fun `aceita resultados omitidos nulos e vazios`() {
        listOf("{}", """{"results": null}""", """{"results": []}""").forEach {
            assertTrue(ler(it).melhoresResultados().isEmpty())
        }
    }

    private fun ler(json: String): PlantNetResponse = gson.fromJson(json.trimIndent(), PlantNetResponse::class.java)
}
