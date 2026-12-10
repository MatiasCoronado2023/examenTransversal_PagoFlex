package cl.duocuc.pagoflex.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duocuc.pagoflex.app.data.*
import cl.duocuc.pagoflex.app.data.remote.RetrofitClient
import cl.duocuc.pagoflex.app.model.ReglasDeNegocio
import cl.duocuc.pagoflex.app.model.Usuario
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class ControlDeSesion(application: Application) : AndroidViewModel(application) {
    private val usuarios = RepositorioDeUsuarios()
    private val compromisos = RepositorioDeCompromisos()
    private val sesion = RecordarCorreo(application)
    private val fotos = FotoDePerfil(application)
    private val configuracion = ConfiguracionServidor(application)

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual: StateFlow<Usuario?> = _usuarioActual.asStateFlow()

    private val _foto = MutableStateFlow<ImageBitmap?>(null)
    val foto: StateFlow<ImageBitmap?> = _foto.asStateFlow()

    private val _avisoFoto = MutableStateFlow<String?>(null)
    val avisoFoto: StateFlow<String?> = _avisoFoto.asStateFlow()

    private val _correoRecordado = MutableStateFlow("")
    val correoRecordado: StateFlow<String> = _correoRecordado.asStateFlow()

    private val _listo = MutableStateFlow(false)
    val listo: StateFlow<Boolean> = _listo.asStateFlow()

    private val _servidor = MutableStateFlow(RetrofitClient.SERVIDOR_EMULADOR)
    val servidor: StateFlow<String> = _servidor.asStateFlow()

    init {
        if (RetrofitClient.cambiarServidor(configuracion.leer())) _servidor.value = RetrofitClient.servidor
        viewModelScope.launch {
            _correoRecordado.value = withContext(Dispatchers.IO) { sesion.leerCorreo() }
            _listo.value = true
        }
    }

    fun cambiarServidor(texto: String): Boolean {
        if (!RetrofitClient.cambiarServidor(texto)) return false
        configuracion.guardar(RetrofitClient.servidor)
        _servidor.value = RetrofitClient.servidor
        return true
    }

    suspend fun iniciarSesion(correo: String, clave: String): String? {
        if (correo.isBlank() || clave.isBlank()) return "Ingresa tu correo y tu contraseña"
        val usuario = try {
            usuarios.iniciarSesion(correo, clave)
        } catch (e: Exception) {
            return e.message
        }
        entrar(usuario)
        return null
    }

    private suspend fun entrar(usuario: Usuario) {
        withContext(Dispatchers.IO) { sesion.guardarCorreo(usuario.correo) }
        _correoRecordado.value = usuario.correo
        _usuarioActual.value = usuario
        _foto.value = withContext(Dispatchers.IO) { fotos.leer(usuario.id)?.asImageBitmap() }
        viewModelScope.launch { traerFotoDelServidor(usuario.id) }
    }

    private suspend fun traerFotoDelServidor(idUsuario: Long) {
        val texto = try {
            usuarios.obtenerFoto(idUsuario)
        } catch (e: Exception) {
            return
        }
        if (_usuarioActual.value?.id != idUsuario) return
        if (texto == null) {
            withContext(Dispatchers.IO) { fotos.borrar(idUsuario) }
            _foto.value = null
        } else {
            val foto = withContext(Dispatchers.IO) { fotos.guardarDesdeTexto(idUsuario, texto) }
            if (foto != null) _foto.value = foto.asImageBitmap()
        }
    }

    suspend fun registrar(
        nombre: String, rut: String, correo: String, telefono: String,
        clave: String, clave2: String, aceptaDatos: Boolean
    ): Map<String, String> {
        val errores = ReglasDeNegocio.validarPersona(nombre, correo, telefono, telefonoObligatorio = false)
        if (!ReglasDeNegocio.rutValido(rut)) errores["rut"] = ReglasDeNegocio.RUT_INVALIDO
        if (clave.length < 6) errores["clave"] = "Mínimo 6 caracteres"
        if (clave2 != clave) errores["clave2"] = "Las contraseñas no coinciden"
        if (!aceptaDatos) errores["datos"] = "Debes aceptar el uso de tus datos"
        if (errores.isNotEmpty()) return errores

        val usuario = try {
            usuarios.registrar(nombre, rut, correo, telefono, clave)
        } catch (e: Exception) {
            val mensaje = e.message ?: "No se pudo crear la cuenta"
            return when {
                mensaje.contains("RUT") -> mapOf("rut" to mensaje)
                mensaje.contains("correo") -> mapOf("correo" to mensaje)
                else -> mapOf("general" to mensaje)
            }
        }
        entrar(usuario)
        return emptyMap()
    }

    suspend fun cambiarClave(actual: String, nueva: String, repetida: String): Map<String, String> {
        val usuario = _usuarioActual.value ?: return mapOf("general" to "Vuelve a iniciar sesión")
        val errores = mutableMapOf<String, String>()
        if (actual.isBlank()) errores["actual"] = "Escribe tu contraseña actual"
        when {
            nueva.length < 6 -> errores["nueva"] = "Mínimo 6 caracteres"
            nueva == actual -> errores["nueva"] = "Debe ser distinta a la actual"
        }
        if (repetida != nueva) errores["repetida"] = "Las contraseñas no coinciden"
        if (errores.isNotEmpty()) return errores
        return try {
            usuarios.cambiarClave(usuario.id, actual, nueva)
            emptyMap()
        } catch (e: Exception) {
            val mensaje = e.message ?: "No se pudo cambiar la contraseña"
            if (mensaje.contains("actual")) mapOf("actual" to mensaje) else mapOf("general" to mensaje)
        }
    }

    fun cambiarFoto(foto: Bitmap) = subirFoto { foto }

    fun cambiarFoto(uri: Uri) = subirFoto { fotos.leerDesdeUri(uri) }

    private fun subirFoto(obtener: () -> Bitmap?) {
        val usuario = _usuarioActual.value ?: return
        viewModelScope.launch {
            val foto = withContext(Dispatchers.IO) { obtener() }
            if (foto == null) {
                _avisoFoto.value = "No se pudo leer la foto. Intenta con otra."
                return@launch
            }
            try {
                val texto = withContext(Dispatchers.Default) { fotos.aTexto(foto) }
                usuarios.guardarFoto(usuario.id, texto)
            } catch (e: Exception) {
                _avisoFoto.value = "La foto no se guardó: ${e.message}"
                return@launch
            }
            val guardada = withContext(Dispatchers.IO) { fotos.guardar(usuario.id, foto) }
            _foto.value = guardada.asImageBitmap()
        }
    }

    fun quitarFoto() {
        val usuario = _usuarioActual.value ?: return
        viewModelScope.launch {
            try {
                usuarios.borrarFoto(usuario.id)
            } catch (e: Exception) {
                _avisoFoto.value = "No se pudo quitar la foto: ${e.message}"
                return@launch
            }
            withContext(Dispatchers.IO) { fotos.borrar(usuario.id) }
            _foto.value = null
        }
    }

    fun cerrarAvisoFoto() {
        _avisoFoto.value = null
    }

    suspend fun actualizarPerfil(nombre: String, rut: String, correo: String, telefono: String, clave: String): Map<String, String> {
        val usuario = _usuarioActual.value ?: return mapOf("general" to "Vuelve a iniciar sesión")
        val errores = ReglasDeNegocio.validarPersona(nombre, correo, telefono, telefonoObligatorio = false)
        if (!ReglasDeNegocio.rutValido(rut)) errores["rut"] = ReglasDeNegocio.RUT_INVALIDO
        if (clave.isBlank()) errores["clave"] = "Escribe tu contraseña para confirmar"
        if (errores.isNotEmpty()) return errores

        val actualizado = try {
            usuarios.actualizarPerfil(usuario.id, nombre, rut, correo, telefono, clave)
        } catch (e: Exception) {
            val mensaje = e.message ?: "No se pudieron guardar tus datos"
            return when {
                mensaje.contains("RUT") -> mapOf("rut" to mensaje)
                mensaje.contains("correo") -> mapOf("correo" to mensaje)
                mensaje.contains("contraseña") -> mapOf("clave" to mensaje)
                mensaje.contains("nombre") -> mapOf("nombre" to mensaje)
                else -> mapOf("general" to mensaje)
            }
        }
        runCatching { compromisos.actualizarDatosUsuario(actualizado.id, actualizado.nombre, actualizado.rut) }
        withContext(Dispatchers.IO) { sesion.guardarCorreo(actualizado.correo) }
        _correoRecordado.value = actualizado.correo
        _usuarioActual.value = actualizado
        return emptyMap()
    }

    fun cerrarSesion() {
        _usuarioActual.value = null
        _foto.value = null
    }
}
