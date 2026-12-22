package com.savefinancial.saveio.data

import android.content.Context
import androidx.core.content.edit

/** Preferencia "Mantener sesión iniciada" (se guarda al iniciar sesión). */
object SessionPrefs {
    private const val PREFS = "saveio_session"
    fun keep(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("keep", true)
    fun setKeep(ctx: Context, v: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean("keep", v) }
}
