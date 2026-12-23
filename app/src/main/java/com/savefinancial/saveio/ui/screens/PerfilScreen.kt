package com.savefinancial.saveio.ui.screens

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
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserEmail
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.money0
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.components.card
import com.savefinancial.saveio.ui.theme.C

@Composable
fun PerfilScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    val email = currentUserEmail()
    val plan = context.servicios.plan()
    val banderas = context.servicios.banderas
    val pendientes = remember { context.servicios.cola.todas().size }
    val sections = seccionesPerfil(banderas::activa, pendientes, BuildConfig.VERSION_NAME, plan)

    Column(Modifier.fillMaxSize().background(C.bg).verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
        PerfilHero(PerfilUsuario.desde(email), email, plan)
        PerfilStats(app.carteras)
        CarteraActiva(app.activeCartera)
        sections.forEach { (title, items) -> SeccionMenu(title, items, app::navigate) }
        RecordatorioDiario()
        CerrarSesion { alerts.confirm("Cerrar sesión", "¿Estás seguro?", "Salir") { app.signOut() } }
    }
}

@Composable
private fun PerfilHero(usuario: PerfilUsuario, email: String, plan: Plan) {
    Text(
        "Perfil", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 12.dp),
    )
    Row(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().card().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(colorAvatar(usuario.inicial)), contentAlignment = Alignment.Center) {
            Text(usuario.inicial.toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f)) {
            Text(usuario.nombre, color = C.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(email, color = C.textSub, fontSize = 13.sp)
        }
        Text(
            etiquetaPlan(plan), color = C.textSub, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, C.border, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun PerfilStats(carteras: List<Cartera>) {
    var totalG by remember { mutableIntStateOf(0) }
    var totalAmt by remember { mutableStateOf(0.0) }
    LaunchedEffect(carteras) {
        val ids = carteras.map { it.id }
        val montos = if (ids.isEmpty()) emptyList() else runCatching { Repo.gastosMontos(ids) }.getOrNull() ?: return@LaunchedEffect
        totalG = montos.size
        totalAmt = montos.sumOf { it.monto }
    }
    Row(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            Triple("${carteras.size}", "Carteras", C.primary),
            Triple("$totalG", "Gastos", C.marino),
            Triple("S/ ${money0(totalAmt)}", "Total", C.cian),
        ).forEach { (v, l, _) ->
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
}

@Composable
private fun CarteraActiva(cartera: Cartera?) {
    val rol = rolEnCartera(cartera)
    MenuSection("Cartera activa") {
        MenuRow("wallet-outline", C.primary, C.primaryLt, cartera?.nombre ?: "Ninguna", first = true) {
            rol?.let {
                Text(
                    it, color = C.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(C.primaryLt).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun SeccionMenu(title: String, items: List<MenuItem>, onNavigate: (Route) -> Unit) {
    MenuSection(title) {
        items.forEachIndexed { idx, item -> FilaMenu(item, first = idx == 0, onNavigate) }
    }
}

@Composable
private fun FilaMenu(item: MenuItem, first: Boolean, onNavigate: (Route) -> Unit) {
    val route = item.route
    MenuRow(
        item.icon, item.color, item.color.copy(alpha = 0.094f), item.label, first = first,
        onClick = route?.let { { onNavigate(it) } },
    ) { route?.let { Ico("chevron-forward", 14.dp, C.textMuted) } }
}

@Composable
private fun RecordatorioDiario() {
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    var notifs by remember { mutableStateOf(Reminder.isEnabled(context) && Reminder.hasPermission(context)) }
    fun activar(on: Boolean) { Reminder.setEnabled(context, on); notifs = on }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) activar(true)
        else alerts.show("Notificaciones desactivadas", "Activa los permisos de notificación de SaveIO en Ajustes para recibir el recordatorio.")
    }
    fun toggleNotifs(on: Boolean) = when {
        !on || Reminder.hasPermission(context) -> activar(on)
        Build.VERSION.SDK_INT >= 33 -> permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else -> Unit
    }
    MenuSection("Preferencias") {
        MenuRow("notifications-outline", C.indigo, C.indigoBg, "Recordatorio diario (8:00 p. m.)", first = true) {
            Switch(
                notifs, ::toggleNotifs,
                colors = SwitchDefaults.colors(checkedTrackColor = C.primary, checkedThumbColor = Color.White, uncheckedTrackColor = C.border, uncheckedThumbColor = Color.White, uncheckedBorderColor = C.border),
            )
        }
    }
}

@Composable
private fun CerrarSesion(onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 50.dp).padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(56.dp)).background(C.redBg)
            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(56.dp))
            .clickable(onClick = onClick).padding(15.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico("log-out-outline", 17.dp, C.red)
        Text("Cerrar sesión", color = C.red, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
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
