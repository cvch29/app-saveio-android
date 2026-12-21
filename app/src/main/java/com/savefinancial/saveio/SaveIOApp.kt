package com.savefinancial.saveio

import android.app.Application
import com.savefinancial.saveio.data.SessionPrefs
import com.savefinancial.saveio.data.SupabaseConfig
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class SaveIOApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SupabaseConfig.esquema = BuildConfig.AUTH_SCHEME
        // Si el usuario no quiso mantener la sesión, se cierra al volver a abrir la app
        if (!SessionPrefs.keep(this)) MainScope().launch {
            runCatching {
                supabase.auth.awaitInitialization()
                if (supabase.auth.currentSessionOrNull() != null) supabase.auth.signOut(SignOutScope.LOCAL)
            }
        }
    }
}
