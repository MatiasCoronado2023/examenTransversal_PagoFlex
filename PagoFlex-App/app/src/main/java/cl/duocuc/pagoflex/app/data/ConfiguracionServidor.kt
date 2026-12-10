package cl.duocuc.pagoflex.app.data

import android.content.Context
import androidx.core.content.edit
import cl.duocuc.pagoflex.app.data.remote.RetrofitClient

class ConfiguracionServidor(context: Context) {
    private val prefs = context.getSharedPreferences("sesion_pagoflex", Context.MODE_PRIVATE)

    companion object {
        private const val CLAVE_SERVIDOR = "servidor"
    }

    fun guardar(servidor: String) = prefs.edit { putString(CLAVE_SERVIDOR, servidor.trim()) }

    fun leer(): String = prefs.getString(CLAVE_SERVIDOR, RetrofitClient.SERVIDOR_EMULADOR) ?: RetrofitClient.SERVIDOR_EMULADOR
}
