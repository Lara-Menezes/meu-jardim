package com.example.meujardim.data.model

import java.io.Serializable

internal data class PlantaJardim(
    val id: String?,
    val nomePopular: String? = null,
    val nomeCientifico: String? = null,
    val nomeCientificoSemAutor: String? = null,
    val genero: String? = null,
    val familia: String? = null,
    val urlImagem: String? = null,
    val autorImagem: String? = null,
    val licencaImagem: String? = null,
    val rega: String? = null,
    val iluminacao: String? = null,
    val solo: String? = null,
    val manutencao: String? = null,
    val nivelDeCuidado: String? = null,
    val apelido: String? = null,
    val localizacao: String? = null,
    val observacoes: String? = null,
    val posicaoJardim: Int? = null,
    val dataCadastro: String? = null,
    val dataUltimaRega: String? = null
)

// Cadastro e atualização compartilham os mesmos campos graváveis. O ID vem do servidor.
internal data class DadosPlantaJardim(
    val nomePopular: String? = null,
    val nomeCientifico: String? = null,
    val nomeCientificoSemAutor: String? = null,
    val genero: String? = null,
    val familia: String? = null,
    val urlImagem: String? = null,
    val autorImagem: String? = null,
    val licencaImagem: String? = null,
    val rega: String? = null,
    val iluminacao: String? = null,
    val solo: String? = null,
    val manutencao: String? = null,
    val nivelDeCuidado: String? = null,
    val apelido: String? = null,
    val localizacao: String? = null,
    val observacoes: String? = null,
    val posicaoJardim: Int? = null,
    val dataCadastro: String? = null,
    val dataUltimaRega: String? = null
) : Serializable
