package cl.duocuc.pagoflex.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duocuc.pagoflex.app.data.RepositorioDeCompromisos
import cl.duocuc.pagoflex.app.data.RepositorioDeUsuarios
import cl.duocuc.pagoflex.app.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ResumenCobranza(
    val pagados: Int, val pendientes: Int, val vencidos: Int, val enRevision: Int, val anulados: Int,
    val recaudado: Long, val tasa: Double?
)

data class DatosDelAdministrador(
    val compromisos: List<Compromiso> = emptyList(), val reportes: List<Reporte> = emptyList(),
    val pagos: List<Pago> = emptyList(), val empresas: List<Empresa> = emptyList(), val error: String? = null
)

class ControlDelAdministrador(application: Application) : AndroidViewModel(application) {
    private val compromisosRepo = RepositorioDeCompromisos()
    private val usuariosRepo = RepositorioDeUsuarios()

    private val _datos = MutableStateFlow(DatosDelAdministrador())
    val datos: StateFlow<DatosDelAdministrador> = _datos.asStateFlow()

    private var idsPagosConocidos: Set<Long>? = null

    private val _pagosNuevos = MutableStateFlow<Set<Long>>(emptySet())
    val pagosNuevos: StateFlow<Set<Long>> = _pagosNuevos.asStateFlow()

    private val _avisoPago = MutableStateFlow<Pago?>(null)
    val avisoPago: StateFlow<Pago?> = _avisoPago.asStateFlow()

    fun cargar() {
        viewModelScope.launch { recargar() }
    }

    fun actualizarCadaRato(): Flow<Unit> = flow {
        while (true) {
            delay(10_000)
            recargar()
        }
    }

    suspend fun actualizarAhora() {
        recargar()
    }

    fun cerrarAvisoPago() {
        _avisoPago.value = null
    }

    private suspend fun recargar() {
        try {
            val compromisos = compromisosRepo.listarCompromisos()
            val reportes = compromisosRepo.listarReportes()
            val pagos = compromisosRepo.listarPagos()
            val empresas = compromisosRepo.listarEmpresas()
            revisarPagosNuevos(pagos)
            _datos.value = DatosDelAdministrador(compromisos, reportes, pagos, empresas)
        } catch (e: Exception) {
            _datos.value = _datos.value.copy(error = e.message)
        }
    }

    private fun revisarPagosNuevos(pagos: List<Pago>) {
        val conocidos = idsPagosConocidos
        if (conocidos != null) {
            val nuevos = pagos.filter { it.id !in conocidos }
            if (nuevos.isNotEmpty()) {
                _pagosNuevos.value = _pagosNuevos.value + nuevos.map { it.id }
                _avisoPago.value = nuevos.maxByOrNull { it.fechaHora }
            }
        }
        idsPagosConocidos = pagos.map { it.id }.toSet()
    }

    fun pagosRecientes(d: DatosDelAdministrador): List<Pago> = d.pagos.sortedByDescending { it.fechaHora }.take(5)

    fun resumen(d: DatosDelAdministrador): ResumenCobranza {
        val delMes = d.compromisos.filter { it.vencimiento.year == ReglasDeNegocio.HOY.year && it.vencimiento.month == ReglasDeNegocio.HOY.month }
        fun cantidad(estado: EstadoCompromiso) = delMes.count { it.estado == estado }
        val pagados = cantidad(EstadoCompromiso.PAGADO)
        val anulados = cantidad(EstadoCompromiso.ANULADO)
        val base = delMes.size - anulados
        val idsDelMes = delMes.map { it.id }
        return ResumenCobranza(
            pagados, cantidad(EstadoCompromiso.PENDIENTE), cantidad(EstadoCompromiso.VENCIDO), cantidad(EstadoCompromiso.EN_REVISION), anulados,
            recaudado = d.pagos.filter { it.idCompromiso in idsDelMes }.sumOf { it.total.toLong() },
            tasa = if (base > 0) pagados * 100.0 / base else null
        )
    }

