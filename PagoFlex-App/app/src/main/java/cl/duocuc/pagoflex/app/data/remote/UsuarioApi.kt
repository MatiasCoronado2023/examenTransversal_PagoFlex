package cl.duocuc.pagoflex.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface UsuarioApi {

    @POST("api/usuarios/login")
    suspend fun iniciarSesion(@Body datos: LoginRequest): UsuarioResponse

    @POST("api/usuarios/registro")
    suspend fun registrar(@Body datos: RegistroRequest): UsuarioResponse

    @POST("api/usuarios/persona")
    suspend fun crearPersona(@Body datos: UsuarioResponse): UsuarioResponse

    @GET("api/usuarios/buscar")
    suspend fun buscarPorRut(@Query("rut") rut: String): UsuarioResponse

    @PUT("api/usuarios/{id}/clave")
    suspend fun cambiarClave(@Path("id") id: Long, @Body datos: CambiarClaveRequest)

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body datos: ActualizarPerfilRequest): UsuarioResponse

    @GET("api/usuarios/{id}/foto")
    suspend fun obtenerFoto(@Path("id") id: Long): FotoDatos

    @PUT("api/usuarios/{id}/foto")
    suspend fun guardarFoto(@Path("id") id: Long, @Body datos: FotoDatos)

    @DELETE("api/usuarios/{id}/foto")
    suspend fun borrarFoto(@Path("id") id: Long)
}
