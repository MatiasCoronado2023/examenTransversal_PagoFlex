package cl.duocuc.pagoflex.app.data

import cl.duocuc.pagoflex.app.model.EstadoCompromiso
import cl.duocuc.pagoflex.app.model.EstadoReporte
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class PruebasRepositorioDeCompromisos {

    private lateinit var apiFalsa: CompromisoApiFalsa
    private lateinit var repositorio: RepositorioDeCompromisos

    @Before
    fun preparar() {
        apiFalsa = CompromisoApiFalsa()
        repositorio = RepositorioDeCompromisos(apiFalsa)
    }

    @Test
    fun compromisos_conviertenLaFechaYLaCuota() = runBlocking {
        val arriendo = repositorio.compromisosDeUsuario(1).first()

        assertEquals(LocalDate.of(2026, 10, 10), arriendo.vencimiento)
        assertEquals("10 de 12", arriendo.cuota)
        assertEquals(EstadoCompromiso.PENDIENTE, arriendo.estado)
    }

    @Test
    fun compromisoVencido_calculaElRecargoEnLaApp() = runBlocking {
        val vencido = repositorio.compromisosDeUsuario(1)[1]

        assertEquals(EstadoCompromiso.VENCIDO, vencido.estado)
        assertEquals(527500, vencido.total)
    }

    @Test
    fun pagar_enviaElRecargoYElMedioElegido() = runBlocking {
        val vencido = repositorio.compromisosDeUsuario(1)[1]

        val pago = repositorio.pagar(vencido, "Transferencia")

        assertEquals(7500, apiFalsa.ultimoPago?.recargo)
        assertEquals("Transferencia", apiFalsa.ultimoPago?.medio)
        assertEquals("CPR-000454", pago.numeroComprobante)
        assertEquals(527500, pago.total)
        assertNull(pago.cuota)
    }

    @Test
    fun reportes_conviertenElEstadoYElResponsable() = runBlocking {
        val reporte = repositorio.reportesDeUsuario(1).first()

        assertEquals(EstadoReporte.EN_GESTION, reporte.estado)
        assertEquals(10L, reporte.idAdmin)
        assertEquals("Daniela Ortiz", reporte.nombreAdmin)
    }

    @Test
    fun crearReporte_conComentarioVacio_loEnviaComoNull() = runBlocking {
        repositorio.crearReporte(101, "No reconozco este cobro", "   ")

        assertEquals("No reconozco este cobro", apiFalsa.ultimoReporte?.motivo)
        assertNull(apiFalsa.ultimoReporte?.comentario)
    }
}
