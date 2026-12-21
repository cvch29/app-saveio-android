package com.savefinancial.saveio

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Validaciones de formularios de autenticación (no requieren credenciales). */
@RunWith(AndroidJUnit4::class)
class AuthValidationTest {
    @get:Rule val rule = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before fun abrirSinSesion() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.ensureLoggedOut()
    }

    @After fun cerrar() = scenario.close()

    @Test fun login_sin_datos_pide_completar_campos() {
        rule.tapText("Iniciar sesión")
        rule.waitText("Completa todos los campos")
        rule.tapText("OK")
    }

    @Test fun login_con_credenciales_invalidas_muestra_mensaje_claro() {
        rule.onNodeWithTag("loginEmail").performTextInput("noexiste.qa@saveio.app")
        rule.onNodeWithTag("loginPassword").performTextInput("clave-incorrecta")
        rule.tapText("Iniciar sesión")
        rule.waitText("Correo o contraseña incorrectos.", 20_000)
    }

    @Test fun registro_valida_contrasenas() {
        rule.waitText("Regístrate gratis", substring = true).performClick(); rule.waitForIdle()
        rule.waitText("Crear cuenta")
        rule.tapText("Crear cuenta")
        rule.waitText("Completa todos los campos")
    }

    @Test fun recuperar_contrasena_exige_email() {
        rule.tapText("¿Olvidaste tu contraseña?")
        rule.tapText("Enviar enlace")
        rule.waitText("Ingresa tu email")
    }
}
