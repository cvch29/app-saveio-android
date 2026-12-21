package com.savefinancial.saveio

import android.app.Application
import android.content.Context
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Preferencia "Mantener sesión iniciada" (se guarda al iniciar sesión). */
object SessionPrefs {
    private const val PREFS = "saveio_session"
    fun keep(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("keep", true)
    fun setKeep(ctx: Context, v: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("keep", v).apply()
}

class SaveIOApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Si el usuario no quiso mantener la sesión, se cierra al volver a abrir la app
        if (!SessionPrefs.keep(this)) MainScope().launch {
            runCatching {
                supabase.auth.awaitInitialization()
                if (supabase.auth.currentSessionOrNull() != null) supabase.auth.signOut(SignOutScope.LOCAL)
            }
        }
    }
}
