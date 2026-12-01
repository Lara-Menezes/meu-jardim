package com.example.meujardim.data.model

import java.io.Serializable

internal data class EspecieParaCuidados(
    val nomeSemAutor: String?,
    val nomeCompleto: String?,
    val nomesPopulares: List<String> = emptyList(),
    val nomesPopularesEmIngles: List<String> = emptyList(),
    val genero: String? = null
) : Serializable

internal data class EspecieIdentificada(
    val dados: DadosPlantaJardim,
    val consulta: EspecieParaCuidados
) : Serializable

internal fun PlantNetResult.especieIdentificada(): EspecieIdentificada {
    val dados = dadosParaJardim()
    return EspecieIdentificada(
        dados,
        EspecieParaCuidados(
            nomeSemAutor = dados.nomeCientificoSemAutor,
            nomeCompleto = dados.nomeCientifico,
            nomesPopulares = species?.commonNames.orEmpty().filterNotNull(),
            genero = dados.genero
        )
    )
}
