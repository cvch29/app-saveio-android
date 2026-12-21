package com.savefinancial.saveio.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.components.AlertAction
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.ScreenHeader
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import com.savefinancial.saveio.ui.components.card
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

// ── Cambiar / crear nueva contraseña ────────────────────────────────────────
@Composable
fun CambiarPasswordScreen(recovery: Boolean) {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun close() { if (recovery) app.passwordRecovery = false else app.back() }

    fun save() {
        when {
            pass.length < 6 -> { alerts.show("Contraseña muy corta", "Mínimo 6 caracteres"); return }
            pass != confirm -> { alerts.show("Contraseñas distintas", "Las contraseñas no coinciden"); return }
        }
        saving = true
        scope.launch {
            try {
                supabase.auth.updateUser { password = pass }
                alerts.show("Contraseña actualizada", "Ya puedes usar tu nueva contraseña.", listOf(AlertAction("OK") { close() }))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show("Error", friendlyError(e))
            } finally { saving = false }
        }
    }

    Column(Modifier.fillMaxSize().background(C.bg).imePadding()) {
        ScreenHeader(if (recovery) "Nueva contraseña" else "Cambiar contraseña", onBack = ::close)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
            Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
                IconBox("lock-closed-outline", C.primary, C.primaryLt, 72.dp, 22.dp, 34.dp)
            }
            Text(
                if (recovery) "Crea una nueva contraseña para tu cuenta." else "Elige una contraseña nueva de al menos 6 caracteres.",
                color = C.textMid, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            )
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.surface).padding(20.dp)) {
                FieldTitle("Nueva contraseña")
                AppField(
                    pass, { pass = it }, "Mínimo 6 caracteres", leadingIcon = "lock-closed-outline", keyboardType = KeyboardType.Password,
                    password = !show, capitalize = false, autoFocus = true,
                    trailing = { Ico(if (show) "eye-off-outline" else "eye-outline", 16.dp, C.textMuted, Modifier.tap { show = !show }) },
                )
                Spacer(Modifier.height(14.dp))
                FieldTitle("Confirmar contraseña")
                AppField(confirm, { confirm = it }, "Repite la contraseña", leadingIcon = "lock-closed-outline", keyboardType = KeyboardType.Password, password = !show, capitalize = false, onDone = ::save)
                Spacer(Modifier.height(18.dp))
                PrimaryButton(if (saving) "Guardando..." else "Guardar contraseña", ::save, enabled = !saving)
            }
            Spacer(Modifier.height(8.dp))
            GhostButton("Cancelar", ::close)
        }
    }
}

@Composable
private fun FieldTitle(t: String) = Text(t, color = C.textMid, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 6.dp))

// ── Privacidad ──────────────────────────────────────────────────────────────
@Composable
fun PrivacidadScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf(false) }

    fun borrarDatos() {
        val uid = currentUserId() ?: return
        deleting = true
        scope.launch {
            try {
                // Al borrar las carteras propias se eliminan en cascada sus gastos, ingresos, miembros e invitaciones.
                supabase.from("carteras").delete { filter { eq("owner_id", uid) } }
                supabase.from("categorias").delete { filter { eq("owner_id", uid) } }
                supabase.from("cartera_miembros").delete { filter { eq("user_id", uid) } }
                alerts.show("Datos eliminados", "Se eliminaron tus carteras, movimientos y categorías. Se cerrará tu sesión.",
                    listOf(AlertAction("OK") { app.signOut() }))
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show("Error", friendlyError(e))
            } finally { deleting = false }
        }
    }

    Column(Modifier.fillMaxSize().background(C.bg)) {
        ScreenHeader("Privacidad", onBack = { app.back() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoBlock("shield-checkmark-outline", C.indigo, "Tus datos", "SaveIO guarda tus carteras, gastos, ingresos y categorías en una base de datos protegida. Cada consulta pasa por reglas de seguridad que solo permiten ver la información de tus carteras.")
            InfoBlock("people-outline", C.primary, "Carteras compartidas", "Las personas que invitas a una cartera pueden ver y registrar movimientos en ella, y ver tu correo electrónico. No pueden ver tus otras carteras.")
            InfoBlock("lock-closed-outline", C.azul, "Sesión en este dispositivo", "Tu sesión se guarda en el almacenamiento privado de la app. Al cerrar sesión se elimina de este dispositivo.")
            InfoBlock("download-outline", C.cian, "Tus datos son tuyos", "Puedes descargar tus movimientos en cualquier momento desde Exportar datos (CSV o PDF).")

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.redBg).border(1.dp, Color(0xFFFECACA), RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text("Eliminar mis datos", color = C.red, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Borra todas las carteras de las que eres propietario (con sus gastos e ingresos), tus categorías y te retira de las carteras compartidas. No se puede deshacer.",
                    color = C.textMid, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                PrimaryButton(
                    if (deleting) "Eliminando..." else "Eliminar mis datos",
                    { alerts.confirm("¿Eliminar todos tus datos?", "Esta acción es permanente.", "Eliminar", ::borrarDatos) },
                    color = C.red, enabled = !deleting, vertical = 12.dp,
                )
            }
        }
    }
}

