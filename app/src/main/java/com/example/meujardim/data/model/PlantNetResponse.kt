package com.example.meujardim.data.model

data class PlantNetResponse(val results: List<PlantNetResult?>?) {
    fun melhoresResultados() = results.orEmpty().filterNotNull()
        .filter { it.species?.nomeCientifico != null && it.score?.let { score -> score in 0.0..1.0 } == true }
        .sortedByDescending { it.score }
        .take(5)
}

data class PlantNetResult(val score: Double?, val species: Species?, val images: List<RelatedImage?>?) {
    val imagem get() = images.orEmpty().firstOrNull { it?.url?.preferida != null }
}

data class Species(
    val scientificName: String?,
    val scientificNameWithoutAuthor: String?,
    val commonNames: List<String?>?,
    val genus: Taxon?,
    val family: Taxon?
) {
    val nomeCientifico get() = scientificName?.takeIf { it.isNotBlank() } ?: nomeParaConsulta
    val nomeParaConsulta get() = scientificNameWithoutAuthor?.takeIf { it.isNotBlank() }
    val nomePopular get() = commonNames.orEmpty().firstOrNull { !it.isNullOrBlank() } ?: nomeCientifico
}

data class Taxon(val scientificName: String?, val scientificNameWithoutAuthor: String?) {
    val nome get() = scientificNameWithoutAuthor?.takeIf { it.isNotBlank() }
        ?: scientificName?.takeIf { it.isNotBlank() }
}

data class RelatedImage(val url: ImageUrls?, val author: String?, val license: String?)

data class ImageUrls(val o: String?, val m: String?, val s: String?) {
    val preferida get() = listOf(m, o, s).firstOrNull { it?.startsWith("https://") == true }
}
