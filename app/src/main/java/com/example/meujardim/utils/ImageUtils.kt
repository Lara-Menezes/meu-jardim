package com.example.meujardim.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

class FotoInvalida : IOException()
class FotoMuitoGrande : IOException()

class ImageUtils(private val context: Context) {
    private val capturas get() = File(context.cacheDir, "capturas")

    fun criarCaptura(): String {
        capturas.mkdirs()
        return File.createTempFile("foto-", ".jpg", capturas).name
    }

    fun uriCaptura(nome: String): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fotos", File(capturas, nome))

    fun apagarCaptura(nome: String) {
        File(capturas, nome).delete()
    }

    // O repositório executa este bloco em IO. O MIME do envio corresponde ao JPEG gerado.
    suspend fun <T> comFotoMultipart(uri: Uri, enviar: suspend (MultipartBody.Part) -> T): T {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)
        if (mime != null && !mime.startsWith("image/") && mime != "application/octet-stream") {
            throw FotoInvalida()
        }
        val bitmap = try {
            val tamanho = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1
            if (tamanho > LIMITE_BYTES) throw FotoMuitoGrande()
            // ImageDecoder aplica a orientação EXIF e limita a resolução na decodificação.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val largura = info.size.width
                val altura = info.size.height
                val maiorLado = maxOf(largura, altura)
                if (maiorLado > 2048) {
                    val escala = 2048.0 / maiorLado
                    decoder.setTargetSize(
                        (largura * escala).roundToInt().coerceAtLeast(1),
                        (altura * escala).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } catch (erro: FotoMuitoGrande) {
            throw erro
        } catch (_: IOException) {
            throw FotoInvalida()
        } catch (_: IllegalArgumentException) {
            throw FotoInvalida()
        }

        var temporario: File? = null
        try {
            val arquivo = try {
                File.createTempFile("plantnet-", ".jpg", context.cacheDir).also { temporario = it }
                    .apply {
                        outputStream().use {
                            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) throw FotoInvalida()
                        }
                    }
            } finally {
                bitmap.recycle()
            }
            if (arquivo.length() > LIMITE_BYTES) throw FotoMuitoGrande()
            val corpo = arquivo.asRequestBody("image/jpeg".toMediaType())
            return enviar(MultipartBody.Part.createFormData("images", "planta.jpg", corpo))
        } finally {
            temporario?.delete()
        }
    }

    private companion object {
        const val LIMITE_BYTES = 50_000_000L
    }
}
