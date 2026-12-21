package com.savefinancial.saveio.data

import android.content.Context
import android.content.SharedPreferences
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class PrefsFalsas : SharedPreferences {
    private val datos = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = datos.toMutableMap()
    override fun getString(key: String, defValue: String?) = datos[key] as String? ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: MutableSet<String>?) = datos[key] as MutableSet<String>? ?: defValues
    override fun getInt(key: String, defValue: Int) = datos[key] as Int? ?: defValue
    override fun getLong(key: String, defValue: Long) = datos[key] as Long? ?: defValue
    override fun getFloat(key: String, defValue: Float) = datos[key] as Float? ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = datos[key] as Boolean? ?: defValue
    override fun contains(key: String) = key in datos
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun edit(): SharedPreferences.Editor = Editor()

    private inner class Editor : SharedPreferences.Editor {
        private val cambios = mutableListOf<() -> Unit>()
        private fun cambio(c: () -> Unit) = apply { cambios += c }

        override fun putString(key: String, value: String?) = cambio { datos[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = cambio { datos[key] = values }
        override fun putInt(key: String, value: Int) = cambio { datos[key] = value }
        override fun putLong(key: String, value: Long) = cambio { datos[key] = value }
        override fun putFloat(key: String, value: Float) = cambio { datos[key] = value }
        override fun putBoolean(key: String, value: Boolean) = cambio { datos[key] = value }
        override fun remove(key: String) = cambio { datos.remove(key) }
        override fun clear() = cambio { datos.clear() }
        override fun commit(): Boolean { cambios.forEach { it() }; cambios.clear(); return true }
        override fun apply() { commit() }
    }
}

fun contextoConPrefs(): Context {
    val archivos = mutableMapOf<String, PrefsFalsas>()
    val ctx = mock(Context::class.java)
    `when`(ctx.getSharedPreferences(anyString(), anyInt())).thenAnswer { archivos.getOrPut(it.getArgument(0)) { PrefsFalsas() } }
    return ctx
}
