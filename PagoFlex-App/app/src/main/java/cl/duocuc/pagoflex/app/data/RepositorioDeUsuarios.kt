package cl.duocuc.pagoflex.app.data

import cl.duocuc.pagoflex.app.data.remote.ActualizarPerfilRequest
import cl.duocuc.pagoflex.app.data.remote.CambiarClaveRequest
import cl.duocuc.pagoflex.app.data.remote.FotoDatos
import cl.duocuc.pagoflex.app.data.remote.LoginRequest
import cl.duocuc.pagoflex.app.data.remote.RegistroRequest
import cl.duocuc.pagoflex.app.data.remote.RetrofitClient
import cl.duocuc.pagoflex.app.data.remote.UsuarioApi
import cl.duocuc.pagoflex.app.data.remote.UsuarioResponse
import cl.duocuc.pagoflex.app.data.remote.aUsuario
import cl.duocuc.pagoflex.app.model.ReglasDeNegocio
import cl.duocuc.pagoflex.app.model.RolUsuario
import cl.duocuc.pagoflex.app.model.Usuario
import retrofit2.HttpException

class RepositorioDeUsuarios(private val apiDePrueba: UsuarioApi? = null) {

    private val api: UsuarioApi get() = apiDePrueba ?: RetrofitClient.usuarioApi

    suspend fun iniciarSesion(correo: String, clave: String): Usuario =
        llamarApi { api.iniciarSesion(LoginRequest(correo.trim().lowercase(), clave)) }.aUsuario()

    suspend fun registrar(nombre: String, rut: String, correo: String, telefono: String, clave: String): Usuario {
        val datos = RegistroRequest(
            nombre.trim(), ReglasDeNegocio.formatearRut(rut), correo.trim().lowercase(), telefono.trim().ifBlank { null }, clave
        )
        return llamarApi { api.registrar(datos) }.aUsuario()
    }

    suspend fun crearPersona(nombre: String, rut: String, correo: String, telefono: String): Usuario {
        val datos = UsuarioResponse(
            0, ReglasDeNegocio.formatearRut(rut), nombre.trim(), correo.trim().lowercase(), telefono.trim(), RolUsuario.USUARIO
        )
        return llamarApi { api.crearPersona(datos) }.aUsuario()
    }

    suspend fun buscarPorRut(rut: String): Usuario? = llamarApi {
        try {
            api.buscarPorRut(ReglasDeNegocio.formatearRut(rut))
        } catch (e: HttpException) {
            if (e.code() == 404) null else throw e
        }
    }?.aUsuario()

    suspend fun cambiarClave(idUsuario: Long, actual: String, nueva: String) =
        llamarApi { api.cambiarClave(idUsuario, CambiarClaveRequest(actual, nueva)) }

    suspend fun actualizarPerfil(idUsuario: Long, nombre: String, rut: String, correo: String, telefono: String, clave: String): Usuario {
        val datos = ActualizarPerfilRequest(
            nombre.trim(), ReglasDeNegocio.formatearRut(rut), correo.trim().lowercase(), telefono.trim().ifBlank { null }, clave
        )
        return llamarApi { api.actualizarPerfil(idUsuario, datos) }.aUsuario()
    }

    suspend fun obtenerFoto(idUsuario: Long): String? = llamarApi {
        try {
            api.obtenerFoto(idUsuario).imagen
        } catch (e: HttpException) {
            if (e.code() == 404) null else throw e
        }
    }

    suspend fun guardarFoto(idUsuario: Long, imagen: String) = llamarApi { api.guardarFoto(idUsuario, FotoDatos(imagen)) }

    suspend fun borrarFoto(idUsuario: Long) = llamarApi { api.borrarFoto(idUsuario) }
}
