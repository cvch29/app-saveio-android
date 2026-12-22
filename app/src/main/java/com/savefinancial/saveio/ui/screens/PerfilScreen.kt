package com.savefinancial.saveio.ui.screens

import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.core.featureflags.Plan
import com.savefinancial.saveio.servicios
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.savefinancial.saveio.reminder.Reminder
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.BuildConfig
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserEmail
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.money0
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.theme.C

// Avatar por inicial con los tonos del logo
private val AVATAR_COLORS = mapOf(
    'A' to 0xFF1F75EE, 'B' to 0xFF10305F, 'C' to 0xFF0E9CC4, 'D' to 0xFF4F6BED, 'E' to 0xFF3FA9E8, 'F' to 0xFF1A5FD0, 'G' to 0xFF1F75EE, 'H' to 0xFF10305F, 'I' to 0xFF0E9CC4, 'J' to 0xFF4F6BED, 'K' to 0xFF3FA9E8, 'L' to 0xFF1A5FD0, 'M' to 0xFF1F75EE, 'N' to 0xFF10305F, 'O' to 0xFF0E9CC4, 'P' to 0xFF4F6BED, 'Q' to 0xFF3FA9E8, 'R' to 0xFF1A5FD0, 'S' to 0xFF1F75EE, 'T' to 0xFF10305F, 'U' to 0xFF0E9CC4, 'V' to 0xFF4F6BED, 'W' to 0xFF3FA9E8, 'X' to 0xFF1A5FD0, 'Y' to 0xFF1F75EE, 'Z' to 0xFF10305F,
)

private data class MenuItem(val icon: String, val color: Color, val label: String, val route: Route?)

