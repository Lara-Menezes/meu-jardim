package com.example.meujardim.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PlantNetApiTest {
    @Test
    fun `envia foto e orgao no multipart com opcoes na query`() = runBlocking {
        val chamadas = mutableListOf<Request>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            chamadas.add(request)
            okhttp3.Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"results": []}""".toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("https://my-api.plantnet.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PlantNetApi::class.java)

        val foto = MultipartBody.Part.createFormData(
            "images", "planta.jpg", byteArrayOf(1, 2, 3).toRequestBody("image/jpeg".toMediaType())
        )
        val resposta = api.identificar("chave-de-teste", foto, "auto".toRequestBody("text/plain".toMediaType()))

        val request = chamadas.single()
        val corpo = request.body as MultipartBody
        assertTrue(resposta.isSuccessful)
        assertEquals("POST", request.method)
        assertEquals("/v2/identify/all", request.url.encodedPath)
        assertEquals("chave-de-teste", request.url.queryParameter("api-key"))
        assertEquals("true", request.url.queryParameter("include-related-images"))
        assertEquals("pt", request.url.queryParameter("lang"))
        assertEquals("5", request.url.queryParameter("nb-results"))
        assertEquals("multipart/form-data", corpo.type.toString())
        assertEquals(2, corpo.parts.size)
        assertEquals("form-data; name=\"images\"; filename=\"planta.jpg\"", corpo.part(0).headers?.get("Content-Disposition"))
        assertEquals("image/jpeg", corpo.part(0).body.contentType().toString())
        assertEquals("form-data; name=\"organs\"", corpo.part(1).headers?.get("Content-Disposition"))
        val buffer = Buffer()
        corpo.part(1).body.writeTo(buffer)
        assertEquals("auto", buffer.readUtf8())
    }
}
