package com.example.meujardim.data.remote

import com.example.meujardim.data.model.PerenualCuidados
import com.example.meujardim.data.model.PerenualLista
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

internal interface PerenualApi {
    @GET("api/v2/species-list")
    suspend fun buscar(
        @Query("key") chave: String,
        @Query("q") termo: String,
        @Query("page") pagina: Int = 1
    ): Response<PerenualLista>

    @GET("api/v2/species/details/{id}")
    suspend fun consultar(
        @Path("id") id: Int,
        @Query("key") chave: String
    ): Response<PerenualCuidados>
}

internal object PerenualRetrofit {
    val api: PerenualApi by lazy {
        val client = OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()

        Retrofit.Builder()
            .baseUrl("https://perenual.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PerenualApi::class.java)
    }
}