// ── Ayuda ───────────────────────────────────────────────────────────────────
private val FAQ = listOf(
    "¿Qué es una cartera?" to "Una cartera agrupa gastos e ingresos (por ejemplo, \"Casa\" o \"Viaje\"). Puedes tener varias y cambiar entre ellas desde Inicio tocando el nombre de la cartera.",
    "¿Cómo comparto una cartera?" to "En Inicio toca \"Compartir\" e ingresa el correo de una persona con cuenta en SaveIO. Al iniciar sesión verá la invitación en la misma pantalla y podrá unirse.",
    "¿Cómo salgo de una cartera compartida?" to "En la pantalla de Compartir, si eres miembro, toca \"Salir de esta cartera\".",
    "¿Cómo creo mis propias categorías?" to "Ve a Perfil → Categorías. Las categorías que crees aparecerán al registrar un gasto y en los filtros e informes.",
    "¿Puedo registrar un gasto de otro día?" to "Sí. Al crear o editar un gasto o ingreso, toca la fecha para elegir otro día.",
    "¿Cómo exporto mis datos?" to "En Perfil → Exportar datos puedes generar un CSV (Excel, Google Sheets, Numbers) o un PDF con gastos e ingresos de la cartera activa.",
    "¿Qué hace el recordatorio?" to "Si activas Notificaciones en Perfil, recibirás un aviso diario a las 8:00 p. m. para registrar tus gastos del día.",
    "Olvidé mi contraseña" to "En la pantalla de inicio de sesión toca \"¿Olvidaste tu contraseña?\". Te enviaremos un enlace; ábrelo en este teléfono para crear una nueva.",
)

@Composable
fun AyudaScreen() {
    val app = LocalApp.current
    var open by remember { mutableStateOf<Int?>(0) }
    Column(Modifier.fillMaxSize().background(C.bg)) {
        ScreenHeader("Ayuda", onBack = { app.back() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("Preguntas frecuentes", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.surface)) {
                FAQ.forEachIndexed { i, (q, a) ->
                    if (i > 0) HorizontalDivider(color = C.border)
                    Column(Modifier.fillMaxWidth().clickable { open = if (open == i) null else i }.padding(16.dp).animateContentSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Ico("chevron-down", 16.dp, C.textMuted, Modifier.rotate(if (open == i) 180f else 0f))
                        }
                        if (open == i) Text(a, color = C.textMid, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBlock(icon: String, color: Color, title: String, body: String) {
    Row(
        Modifier.fillMaxWidth().card().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBox(icon, color, color.copy(alpha = 0.1f), 36.dp, 10.dp, 18.dp)
        Column(Modifier.weight(1f)) {
            Text(title, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(body, color = C.textMid, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}
