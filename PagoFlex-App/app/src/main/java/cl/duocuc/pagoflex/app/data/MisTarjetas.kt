package cl.duocuc.pagoflex.app.data

import android.content.Context
import androidx.core.content.edit
import cl.duocuc.pagoflex.app.model.Tarjeta

object FormatoTarjetas {

    fun aTexto(tarjetas: List<Tarjeta>): String =
        tarjetas.joinToString("\n") { "${it.id}|${it.tipo}|${it.marca}|${limpiar(it.alias)}" }

    fun leer(texto: String): List<Tarjeta> =
        texto.lines().mapNotNull { linea ->
            val partes = linea.split("|")
            val id = partes.getOrNull(0)?.toLongOrNull()
            if (partes.size == 4 && id != null) Tarjeta(id, partes[1], partes[2], partes[3]) else null
        }

    fun limpiar(alias: String): String = alias.replace("|", " ").replace("\n", " ").trim()
}

class MisTarjetas(context: Context) {
    private val prefs = context.getSharedPreferences("tarjetas_pagoflex", Context.MODE_PRIVATE)

    fun leer(idUsuario: Long): List<Tarjeta> = FormatoTarjetas.leer(prefs.getString("usuario_$idUsuario", "") ?: "")

    fun guardar(idUsuario: Long, tarjetas: List<Tarjeta>) = prefs.edit { putString("usuario_$idUsuario", FormatoTarjetas.aTexto(tarjetas)) }
}
