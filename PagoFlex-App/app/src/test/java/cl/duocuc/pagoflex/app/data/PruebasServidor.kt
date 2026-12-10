package cl.duocuc.pagoflex.app.data

import cl.duocuc.pagoflex.app.data.remote.RetrofitClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PruebasServidor {

    @Test
    fun laDireccionDelEmuladorUsaHttp() {
        assertEquals("http://10.0.2.2:8081/", RetrofitClient.armarUrl("10.0.2.2:8081"))
    }

    @Test
    fun laDireccionDeNgrokUsaHttps() {
        assertEquals("https://mi-app.ngrok-free.app/", RetrofitClient.armarUrl("mi-app.ngrok-free.app"))
    }

    @Test
    fun respetaElProtocoloEscritoYQuitaEspacios() {
        assertEquals("https://mi-app.ngrok-free.app/", RetrofitClient.armarUrl("  https://mi-app.ngrok-free.app/ "))
    }

    @Test
    fun noAceptaUnaDireccionVacia() {
        assertFalse(RetrofitClient.cambiarServidor("   "))
    }

    @Test
    fun cambiaElServidorCuandoLaDireccionEsValida() {
        assertTrue(RetrofitClient.cambiarServidor("mi-app.ngrok-free.app"))
        assertEquals("mi-app.ngrok-free.app", RetrofitClient.servidor)
        RetrofitClient.cambiarServidor(RetrofitClient.SERVIDOR_EMULADOR)
    }
}
