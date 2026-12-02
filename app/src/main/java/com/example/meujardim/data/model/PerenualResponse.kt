package com.example.meujardim.data.model

import com.google.gson.annotations.SerializedName


// representa a resposta da busca. Guarda a lista de espécies
// em data e o número da última página em ultimaPagina.
internal data class PerenualLista(
    val data: List<PerenualEspecie?>?,
    @SerializedName("last_page") val ultimaPagina: Int? = null
)

// representa cada item da busca. Guarda o ID e os nomes
// científicos, além de cultivar, subespécie e variedade, quando disponíveis.
internal data class PerenualEspecie(
    val id: Int?,
    @SerializedName("scientific_name") val nomesCientificos: List<String?>?,
    val cultivar: String? = null,
    val subspecies: String? = null,
    val variety: String? = null
)

// representa os detalhes de cuidado de uma planta, como rega, luz solar, solo,
//  manutenção e nível de cuidado. A propriedade temOrientacoes indica se pelo menos um desses
//  campos tem conteúdo.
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
