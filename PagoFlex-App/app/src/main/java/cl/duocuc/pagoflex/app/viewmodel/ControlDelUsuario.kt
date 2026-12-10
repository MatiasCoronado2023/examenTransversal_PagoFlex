package cl.duocuc.pagoflex.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duocuc.pagoflex.app.data.FormatoTarjetas
import cl.duocuc.pagoflex.app.data.MisTarjetas
import cl.duocuc.pagoflex.app.data.RecordatorioDePago
import cl.duocuc.pagoflex.app.data.RepositorioDeCompromisos
import cl.duocuc.pagoflex.app.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ResumenDelMes(val totalPorPagar: Int, val cantidadDelMes: Int, val cantidadVencidos: Int, val proximo: Compromiso?)

data class DatosDelUsuario(
    val compromisos: List<Compromiso> = emptyList(), val pagos: List<Pago> = emptyList(),
    val reportes: List<Reporte> = emptyList(), val reconocimientos: List<LogroObtenido> = emptyList(),
    val actualizado: String = "", val error: String? = null
)

class ControlDelUsuario(application: Application) : AndroidViewModel(application) {
    private val repositorio = RepositorioDeCompromisos()
    private val recordatorio = RecordatorioDePago(application)
    private val misTarjetas = MisTarjetas(application)
    private var usuario: Usuario? = null

    private val _datos = MutableStateFlow(DatosDelUsuario())
    val datos: StateFlow<DatosDelUsuario> = _datos.asStateFlow()

    private val _tarjetas = MutableStateFlow<List<Tarjeta>>(emptyList())
    val tarjetas: StateFlow<List<Tarjeta>> = _tarjetas.asStateFlow()

    fun cargar(u: Usuario) {
        if (usuario?.id != u.id) _datos.value = DatosDelUsuario()
        usuario = u
        _tarjetas.value = misTarjetas.leer(u.id)
        viewModelScope.launch { recargar() }
    }

    fun actualizarCadaRato(): Flow<Unit> = flow {
        while (true) {
            delay(10_000)
            recargar()
        }
    }

    fun reintentar() {
        viewModelScope.launch { recargar() }
    }

    private suspend fun recargar() {
        val u = usuario ?: return
        try {
            val compromisos = repositorio.compromisosDeUsuario(u.id)
            val pagos = repositorio.pagosDeUsuario(u.id)
            val yaObtenidos = repositorio.logrosDeUsuario(u.id).map { it.nombre }
            ReglasDeNegocio.logrosGanados(compromisos, pagos).forEach { logro ->
                if (logro !in yaObtenidos) repositorio.otorgarLogro(u.id, logro)
            }
            _datos.value = DatosDelUsuario(
                compromisos, pagos, repositorio.reportesDeUsuario(u.id), repositorio.logrosDeUsuario(u.id),
                ReglasDeNegocio.fechaHora(ReglasDeNegocio.ahora())
            )
        } catch (e: Exception) {
            _datos.value = _datos.value.copy(error = e.message)
        }
    }

    fun vigentes(d: DatosDelUsuario): List<Compromiso> =
        d.compromisos.filter { it.estado != EstadoCompromiso.PAGADO && it.estado != EstadoCompromiso.ANULADO }

    fun resumen(d: DatosDelUsuario): ResumenDelMes {
        val porPagarDelMes = d.compromisos.filter {
            ReglasDeNegocio.esPagable(it) && it.vencimiento.year == ReglasDeNegocio.HOY.year && it.vencimiento.month == ReglasDeNegocio.HOY.month
        }
        return ResumenDelMes(
            totalPorPagar = porPagarDelMes.sumOf { it.total },
            cantidadDelMes = porPagarDelMes.size,
            cantidadVencidos = d.compromisos.count { it.estado == EstadoCompromiso.VENCIDO },
            proximo = d.compromisos.filter { it.estado == EstadoCompromiso.PENDIENTE }.minByOrNull { it.vencimiento }
        )
    }

    fun indicador(d: DatosDelUsuario): IndicadorCumplimiento = ReglasDeNegocio.indicador(d.compromisos, d.pagos)

    fun validarPago(c: Compromiso): String? = ReglasDeNegocio.validarPago(c, _datos.value.compromisos)

    fun comprobanteDe(idCompromiso: Long): Pago? = _datos.value.pagos.firstOrNull { it.idCompromiso == idCompromiso }

    fun reporteActivo(idCompromiso: Long): Reporte? =
        _datos.value.reportes.firstOrNull { it.idCompromiso == idCompromiso && it.estado != EstadoReporte.RESUELTO }

    fun agregarTarjeta(tipo: String?, marca: String?, alias: String): String? {
        val u = usuario ?: return "No hay una sesión activa"
        ReglasDeNegocio.validarTarjeta(tipo, marca, alias, _tarjetas.value)?.let { return it }
        val nueva = Tarjeta((_tarjetas.value.maxOfOrNull { it.id } ?: 0L) + 1, tipo!!, marca!!, FormatoTarjetas.limpiar(alias))
        val lista = _tarjetas.value + nueva
        misTarjetas.guardar(u.id, lista)
        _tarjetas.value = lista
        return null
    }

    fun eliminarTarjeta(tarjeta: Tarjeta) {
        val u = usuario ?: return
        val lista = _tarjetas.value.filter { it.id != tarjeta.id }
        misTarjetas.guardar(u.id, lista)
        _tarjetas.value = lista
    }

    suspend fun pagar(c: Compromiso, medio: String): Pago? {
        if (validarPago(c) != null) return null
        if (_tarjetas.value.isEmpty()) return null
        val pago = try {
            repositorio.pagar(c, medio)
        } catch (e: Exception) {
            null
        }
        recargar()
        return pago
    }

    suspend fun reportar(c: Compromiso, motivo: String?, comentario: String): String? {
        if (motivo == null) return "Elige un motivo"
        if (motivo == "Otro" && comentario.isBlank()) return "Cuéntanos qué pasó (el comentario es obligatorio si eliges \"Otro\")"
        reporteActivo(c.id)?.let { return "Ya tienes el reporte ${it.numero} en curso para este compromiso" }
        if (!ReglasDeNegocio.esPagable(c)) return "Este compromiso no se puede reportar"
        val error = try {
            repositorio.crearReporte(c.id, motivo, comentario)
            null
        } catch (e: Exception) {
            e.message
        }
        recargar()
        return error
    }

    fun recordarPago(c: Compromiso): Boolean = recordatorio.mostrar(
        c.id.toInt(),
        "Recordatorio de pago: ${c.empresa}",
        "${ReglasDeNegocio.monto(c.total)} · ${c.concepto} · ${ReglasDeNegocio.textoVencimiento(c)}"
    )
}
