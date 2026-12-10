package cl.duocuc.pagoflex.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class PruebasRepositorioDeUsuarios {

    private lateinit var apiFalsa: UsuarioApiFalsa
    private lateinit var repositorio: RepositorioDeUsuarios

    @Before
    fun preparar() {
        apiFalsa = UsuarioApiFalsa()
        repositorio = RepositorioDeUsuarios(apiFalsa)
    }

    @Test
    fun iniciarSesion_convierteLaRespuestaEnUsuario() = runBlocking {
        val usuario = repositorio.iniciarSesion("  CRojas@correo.ejemplo ", "pago123")

        assertEquals(1L, usuario.id)
        assertEquals("Camila Rojas", usuario.nombre)
        assertEquals("crojas@correo.ejemplo", apiFalsa.ultimoLogin?.correo)
    }

    @Test
    fun iniciarSesion_conClaveMala_muestraElMensajeDelServidor() {
        val error = assertThrows(Exception::class.java) {
            runBlocking { repositorio.iniciarSesion("crojas@correo.ejemplo", "mala") }
        }
        assertEquals("Correo o contraseña incorrectos", error.message)
    }

    @Test
    fun sinConexion_lanzaUnMensajeAmigable() {
        apiFalsa.sinConexion = true
        val error = assertThrows(Exception::class.java) {
            runBlocking { repositorio.iniciarSesion("crojas@correo.ejemplo", "pago123") }
        }
        assertEquals("No se pudo conectar con el servidor", error.message)
    }

    @Test
    fun buscarPorRut_personaQueNoExiste_devuelveNull() = runBlocking {
        assertNull(repositorio.buscarPorRut("11.111.111-1"))
        assertEquals("Camila Rojas", repositorio.buscarPorRut("158342073")?.nombre)
    }

    @Test
    fun registrar_enviaElRutFormateadoYSinTelefonoVacio() = runBlocking {
        repositorio.registrar(" Ana Pérez ", "158342073", "Ana@Correo.cl", "  ", "123456")

        assertEquals("15.834.207-3", apiFalsa.ultimoRegistro?.rut)
        assertEquals("Ana Pérez", apiFalsa.ultimoRegistro?.nombre)
        assertEquals("ana@correo.cl", apiFalsa.ultimoRegistro?.correo)
        assertNull(apiFalsa.ultimoRegistro?.telefono)
    }

    @Test
    fun actualizarPerfil_enviaElRutFormateadoYElCorreoEnMinusculas() = runBlocking {
        val usuario = repositorio.actualizarPerfil(1, " Camila Andrea Rojas ", "158342073", " Camila@Nuevo.CL ", "+56911112222", "pago123")

        assertEquals("15.834.207-3", apiFalsa.ultimoPerfil?.rut)
        assertEquals("camila@nuevo.cl", apiFalsa.ultimoPerfil?.correo)
        assertEquals("Camila Andrea Rojas", usuario.nombre)
        assertEquals("+56911112222", usuario.telefono)
    }

    @Test
    fun actualizarPerfil_conClaveMala_muestraElMensajeDelServidor() {
        val error = assertThrows(Exception::class.java) {
            runBlocking { repositorio.actualizarPerfil(1, "Camila Rojas", "15.834.207-3", "crojas@correo.ejemplo", "", "mala") }
        }

        assertEquals("La contraseña actual no es correcta", error.message)
    }

    @Test
    fun foto_seGuardaEnElServidorYSePuedeLeerYQuitar() = runBlocking {
        assertNull(repositorio.obtenerFoto(1))

        repositorio.guardarFoto(1, "aG9sYQ==")
        assertEquals("aG9sYQ==", repositorio.obtenerFoto(1))

        repositorio.borrarFoto(1)
        assertNull(repositorio.obtenerFoto(1))
    }
}
