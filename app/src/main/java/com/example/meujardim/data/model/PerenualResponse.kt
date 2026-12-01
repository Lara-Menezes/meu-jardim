package com.example.meujardim.data.model

import com.google.gson.annotations.SerializedName

internal data class PerenualLista(val data: List<PerenualEspecie?>?)

internal data class PerenualEspecie(
    val id: Int?,
    @SerializedName("scientific_name") val nomesCientificos: List<String?>?
)

internal data class PerenualCuidados(
    val watering: String?,
    val sunlight: List<String?>?,
    val soil: List<String?>?,
    val maintenance: String?,
    @SerializedName("care_level") val nivelDeCuidado: String?
) {
    val temOrientacoes: Boolean
        get() = !watering.isNullOrBlank() || !maintenance.isNullOrBlank() ||
            !nivelDeCuidado.isNullOrBlank() || sunlight.orEmpty().any { !it.isNullOrBlank() } ||
            soil.orEmpty().any { !it.isNullOrBlank() }
}
