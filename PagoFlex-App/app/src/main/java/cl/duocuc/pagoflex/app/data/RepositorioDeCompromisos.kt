package cl.duocuc.pagoflex.app.data

import cl.duocuc.pagoflex.app.data.remote.AnularRequest
import cl.duocuc.pagoflex.app.data.remote.CompromisoApi
import cl.duocuc.pagoflex.app.data.remote.DatosUsuarioRequest
import cl.duocuc.pagoflex.app.data.remote.LogroDatos
import cl.duocuc.pagoflex.app.data.remote.NuevoCompromisoRequest
import cl.duocuc.pagoflex.app.data.remote.NuevoPagoRequest
import cl.duocuc.pagoflex.app.data.remote.NuevoReporteRequest
import cl.duocuc.pagoflex.app.data.remote.ResolverReporteRequest
import cl.duocuc.pagoflex.app.data.remote.RetrofitClient
import cl.duocuc.pagoflex.app.data.remote.TomarReporteRequest
import cl.duocuc.pagoflex.app.data.remote.aCompromiso
import cl.duocuc.pagoflex.app.data.remote.aEmpresa
import cl.duocuc.pagoflex.app.data.remote.aLogro
import cl.duocuc.pagoflex.app.data.remote.aPago
import cl.duocuc.pagoflex.app.data.remote.aReporte
import cl.duocuc.pagoflex.app.model.Compromiso
import cl.duocuc.pagoflex.app.model.Empresa
import cl.duocuc.pagoflex.app.model.LogroObtenido
import cl.duocuc.pagoflex.app.model.Pago
import cl.duocuc.pagoflex.app.model.ReglasDeNegocio
import cl.duocuc.pagoflex.app.model.Reporte
import cl.duocuc.pagoflex.app.model.Usuario
import java.time.LocalDate

class RepositorioDeCompromisos(private val apiDePrueba: CompromisoApi? = null) {

    private val api: CompromisoApi get() = apiDePrueba ?: RetrofitClient.compromisoApi

    suspend fun listarEmpresas(): List<Empresa> = llamarApi { api.listarEmpresas() }.map { it.aEmpresa() }

    suspend fun listarCompromisos(): List<Compromiso> = llamarApi { api.listarCompromisos() }.map { it.aCompromiso() }

    suspend fun compromisosDeUsuario(idUsuario: Long): List<Compromiso> =
        llamarApi { api.compromisosDeUsuario(idUsuario) }.map { it.aCompromiso() }

    suspend fun registrarCompromiso(
        persona: Usuario, idEmpresa: Long, concepto: String, numeroCuota: Int?, totalCuotas: Int?,
        monto: Int, vencimiento: LocalDate, idAdmin: Long
    ): Compromiso {
        val datos = NuevoCompromisoRequest(
            persona.id, persona.nombre, persona.rut, idEmpresa, concepto.trim(), numeroCuota, totalCuotas, monto,
            vencimiento.toString(), idAdmin, ReglasDeNegocio.ahora()
        )
        return llamarApi { api.registrarCompromiso(datos) }.aCompromiso()
    }

    suspend fun anularCompromiso(idCompromiso: Long, motivo: String, idAdmin: Long): Compromiso =
        llamarApi { api.anularCompromiso(idCompromiso, AnularRequest(motivo, idAdmin, ReglasDeNegocio.ahora())) }.aCompromiso()

    suspend fun actualizarDatosUsuario(idUsuario: Long, nombre: String, rut: String) =
        llamarApi { api.actualizarDatosUsuario(idUsuario, DatosUsuarioRequest(nombre.trim(), ReglasDeNegocio.formatearRut(rut))) }

    suspend fun listarPagos(): List<Pago> = llamarApi { api.listarPagos() }.map { it.aPago() }

    suspend fun pagosDeUsuario(idUsuario: Long): List<Pago> = llamarApi { api.pagosDeUsuario(idUsuario) }.map { it.aPago() }

    suspend fun pagar(c: Compromiso, medio: String): Pago =
        llamarApi { api.pagar(NuevoPagoRequest(c.id, medio, c.recargo, ReglasDeNegocio.ahora())) }.aPago()

    suspend fun listarReportes(): List<Reporte> = llamarApi { api.listarReportes() }.map { it.aReporte() }

    suspend fun reportesDeUsuario(idUsuario: Long): List<Reporte> =
        llamarApi { api.reportesDeUsuario(idUsuario) }.map { it.aReporte() }

    suspend fun crearReporte(idCompromiso: Long, motivo: String, comentario: String): Reporte {
        val datos = NuevoReporteRequest(idCompromiso, motivo, comentario.trim().ifBlank { null }, ReglasDeNegocio.ahora())
        return llamarApi { api.crearReporte(datos) }.aReporte()
    }

    suspend fun tomarReporte(idReporte: Long, admin: Usuario): Reporte =
        llamarApi { api.tomarReporte(idReporte, TomarReporteRequest(admin.id, admin.nombre, ReglasDeNegocio.ahora())) }.aReporte()

    suspend fun resolverReporte(idReporte: Long, idAdmin: Long, respuesta: String, anular: Boolean, motivo: String?): Reporte {
        val datos = ResolverReporteRequest(idAdmin, respuesta.trim(), anular, motivo, ReglasDeNegocio.ahora())
        return llamarApi { api.resolverReporte(idReporte, datos) }.aReporte()
    }

    suspend fun logrosDeUsuario(idUsuario: Long): List<LogroObtenido> =
        llamarApi { api.logrosDeUsuario(idUsuario) }.map { it.aLogro() }

    suspend fun otorgarLogro(idUsuario: Long, nombre: String) =
        llamarApi { api.otorgarLogro(LogroDatos(idUsuario, nombre, ReglasDeNegocio.ahora())) }
}
