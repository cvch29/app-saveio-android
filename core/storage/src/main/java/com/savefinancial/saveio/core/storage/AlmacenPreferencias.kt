package com.savefinancial.saveio.core.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.savefinancial.saveio.core.common.AlmacenClaveValor

class AlmacenPreferencias(private val prefs: SharedPreferences) : AlmacenClaveValor {
    constructor(context: Context, nombre: String = "saveio_ajustes") :
        this(context.applicationContext.getSharedPreferences(nombre, Context.MODE_PRIVATE))

    override fun texto(clave: String): String? = prefs.all[clave] as? String
    override fun guardarTexto(clave: String, valor: String) = prefs.edit { putString(clave, valor) }
    override fun numero(clave: String): Long? = prefs.all[clave] as? Long
    override fun guardarNumero(clave: String, valor: Long) = prefs.edit { putLong(clave, valor) }
    override fun borrar(clave: String) = prefs.edit { remove(clave) }
    override fun claves(): Set<String> = prefs.all.keys.toSet()
}
