package com.example.meujardim.data.model

import com.google.gson.annotations.SerializedName

internal data class PerenualLista(
    val data: List<PerenualEspecie?>?,
    @SerializedName("last_page") val ultimaPagina: Int? = null
)

internal data class PerenualEspecie(
    val id: Int?,
    @SerializedName("scientific_name") val nomesCientificos: List<String?>?,
    val cultivar: String? = null,
    val subspecies: String? = null,
    val variety: String? = null
)

internal data class PerenualCuidados(
    val watering: String?,
    val sunlight: List<String?>?,
    val soil: List<String?>?,
    val maintenance: String?,
    @SerializedName("care_level") val nivelDeCuidado: String?,
    val id: Int? = null,
    @SerializedName("scientific_name") val nomesCientificos: List<String?>? = null
) {
    val temOrientacoes: Boolean
        get() = !watering.isNullOrBlank() || !maintenance.isNullOrBlank() ||
            !nivelDeCuidado.isNullOrBlank() || sunlight.orEmpty().any { !it.isNullOrBlank() } ||
            soil.orEmpty().any { !it.isNullOrBlank() }
}
