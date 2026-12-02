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

// Define as chamadas GET à API da Perenual.
// [buscar] pesquisa espécies por termo e página.
//  [consultar] obtém as informações de cuidado de uma espécie pelo ID.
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


// Configura o Retrofit com o endereço da Perenual, o cliente OkHttp
// e o Gson para converter as respostas JSON nos modelos do app.
// A implementação de [PerenualApi] é criada no primeiro acesso a [api]
// e reutilizada nos acessos seguintes.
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
