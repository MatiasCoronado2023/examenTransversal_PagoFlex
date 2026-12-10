package cl.duocuc.pagoflex.app

import cl.duocuc.pagoflex.app.data.FormatoTarjetas
import cl.duocuc.pagoflex.app.model.ReglasDeNegocio
import cl.duocuc.pagoflex.app.model.Tarjeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PruebasTarjetas {

    private val debito = Tarjeta(1, "Débito", "Visa", "BancoEstado")

    @Test
    fun aceptaUnaTarjetaValida() {
        assertNull(ReglasDeNegocio.validarTarjeta("Crédito", "Mastercard", "Mi crédito", listOf(debito)))
    }

    @Test
    fun exigeUnNombre() {
        assertNotNull(ReglasDeNegocio.validarTarjeta("Débito", "Visa", "   ", emptyList()))
    }

    @Test
    fun noAceptaElNumeroDeLaTarjeta() {
        assertEquals(
            "No escribas el número de la tarjeta, solo un nombre",
            ReglasDeNegocio.validarTarjeta("Débito", "Visa", "4111 1111 1111 1111", emptyList())
        )
    }

    @Test
    fun noAceptaNombresRepetidos() {
        assertNotNull(ReglasDeNegocio.validarTarjeta("Crédito", "Visa", "bancoestado", listOf(debito)))
    }

    @Test
    fun exigeTipoYMarcaValidos() {
        assertNotNull(ReglasDeNegocio.validarTarjeta(null, "Visa", "Mi tarjeta", emptyList()))
        assertNotNull(ReglasDeNegocio.validarTarjeta("Débito", "Otra", "Mi tarjeta", emptyList()))
    }

    @Test
    fun permiteComoMaximoCincoTarjetas() {
        val cinco = (1L..5L).map { Tarjeta(it, "Débito", "Visa", "Tarjeta $it") }
        assertNotNull(ReglasDeNegocio.validarTarjeta("Débito", "Visa", "Otra más", cinco))
    }

    @Test
    fun guardaYLeeLasTarjetasSinPerderDatos() {
        val lista = listOf(debito, Tarjeta(2, "Crédito", "Mastercard", "Viajes"))
        assertEquals(lista, FormatoTarjetas.leer(FormatoTarjetas.aTexto(lista)))
    }

    @Test
    fun elMedioDePagoUsaElNombreDeLaTarjeta() {
        assertEquals("Tarjeta de débito Visa · BancoEstado", debito.nombreMedio)
    }
}
