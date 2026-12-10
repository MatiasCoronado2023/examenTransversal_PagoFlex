package cl.duocuc.pagoflex.app.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import retrofit2.HttpException
import java.io.IOException

suspend fun <T> llamarApi(peticion: suspend () -> T): T = try {
    peticion()
} catch (e: HttpException) {
    throw Exception(mensajeDelServidor(e))
} catch (e: IOException) {
    throw Exception("No se pudo conectar con el servidor")
}

private fun mensajeDelServidor(e: HttpException): String {
    val cuerpo = e.response()?.errorBody()?.string() ?: ""
    val mensaje = try {
        Gson().fromJson(cuerpo, JsonObject::class.java)?.get("message")?.asString ?: ""
    } catch (ex: Exception) {
        ""
    }
    return mensaje.ifBlank { "Error del servidor (${e.code()})" }
}
