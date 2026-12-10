package cl.duocuc.pagoflex.app.data.remote

import cl.duocuc.pagoflex.app.model.Compromiso
import cl.duocuc.pagoflex.app.model.Empresa
import cl.duocuc.pagoflex.app.model.EstadoReporte
import cl.duocuc.pagoflex.app.model.LogroObtenido
import cl.duocuc.pagoflex.app.model.Pago
import cl.duocuc.pagoflex.app.model.Reporte
import cl.duocuc.pagoflex.app.model.Usuario
import java.time.LocalDate

data class LoginRequest(val correo: String, val clave: String)

data class RegistroRequest(val nombre: String, val rut: String, val correo: String, val telefono: String?, val clave: String)

data class CambiarClaveRequest(val actual: String, val nueva: String)

data class ActualizarPerfilRequest(val nombre: String, val rut: String, val correo: String, val telefono: String?, val clave: String)

data class FotoDatos(val imagen: String)

data class DatosUsuarioRequest(val nombre: String, val rut: String)

data class UsuarioResponse(
    val id: Long, val rut: String, val nombre: String, val correo: String, val telefono: String?, val rolId: Long
)

data class EmpresaResponse(val id: Long, val nombre: String, val recargo: Int)

data class CompromisoResponse(
    val id: Long, val folio: String, val idUsuario: Long, val nombreUsuario: String, val rutUsuario: String,
    val idEmpresa: Long, val empresa: String, val recargoEmpresa: Int, val concepto: String,
    val numeroCuota: Int?, val totalCuotas: Int?, val monto: Int, val vencimiento: String,
    val estado: String, val motivoAnulacion: String?
)

data class NuevoCompromisoRequest(
    val idUsuario: Long, val nombreUsuario: String, val rutUsuario: String, val idEmpresa: Long,
    val concepto: String, val numeroCuota: Int?, val totalCuotas: Int?, val monto: Int,
    val vencimiento: String, val idAdmin: Long, val fecha: String
)

data class AnularRequest(val motivo: String, val idAdmin: Long, val fecha: String)

data class PagoResponse(
    val id: Long, val numeroComprobante: String, val idCompromiso: Long, val fechaHora: String,
    val montoOriginal: Int, val recargo: Int, val total: Int, val medio: String, val canal: String,
    val folio: String, val concepto: String, val numeroCuota: Int?, val totalCuotas: Int?,
    val vencimiento: String, val empresa: String, val pagador: String, val rutPagador: String
)

data class NuevoPagoRequest(val idCompromiso: Long, val medio: String, val recargo: Int, val fecha: String)

data class ReporteResponse(
    val id: Long, val numero: String, val idCompromiso: Long, val folio: String, val concepto: String,
    val empresa: String, val nombreUsuario: String, val motivo: String, val comentario: String?,
    val fecha: String, val estado: String, val idAdmin: Long?, val nombreAdmin: String?,
    val respuesta: String?, val fechaResolucion: String?
)

data class NuevoReporteRequest(val idCompromiso: Long, val motivo: String, val comentario: String?, val fecha: String)

data class TomarReporteRequest(val idAdmin: Long, val nombreAdmin: String, val fecha: String)

data class ResolverReporteRequest(
    val idAdmin: Long, val respuesta: String, val anular: Boolean, val motivoAnulacion: String?, val fecha: String
)

data class LogroDatos(val idUsuario: Long, val nombre: String, val fecha: String)

fun UsuarioResponse.aUsuario() = Usuario(id, rut, nombre, correo, telefono, rolId)

fun EmpresaResponse.aEmpresa() = Empresa(id, nombre, recargo)

fun CompromisoResponse.aCompromiso() = Compromiso(
    id, folio, idUsuario, nombreUsuario, rutUsuario, idEmpresa, empresa, recargoEmpresa, concepto,
    numeroCuota, totalCuotas, monto, LocalDate.parse(vencimiento), estado, motivoAnulacion
)

fun PagoResponse.aPago() = Pago(
    id, numeroComprobante, idCompromiso, fechaHora, montoOriginal, recargo, total, medio, canal, folio, concepto,
    if (numeroCuota != null && totalCuotas != null) "$numeroCuota de $totalCuotas" else null,
    LocalDate.parse(vencimiento), empresa, pagador, rutPagador
)

fun ReporteResponse.aReporte() = Reporte(
    id, numero, idCompromiso, folio, concepto, empresa, nombreUsuario, motivo, comentario, fecha,
    EstadoReporte.valueOf(estado), idAdmin, nombreAdmin, respuesta, fechaResolucion
)

fun LogroDatos.aLogro() = LogroObtenido(nombre, fecha)
