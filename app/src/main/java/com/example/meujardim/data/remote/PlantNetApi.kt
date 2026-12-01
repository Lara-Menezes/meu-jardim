package com.example.meujardim.data.remote

import com.example.meujardim.data.model.PlantNetResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface PlantNetApi {
    // A foto e o órgão ficam no formulário. A chave e as opções ficam na query.
    @Multipart
    @POST("v2/identify/all")
    suspend fun identificar(
        @Query("api-key") apiKey: String,
        @Part foto: MultipartBody.Part,
        @Part("organs") orgao: RequestBody,
        @Query("include-related-images") incluirImagens: Boolean = true,
        @Query("lang") idioma: String = "pt",
        @Query("nb-results") limite: Int = 5
    ): Response<PlantNetResponse>
}
