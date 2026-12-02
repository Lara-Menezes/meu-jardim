package com.example.meujardim.data.remote

import com.example.meujardim.data.model.DadosPlantaJardim
import com.example.meujardim.data.model.PlantaJardim
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface JardimApi {
    @GET("plantas")
    suspend fun listarPlantas(): Response<List<PlantaJardim?>>

    @GET("plantas/{id}")
    suspend fun buscarPlantaPorId(@Path("id") id: String): Response<PlantaJardim>

    @POST("plantas")
    suspend fun cadastrarPlanta(@Body planta: DadosPlantaJardim): Response<PlantaJardim>

    @PUT("plantas/{id}")
    suspend fun atualizarPlanta(
        @Path("id") id: String,
        @Body planta: DadosPlantaJardim
    ): Response<PlantaJardim>

    @DELETE("plantas/{id}")
    suspend fun excluirPlanta(@Path("id") id: String): Response<PlantaJardim>
}