@Composable
fun PerfilScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val email = currentUserEmail()
    val name = email.substringBefore("@").ifBlank { "Usuario" }
    val initial = name.first().uppercaseChar()
    val avatarColor = AVATAR_COLORS[initial]?.let { Color(it) } ?: C.primary
    var totalG by remember { mutableIntStateOf(0) }
    var totalAmt by remember { mutableStateOf(0.0) }
    val context = LocalContext.current
    var notifs by remember { mutableStateOf(Reminder.isEnabled(context) && Reminder.hasPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { Reminder.setEnabled(context, true); notifs = true }
        else alerts.show("Notificaciones desactivadas", "Activa los permisos de notificación de SaveIO en Ajustes para recibir el recordatorio.")
    }
    fun toggleNotifs(on: Boolean) {
        if (!on) { Reminder.setEnabled(context, false); notifs = false; return }
        if (Reminder.hasPermission(context)) { Reminder.setEnabled(context, true); notifs = true }
        else if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(app.carteras) {
        val ids = app.carteras.map { it.id }
        if (ids.isEmpty()) { totalG = 0; totalAmt = 0.0; return@LaunchedEffect }
        runCatching { Repo.gastosMontos(ids) }.getOrNull()?.let { list -> totalG = list.size; totalAmt = list.sumOf { it.monto } }
    }

    val banderas = context.servicios.banderas
    val pendientes = remember { context.servicios.cola.todas().size }
    val analisis = listOfNotNull(
        MenuItem("pie-chart-outline", C.primary, "Presupuestos", Route.Presupuestos).takeIf { banderas.activa(Bandera.PRESUPUESTOS) },
        MenuItem("trending-up-outline", C.indigo, "Tendencias", Route.Tendencias).takeIf { banderas.activa(Bandera.TENDENCIAS) },
        MenuItem("calendar-outline", C.cian, "Calendario de gastos", Route.Calendario).takeIf { banderas.activa(Bandera.CALENDARIO) },
        MenuItem("search-outline", C.marino, "Buscar movimientos", Route.Buscar).takeIf { banderas.activa(Bandera.BUSQUEDA) },
        MenuItem("receipt-outline", C.primary, "Pagos por vencer", Route.Vencimientos).takeIf { banderas.activa(Bandera.VENCIMIENTOS) },
    )
    val sections = listOfNotNull(
        ("Análisis y control" to analisis).takeIf { analisis.isNotEmpty() },
        "Herramientas" to listOfNotNull(
            MenuItem("repeat-outline", C.primary, "Gastos recurrentes", Route.Recurrentes),
            MenuItem("split-outline", C.cian, "Dividir gastos", Route.Dividir),
            MenuItem("pricetags-outline", C.primary, "Categorías", Route.Categorias),
            MenuItem("download-outline", C.marino, "Exportar datos", Route.Exportar),
            MenuItem("people-outline", C.indigo, "Compartir cartera", Route.Miembros),
            MenuItem("document-text-outline", C.cian, "Importar CSV", Route.Importar).takeIf { banderas.activa(Bandera.IMPORTAR_CSV) },
            MenuItem("cash-outline", C.marino, "Conversor de monedas", Route.Conversor).takeIf { banderas.activa(Bandera.CONVERSOR) },
            MenuItem("send", C.orange, if (pendientes == 0) "Pendientes de enviar" else "Pendientes de enviar ($pendientes)", Route.Pendientes)
                .takeIf { banderas.activa(Bandera.MOVIMIENTOS_SIN_CONEXION) },
        ),
        "Cuenta" to listOfNotNull(
            MenuItem("lock-closed-outline", C.primary, "Cambiar contraseña", Route.CambiarPassword),
            MenuItem("lock-open-outline", C.indigo, "Bloqueo con PIN", Route.Seguridad).takeIf { banderas.activa(Bandera.BLOQUEO_PIN) },
            MenuItem("construct-outline", C.pizarra, "Ajustes", Route.Ajustes),
            MenuItem("shield-checkmark-outline", C.indigo, "Privacidad", Route.Privacidad),
            MenuItem("help-circle-outline", C.celeste, "Ayuda", Route.Ayuda),
            MenuItem("information-circle-outline", C.textMuted, "Versión ${BuildConfig.VERSION_NAME}" + if (context.servicios.plan() == Plan.PREMIUM) " · Premium" else "", null),
        ),
    )

    Column(Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
        // HERO
        Text(
            "Perfil", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 12.dp),
        )
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().card().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(avatarColor), contentAlignment = Alignment.Center) {
                Text(initial.toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f)) {
                Text(name, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(email, color = C.textSub, fontSize = 13.sp)
            }
            Text(
                "Plan gratuito", color = C.textSub, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, C.border, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        // STATS
        Row(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple("${app.carteras.size}", "Carteras", C.primary),
                Triple("$totalG", "Gastos", C.marino),
                Triple("S/ ${money0(totalAmt)}", "Total", C.cian),
            ).forEach { (v, l, c) ->
                Column(
                    Modifier.weight(1f).softShadow(16.dp, 2.dp, Color.Black).clip(RoundedCornerShape(16.dp)).background(C.surface)
                        .border(1.dp, C.border, RoundedCornerShape(16.dp)).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(v, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 3.dp))
                    Text(l, color = C.textSub, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }
        }

        // CARTERA ACTIVA
        MenuSection("Cartera activa") {
            MenuRow("wallet-outline", C.primary, C.primaryLt, app.activeCartera?.nombre ?: "Ninguna", first = true) {
                if (app.activeCartera != null) Text(
                    if (app.activeCartera?.isOwner == true) "Propietario" else "Miembro", color = C.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(C.primaryLt).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        sections.forEach { (title, items) ->
            MenuSection(title) {
                items.forEachIndexed { idx, item ->
                    MenuRow(
                        item.icon, item.color, item.color.copy(alpha = 0.094f), item.label, first = idx == 0,
                        onClick = item.route?.let { r -> { app.navigate(r) } },
                    ) { if (item.route != null) Ico("chevron-forward", 14.dp, C.textMuted) }
                }
            }
        }

        MenuSection("Preferencias") {
            MenuRow("notifications-outline", C.indigo, C.indigoBg, "Recordatorio diario (8:00 p. m.)", first = true) {
                Switch(
                    notifs, ::toggleNotifs,
                    colors = SwitchDefaults.colors(checkedTrackColor = C.primary, checkedThumbColor = Color.White, uncheckedTrackColor = C.border, uncheckedThumbColor = Color.White, uncheckedBorderColor = C.border),
                )
            }
        }

        Row(
            Modifier.padding(horizontal = 50.dp).padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(56.dp)).background(C.redBg)
                .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(56.dp))
                .clickable { alerts.confirm("Cerrar sesión", "¿Estás seguro?", "Salir") { app.signOut() } }.padding(15.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Ico("log-out-outline", 17.dp, C.red)
            Text("Cerrar sesión", color = C.red, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun MenuSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(C.surface),
    ) {
        Text(
            title, color = C.textSub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        content()
    }
}

@Composable
private fun MenuRow(icon: String, color: Color, bg: Color, label: String, first: Boolean, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    if (!first) HorizontalDivider(color = C.border)
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Ico(icon, 20.dp, C.textMid)
        Text(label, color = C.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}
