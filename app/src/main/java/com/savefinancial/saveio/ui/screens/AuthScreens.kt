package com.savefinancial.saveio.ui.screens

import androidx.compose.ui.platform.testTag
import com.savefinancial.saveio.core.common.ErrorApp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.BuildConfig
import com.savefinancial.saveio.data.SessionPrefs
import com.savefinancial.saveio.ui.components.AuthScaffold
import com.savefinancial.saveio.ui.components.BrandButton
import com.savefinancial.saveio.ui.components.BrandCheck
import com.savefinancial.saveio.ui.components.OrDivider
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.AuthRoute
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.components.AlertAction
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.theme.C
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

private fun errorMessage(e: Throwable): String = friendlyError(e)

@Composable
private fun EyeToggle(show: Boolean, onToggle: () -> Unit) =
    Ico(if (show) "eye-off-outline" else "eye-outline", 16.dp, C.textMuted, Modifier.tap(onClick = onToggle))

// ── Login ───────────────────────────────────────────────────────────────────
@Composable
private fun AuthInput(
    value: String, onChange: (String) -> Unit, hint: String, icon: String, tag: String? = null,
    keyboardType: KeyboardType = KeyboardType.Email, password: Boolean = false,
    trailing: (@Composable () -> Unit)? = null, onDone: (() -> Unit)? = null, autoFocus: Boolean = false,
) = AppField(
    value, onChange, hint, leadingIcon = icon, keyboardType = keyboardType, password = password, capitalize = false,
    trailing = trailing, onDone = onDone, tag = tag, background = C.surface2, borderColor = C.surface2, radius = 14.dp,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp), fontSize = 15.sp, autoFocus = autoFocus,
)

@Composable
private fun FooterLink(prefix: String, link: String, onClick: () -> Unit) = Text(
    buildAnnotatedString {
        withStyle(SpanStyle(color = C.textMuted)) { append(prefix) }
        withStyle(SpanStyle(color = C.primary, fontWeight = FontWeight.Bold)) { append(link) }
    },
    fontSize = 14.sp, textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp).testTag("auth-switch").tap(onClick = onClick),
)

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var keep by remember { mutableStateOf(SessionPrefs.keep(ctx)) }
    var loading by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    fun login() {
        if (email.isBlank() || password.isEmpty()) { alerts.show("Completa todos los campos"); return }
        focus.clearFocus()
        loading = true
        scope.launch {
            try {
                SessionPrefs.setKeep(ctx, keep)
                supabase.auth.signInWith(Email) { this.email = email.trim(); this.password = password }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                val sinConexion = ErrorApp.desde(e) is ErrorApp.SinConexion
                alerts.show(if (sinConexion) "Sin conexión" else "Error", errorMessage(e), tag = if (sinConexion) "error-conexion" else "alert-message")
            } finally { loading = false }
        }
    }

    fun google() = scope.launch {
        try { SessionPrefs.setKeep(ctx, keep); supabase.auth.signInWith(Google) } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e; alerts.show("Error con Google", errorMessage(e)) }
    }

    AuthScaffold("Bienvenido de nuevo", loading = loading) {
        AuthInput(email, { email = it }, "Correo electrónico", "mail-outline", tag = "loginEmail")
        Spacer(Modifier.height(12.dp))
        AuthInput(
            password, { password = it }, "Contraseña", "lock-closed-outline", tag = "loginPassword",
            keyboardType = KeyboardType.Password, password = !showPass,
            trailing = { EyeToggle(showPass) { showPass = !showPass } }, onDone = ::login,
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandCheck(keep, "Mantener sesión iniciada", { keep = !keep })
            Spacer(Modifier.weight(1f))
            Text(
                "¿Olvidaste tu contraseña?", color = C.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.tap { app.navigateAuth(AuthRoute.ResetPassword) },
            )
        }
        BrandButton("Iniciar sesión", ::login, enabled = !loading, modifier = Modifier.testTag("login-submit"))
        OrDivider("O continúa con", Modifier.padding(vertical = 18.dp))
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(C.surface2).clickable { google() },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(GoogleIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Continuar con Google", color = C.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        FooterLink("¿No tienes cuenta? ", "Regístrate gratis") { app.navigateAuth(AuthRoute.Register) }
    }
}

