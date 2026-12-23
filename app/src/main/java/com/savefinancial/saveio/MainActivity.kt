package com.savefinancial.saveio

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.savefinancial.saveio.ui.AppViewModel
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.savefinancial.saveio.chaos.ChaosHooks
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.SaveIORoot
import com.savefinancial.saveio.ui.theme.SaveIOTheme
import io.github.jan.supabase.auth.handleDeeplinks
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /** La app está solo en español: se fija es-PE para que los componentes del sistema
     *  (calendario, diálogos) no aparezcan en el idioma del teléfono. */
    override fun attachBaseContext(newBase: Context) {
        val es = Locale.forLanguageTag("es-PE")
        Locale.setDefault(es)
        val config = Configuration(newBase.resources.configuration).apply { setLocale(es) }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        ChaosHooks.install(this)
        enableEdgeToEdge()
        handleAuthDeeplink(intent)
        setContent {
            SaveIOTheme {
                Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) { SaveIORoot(vm) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthDeeplink(intent)
    }

    /** Retorno del OAuth de Google y enlaces de recuperación (saveio://...). */
    private fun handleAuthDeeplink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != BuildConfig.AUTH_SCHEME) return
        if (data.host == "reset-confirm") vm.passwordRecovery = true
        runCatching { supabase.handleDeeplinks(intent) }
    }
}
