package cl.duocuc.pagoflex.app.data

import cl.duocuc.pagoflex.app.data.remote.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

fun errorDelServidor(codigo: Int, mensaje: String?): HttpException {
    val cuerpo = if (mensaje == null) "" else "{\"status\":$codigo,\"message\":\"$mensaje\"}"
    return HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))
}

class UsuarioApiFalsa : UsuarioApi {
    val camila = UsuarioResponse(1, "15.834.207-3", "Camila Rojas", "crojas@correo.ejemplo", null, 2)
    var sinConexion = false
    var ultimoLogin: LoginRequest? = null
    var ultimoRegistro: RegistroRequest? = null
    var ultimoPerfil: ActualizarPerfilRequest? = null
    var fotoGuardada: String? = null

    override suspend fun iniciarSesion(datos: LoginRequest): UsuarioResponse {
        if (sinConexion) throw IOException("Servidor apagado")
        ultimoLogin = datos
        if (datos.clave != "pago123") throw errorDelServidor(401, "Correo o contraseña incorrectos")
        return camila
    }

    override suspend fun registrar(datos: RegistroRequest): UsuarioResponse {
        ultimoRegistro = datos
        return camila.copy(id = 30, rut = datos.rut, nombre = datos.nombre, correo = datos.correo)
    }

    override suspend fun buscarPorRut(rut: String): UsuarioResponse {
        if (rut == camila.rut) return camila
        throw errorDelServidor(404, null)
    }

    override suspend fun crearPersona(datos: UsuarioResponse): UsuarioResponse = TODO()

    override suspend fun cambiarClave(id: Long, datos: CambiarClaveRequest) = TODO()

    override suspend fun actualizarPerfil(id: Long, datos: ActualizarPerfilRequest): UsuarioResponse {
        if (datos.clave != "pago123") throw errorDelServidor(400, "La contraseña actual no es correcta")
        ultimoPerfil = datos
        return camila.copy(rut = datos.rut, nombre = datos.nombre, correo = datos.correo, telefono = datos.telefono)
    }

    override suspend fun obtenerFoto(id: Long): FotoDatos = FotoDatos(fotoGuardada ?: throw errorDelServidor(404, null))

    override suspend fun guardarFoto(id: Long, datos: FotoDatos) {
        fotoGuardada = datos.imagen
    }

    override suspend fun borrarFoto(id: Long) {
        fotoGuardada = null
    }
}

class CompromisoApiFalsa : CompromisoApi {
    var ultimoPago: NuevoPagoRequest? = null
    var ultimoReporte: NuevoReporteRequest? = null

    val arriendo = CompromisoResponse(
        101, "CP-2026-0101", 1, "Camila Rojas", "15.834.207-3", 8, "Plaza Oriente", 7500,
        "Arriendo octubre", 10, 12, 520000, "2026-10-10", "PENDIENTE", null
    )
    val cuotaVencida = arriendo.copy(id = 102, folio = "CP-2026-0102", concepto = "Arriendo septiembre", numeroCuota = 9, vencimiento = "2026-09-10")

    override suspend fun compromisosDeUsuario(idUsuario: Long) = listOf(arriendo, cuotaVencida)

    override suspend fun pagar(datos: NuevoPagoRequest): PagoResponse {
        ultimoPago = datos
        return PagoResponse(
            454, "CPR-000454", datos.idCompromiso, datos.fecha, 520000, datos.recargo, 520000 + datos.recargo,
            datos.medio, "App", "CP-2026-0102", "Arriendo septiembre", null, null, "2026-09-10",
            "Plaza Oriente", "Camila Rojas", "15.834.207-3"
        )
    }

    override suspend fun reportesDeUsuario(idUsuario: Long) = listOf(
        ReporteResponse(11, "REP-0011", 101, "CP-2026-0101", "Arriendo octubre", "Plaza Oriente", "Camila Rojas",
            "Otro", "texto", "2026-10-03 09:30", "EN_GESTION", 10, "Daniela Ortiz", null, null)
    )

    override suspend fun crearReporte(datos: NuevoReporteRequest): ReporteResponse {
        ultimoReporte = datos
        return reportesDeUsuario(1).first().copy(estado = "ABIERTO", motivo = datos.motivo, comentario = datos.comentario)
    }

    override suspend fun listarEmpresas(): List<EmpresaResponse> = TODO()
    override suspend fun listarCompromisos(): List<CompromisoResponse> = TODO()
    override suspend fun registrarCompromiso(datos: NuevoCompromisoRequest): CompromisoResponse = TODO()
    override suspend fun anularCompromiso(id: Long, datos: AnularRequest): CompromisoResponse = TODO()
    override suspend fun actualizarDatosUsuario(idUsuario: Long, datos: DatosUsuarioRequest) = TODO()
    override suspend fun listarPagos(): List<PagoResponse> = TODO()
    override suspend fun pagosDeUsuario(idUsuario: Long): List<PagoResponse> = TODO()
    override suspend fun listarReportes(): List<ReporteResponse> = TODO()
    override suspend fun tomarReporte(id: Long, datos: TomarReporteRequest): ReporteResponse = TODO()
    override suspend fun resolverReporte(id: Long, datos: ResolverReporteRequest): ReporteResponse = TODO()
    override suspend fun logrosDeUsuario(idUsuario: Long): List<LogroDatos> = TODO()
    override suspend fun otorgarLogro(datos: LogroDatos) = TODO()
}