// ── Registro ────────────────────────────────────────────────────────────────
@Composable
fun RegisterScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    fun register() {
        when {
            email.isBlank() || password.isEmpty() || confirm.isEmpty() -> { alerts.show("Campos requeridos", "Completa todos los campos"); return }
            password != confirm -> { alerts.show("Contraseñas distintas", "Las contraseñas no coinciden"); return }
            password.length < 6 -> { alerts.show("Contraseña muy corta", "Mínimo 6 caracteres"); return }
        }
        loading = true
        scope.launch {
            try {
                supabase.auth.signUpWith(Email) { this.email = email.trim(); this.password = password }
                alerts.show(
                    "Cuenta creada", "Revisa tu email para confirmar tu cuenta, luego inicia sesión.",
                    listOf(AlertAction("Ir a login") { app.replaceAuth(AuthRoute.Login) }),
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show("Error", errorMessage(e))
            } finally { loading = false }
        }
    }

    AuthScaffold("Crea tu cuenta", loading = loading, loadingText = "Creando tu cuenta…", onBack = { app.replaceAuth(AuthRoute.Login) }) {
        AuthInput(email, { email = it }, "Correo electrónico", "mail-outline")
        Spacer(Modifier.height(12.dp))
        AuthInput(
            password, { password = it }, "Contraseña (mínimo 6 caracteres)", "lock-closed-outline",
            keyboardType = KeyboardType.Password, password = !showPass, trailing = { EyeToggle(showPass) { showPass = !showPass } },
        )
        Spacer(Modifier.height(12.dp))
        AuthInput(
            confirm, { confirm = it }, "Repite tu contraseña", "lock-closed-outline",
            keyboardType = KeyboardType.Password, password = !showPass, onDone = ::register,
        )
        Spacer(Modifier.height(22.dp))
        BrandButton("Crear cuenta", ::register, enabled = !loading)
        FooterLink("¿Ya tienes cuenta? ", "Inicia sesión") { app.replaceAuth(AuthRoute.Login) }
    }
}

// ── Recuperar contraseña ────────────────────────────────────────────────────
@Composable
fun ResetPasswordScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    fun reset() {
        if (email.isBlank()) { alerts.show("Ingresa tu email"); return }
        loading = true
        scope.launch {
            try {
                supabase.auth.resetPasswordForEmail(email.trim(), redirectUrl = "${BuildConfig.AUTH_SCHEME}://reset-confirm")
                sent = true
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show("Error", errorMessage(e))
            } finally { loading = false }
        }
    }

    AuthScaffold(
        if (sent) "Revisa tu correo" else "Recuperar contraseña", loading = loading, loadingText = "Enviando enlace…",
        onBack = { if (!app.backAuth()) app.replaceAuth(AuthRoute.Login) },
    ) {
        if (!sent) {
            Text(
                "Ingresa tu email y te enviaremos un enlace para restablecer tu contraseña.",
                color = C.textSub, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(bottom = 18.dp),
            )
            AuthInput(email, { email = it }, "Correo electrónico", "mail-outline", autoFocus = true, onDone = ::reset)
            Spacer(Modifier.height(20.dp))
            BrandButton("Enviar enlace", ::reset, enabled = !loading)
        } else {
            Text(
                buildAnnotatedString {
                    append("Enviamos un enlace a ")
                    withStyle(SpanStyle(color = C.text, fontWeight = FontWeight.SemiBold)) { append(email) }
                    append(". Síguelo para crear una nueva contraseña.")
                },
                color = C.textSub, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(bottom = 22.dp),
            )
            BrandButton("Volver al inicio de sesión", { app.replaceAuth(AuthRoute.Login) })
        }
        Spacer(Modifier.height(16.dp))
    }
}

// Logo "G" multicolor de Google (mismo path que el SVG original)
private val GoogleIcon: ImageVector = ImageVector.Builder("google", 18.dp, 18.dp, 24f, 24f).apply {
    fun p(d: String, c: Long) = addPath(addPathNodes(d), fill = SolidColor(Color(c)))
    p("M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z", 0xFF4285F4)
    p("M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z", 0xFF34A853)
    p("M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z", 0xFFFBBC05)
    p("M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z", 0xFFEA4335)
}.build()
