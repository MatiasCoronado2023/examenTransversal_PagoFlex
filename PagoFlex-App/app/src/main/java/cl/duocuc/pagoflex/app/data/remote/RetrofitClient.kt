package cl.duocuc.pagoflex.app.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    const val SERVIDOR_EMULADOR = "10.0.2.2:8081"

    private val cliente = OkHttpClient.Builder()
        .addInterceptor { cadena ->
            val peticion = cadena.request().newBuilder()
                .header("ngrok-skip-browser-warning", "true")
                .build()
            cadena.proceed(peticion)
        }
        .build()

    var servidor = SERVIDOR_EMULADOR
        private set

    private var retrofit = crear(armarUrl(SERVIDOR_EMULADOR))

    var usuarioApi: UsuarioApi = retrofit.create(UsuarioApi::class.java)
        private set

    var compromisoApi: CompromisoApi = retrofit.create(CompromisoApi::class.java)
        private set

    fun cambiarServidor(texto: String): Boolean {
        val nuevo = try {
            crear(armarUrl(texto))
        } catch (e: IllegalArgumentException) {
            return false
        }
        retrofit = nuevo
        servidor = texto.trim().removeSuffix("/")
        usuarioApi = nuevo.create(UsuarioApi::class.java)
        compromisoApi = nuevo.create(CompromisoApi::class.java)
        return true
    }

    fun armarUrl(texto: String): String {
        val limpio = texto.trim().removeSuffix("/")
        val conProtocolo = when {
            limpio.startsWith("http://") || limpio.startsWith("https://") -> limpio
            limpio.contains(":") -> "http://$limpio"
            else -> "https://$limpio"
        }
        return "$conProtocolo/"
    }

    private fun crear(url: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(url)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
