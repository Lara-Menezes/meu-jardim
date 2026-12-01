package com.example.meujardim.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

internal object JardimRetrofit {
    const val URL_BASE = "https://6b0f43ad9c7de9cee4074f8f.mockapi.io/api/v1/"

    val api: JardimApi by lazy {
        val client = OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()

        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JardimApi::class.java)
    }
}
