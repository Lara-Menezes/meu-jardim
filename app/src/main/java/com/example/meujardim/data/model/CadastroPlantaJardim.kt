package com.example.meujardim.data.model

import java.time.Instant

internal fun PlantNetResult.dadosParaJardim(): DadosPlantaJardim {
    val especie = species
    val referencia = imagem
    return DadosPlantaJardim(
        nomePopular = especie?.commonNames?.firstOrNull { !it.isNullOrBlank() },
        nomeCientifico = especie?.nomeCientifico,
        nomeCientificoSemAutor = especie?.nomeParaConsulta,
        genero = especie?.genus?.nome,
        familia = especie?.family?.nome,
        urlImagem = referencia?.url?.preferida,
        autorImagem = referencia?.author,
        licencaImagem = referencia?.license
    )
}

internal fun DadosPlantaJardim.prepararCadastro(
    cuidados: PerenualCuidados?,
    apelido: String,
    localizacao: String,
    observacoes: String,
    agora: Instant
): DadosPlantaJardim = copy(
    rega = cuidados?.watering?.takeUnless(String::isBlank),
    iluminacao = cuidados?.sunlight.comoTexto(),
    solo = cuidados?.soil.comoTexto(),
    manutencao = cuidados?.maintenance?.takeUnless(String::isBlank),
    nivelDeCuidado = cuidados?.nivelDeCuidado?.takeUnless(String::isBlank),
    apelido = apelido.trim().takeUnless(String::isEmpty),
    localizacao = localizacao.trim().takeUnless(String::isEmpty),
    observacoes = observacoes.trim().takeUnless(String::isEmpty),
    posicaoJardim = -1,
    dataCadastro = agora.toString(),
    dataUltimaRega = ""
)

private fun List<String?>?.comoTexto(): String? = orEmpty().filterNotNull()
    .filterNot(String::isBlank)
    .joinToString(", ")
    .takeUnless(String::isEmpty)

// O Gson omite propriedades nulas. O cadastro envia strings vazias para evitar valores padrão do MockAPI.
internal fun DadosPlantaJardim.comTextosDeCadastro(): DadosPlantaJardim = copy(
    nomePopular = nomePopular.orEmpty(),
    nomeCientifico = nomeCientifico.orEmpty(),
    nomeCientificoSemAutor = nomeCientificoSemAutor.orEmpty(),
    genero = genero.orEmpty(),
    familia = familia.orEmpty(),
    urlImagem = urlImagem.orEmpty(),
    autorImagem = autorImagem.orEmpty(),
    licencaImagem = licencaImagem.orEmpty(),
    rega = rega.orEmpty(),
    iluminacao = iluminacao.orEmpty(),
    solo = solo.orEmpty(),
    manutencao = manutencao.orEmpty(),
    nivelDeCuidado = nivelDeCuidado.orEmpty(),
    apelido = apelido.orEmpty(),
    localizacao = localizacao.orEmpty(),
    observacoes = observacoes.orEmpty(),
    dataCadastro = dataCadastro.orEmpty(),
    dataUltimaRega = dataUltimaRega.orEmpty()
)