    suspend fun registrarCompromiso(
        admin: Usuario, rut: String, idEmpresa: Long?, concepto: String, montoTexto: String,
        fechaTexto: String, cuotaTexto: String, totalTexto: String,
        nombreNuevo: String, correoNuevo: String, telefonoNuevo: String
    ): Map<String, String> {
        val rutValido = ReglasDeNegocio.rutValido(rut)
        val persona = if (rutValido) {
            try {
                usuariosRepo.buscarPorRut(rut)
            } catch (e: Exception) {
                return mapOf("general" to (e.message ?: "No se pudo buscar a la persona"))
            }
        } else null
        val esNueva = rutValido && persona == null
        val sinDatos = nombreNuevo.isBlank() && correoNuevo.isBlank() && telefonoNuevo.isBlank()
        val errores = if (esNueva && !sinDatos) ReglasDeNegocio.validarPersona(nombreNuevo, correoNuevo, telefonoNuevo, telefonoObligatorio = true)
                      else mutableMapOf()
        if (!rutValido) errores["rut"] = ReglasDeNegocio.RUT_INVALIDO
        else if (persona?.esAdministrador == true) errores["rut"] = "Ese RUT es de un administrador"
        if (esNueva && sinDatos) errores["persona"] = "Esta persona no está en PagoFlex. Completa sus datos para registrarla."
        if (idEmpresa == null) errores["empresa"] = "Elige la empresa"
        if (concepto.isBlank()) errores["concepto"] = "El concepto es obligatorio"
        val monto = montoTexto.replace(".", "").trim().toIntOrNull()
        if (monto == null || monto <= 0) errores["monto"] = "El monto debe ser un número entero mayor que 0"
        val fecha = ReglasDeNegocio.leerFecha(fechaTexto)
        when {
            fecha == null -> errores["fecha"] = "Usa el formato DD-MM-AAAA"
            fecha.isBefore(ReglasDeNegocio.HOY) -> errores["fecha"] = "La fecha no puede ser anterior a hoy (${ReglasDeNegocio.fecha(ReglasDeNegocio.HOY)})"
        }
        val cuota = cuotaTexto.trim().toIntOrNull()
        val total = totalTexto.trim().toIntOrNull()
        if (cuotaTexto.isNotBlank() || totalTexto.isNotBlank()) {
            when {
                cuota == null || total == null || cuota <= 0 || total <= 0 -> errores["cuota"] = "Escribe la cuota y el total de cuotas"
                cuota > total -> errores["cuota"] = "La cuota no puede ser mayor que el total de cuotas"
            }
        }
        if (errores.isNotEmpty()) return errores

        val resultado = try {
            val personaFinal = persona ?: usuariosRepo.crearPersona(nombreNuevo, rut, correoNuevo, telefonoNuevo)
            compromisosRepo.registrarCompromiso(personaFinal, idEmpresa!!, concepto, cuota, total, monto!!, fecha!!, admin.id)
            emptyMap()
        } catch (e: Exception) {
            val mensaje = e.message ?: "No se pudo registrar el compromiso"
            when {
                mensaje.contains("correo") -> mapOf("correo" to mensaje)
                mensaje.contains("compromiso ya está registrado") -> mapOf("concepto" to mensaje)
                else -> mapOf("general" to mensaje)
            }
        }
        recargar()
        return resultado
    }

    fun sePuedeAnular(c: Compromiso): Boolean =
        c.estado == EstadoCompromiso.PENDIENTE || c.estado == EstadoCompromiso.VENCIDO || c.estado == EstadoCompromiso.EN_REVISION

    suspend fun anular(admin: Usuario, c: Compromiso, motivo: String?, comentario: String): String? {
        if (!sePuedeAnular(c)) return "Solo se pueden anular compromisos pendientes, vencidos o en revisión"
        if (motivo == null) return "Elige un motivo"
        if (motivo == "Otro" && comentario.isBlank()) return "El comentario es obligatorio si eliges \"Otro\""
        val texto = if (comentario.isBlank()) motivo else "$motivo: ${comentario.trim()}"
        val error = try {
            compromisosRepo.anularCompromiso(c.id, texto, admin.id)
            null
        } catch (e: Exception) {
            e.message
        }
        recargar()
        return error
    }

    suspend fun tomar(admin: Usuario, r: Reporte): Boolean {
        val ok = try {
            compromisosRepo.tomarReporte(r.id, admin)
            true
        } catch (e: Exception) {
            false
        }
        recargar()
        return ok
    }

    suspend fun resolver(admin: Usuario, r: Reporte, respuesta: String, anular: Boolean, motivo: String?): String? {
        if (respuesta.isBlank()) return "Escribe una respuesta para la persona"
        if (anular && motivo == null) return "Elige el motivo de la anulación"
        val error = try {
            compromisosRepo.resolverReporte(r.id, admin.id, respuesta, anular, motivo)
            null
        } catch (e: Exception) {
            e.message
        }
        recargar()
        return error
    }
}
