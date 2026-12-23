package com.savefinancial.saveio

import android.app.Application
import android.util.Log
import com.savefinancial.saveio.chaos.ChaosHooks
import com.savefinancial.saveio.core.logging.Nivel
import com.savefinancial.saveio.core.logging.Registro
import com.savefinancial.saveio.data.SessionPrefs
import com.savefinancial.saveio.data.SupabaseConfig
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class SaveIOApp : Application() {
    lateinit var servicios: Servicios
        private set

    override fun onCreate() {
        super.onCreate()
        Registro.nivelMinimo = if (BuildConfig.DEBUG) Nivel.DEBUG else Nivel.ADVERTENCIA
        Registro.agregar { nivel, etiqueta, mensaje, error ->
            val prioridad = when (nivel) { Nivel.DEBUG -> Log.DEBUG; Nivel.INFO -> Log.INFO; Nivel.ADVERTENCIA -> Log.WARN; Nivel.ERROR -> Log.ERROR }
            Log.println(prioridad, "SaveIO/$etiqueta", if (error == null) mensaje else "$mensaje\n${Log.getStackTraceString(error)}")
        }
        servicios = Servicios(this)
        SupabaseConfig.esquema = BuildConfig.AUTH_SCHEME
        SupabaseConfig.antesDeSolicitud = ChaosHooks.antesDeSolicitud
        // Si el usuario no quiso mantener la sesión, se cierra al volver a abrir la app
        if (!SessionPrefs.keep(this)) MainScope().launch {
            runCatching {
                supabase.auth.awaitInitialization()
                if (supabase.auth.currentSessionOrNull() != null) supabase.auth.signOut(SignOutScope.LOCAL)
            }
        }
    }
}
