package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Invitacion
import com.savefinancial.saveio.data.MiembroRow
import com.savefinancial.saveio.data.NuevaInvitacion
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserEmail
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.RealtimeEffect
import com.savefinancial.saveio.ui.components.RtTable
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private data class Miembro(val id: String, val userId: String, val role: String, val email: String)

@Serializable
private data class EmailRow(
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("invited_user_id") val invitedUserId: String? = null,
)

private fun initials(email: String) = (email.firstOrNull() ?: '?').uppercase()
private val AVATARS = listOf(C.azul, C.marino, C.cian, C.indigo, C.celeste, C.primaryDk)
private fun avatarColor(email: String) = AVATARS[(email.firstOrNull()?.code ?: 0) % AVATARS.size]

private val BORDER2 = Color(0xFFE8EDF5)
private val ORANGE = C.primary   // invitaciones: azul del logo

@Composable
fun MiembrosScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera
    val myUserId = remember { currentUserId() }
    val myEmail = remember { currentUserEmail() }

    var miembros by remember { mutableStateOf<List<Miembro>>(emptyList()) }
    var pendientes by remember { mutableStateOf<List<Invitacion>>(emptyList()) }
    var misInvites by remember { mutableStateOf<List<Invitacion>>(emptyList()) }
    var inviteEmail by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("miembros") }

    // El dueño se determina por carteras.owner_id (con algunas políticas RLS cartera_miembros solo devuelve la fila propia)
    val amOwner = cartera?.ownerId == myUserId || miembros.any { it.userId == myUserId && it.role == "owner" }
    var leaving by remember { mutableStateOf(false) }

    suspend fun load() {
        val cartera = cartera ?: return
        val cid = cartera.id
        loading = miembros.isEmpty()
        runCatching {
            val m = supabase.from("cartera_miembros").select(Columns.list("id", "user_id", "role")) {
                filter { eq("cartera_id", cid) }
            }.decodeList<MiembroRow>()
            // Emails reales desde profiles; respaldo: invitaciones aceptadas
            val acc = supabase.from("invitaciones").select(Columns.list("invited_email", "invited_user_id")) {
                filter { eq("cartera_id", cid); eq("status", "accepted") }
            }.decodeList<EmailRow>()
            val rows = m.toMutableList()
            // Asegura que el propietario aparezca aunque RLS no devuelva su fila
            if (rows.none { it.userId == cartera.ownerId }) rows.add(0, MiembroRow("owner-${cartera.ownerId}", cartera.ownerId, "owner"))
            val emailMap = acc.mapNotNull { r -> r.invitedUserId?.let { it to r.invitedEmail } }.toMap().toMutableMap()
            emailMap.putAll(Repo.emails(rows.map { it.userId }))
            if (myUserId != null) emailMap[myUserId] = myEmail
            miembros = rows.map { Miembro(it.id, it.userId, if (it.userId == cartera.ownerId) "owner" else it.role, emailMap[it.userId] ?: "Miembro") }
                .sortedByDescending { it.role == "owner" }

            pendientes = if (myUserId == null) emptyList() else supabase.from("invitaciones").select {
                filter { eq("cartera_id", cid); eq("inviter_id", myUserId); eq("status", "pending") }
            }.decodeList()
        }
        loading = false
    }

    suspend fun loadMisInvites() {
        if (myEmail.isBlank()) return
        misInvites = runCatching {
            supabase.from("invitaciones").select(Columns.raw("*, carteras(nombre)")) {
                filter { eq("invited_email", myEmail); eq("status", "pending") }
            }.decodeList<Invitacion>()
        }.getOrDefault(misInvites)
    }

    LaunchedEffect(cartera?.id) { load(); loadMisInvites() }
    RealtimeEffect(cartera?.id, "miembros-${cartera?.id}", listOf(
        RtTable("cartera_miembros", "cartera_id", cartera?.id),
        RtTable("invitaciones"),
    )) { scope.launch { load(); loadMisInvites() } }

    fun invitar() {
        val email = inviteEmail.trim().lowercase()
        if (email.isEmpty() || "@" !in email) { alerts.show("Email inválido", "Ingresa un correo electrónico válido"); return }
        if (email == myEmail.lowercase()) { alerts.show("Eres tú", "No puedes invitarte a ti mismo"); return }
        val cid = cartera?.id ?: return
        val uid = myUserId ?: return
        sending = true
        scope.launch {
            try {
                supabase.from("invitaciones").insert(NuevaInvitacion(cid, email, uid))
                inviteEmail = ""
                load()
                alerts.show("Invitación enviada", "Se notificará a $email cuando inicie sesión en SaveIO")
            } catch (e: PostgrestRestException) {
                val msg = friendlyError(e)
                when {
                    e.code == "23505" || "unique" in msg -> alerts.show("Ya invitado", "Este correo ya tiene una invitación pendiente para esta cartera")
                    "schema cache" in msg || "relation" in msg -> alerts.show("Error de configuración", "Ejecuta el archivo SUPABASE_MIGRATION.sql en tu proyecto de Supabase para habilitar esta función.")
                    else -> alerts.show("Error al invitar", e.error)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show("Error al invitar", friendlyError(e))
            } finally { sending = false }
        }
    }

    fun expulsar(m: Miembro) = alerts.confirm("Quitar miembro", "¿Quitar a ${m.email} de esta cartera?", "Quitar") {
        val cid = cartera?.id ?: return@confirm
        scope.launch {
            runCatching {
                Repo.deleteById("cartera_miembros", m.id)
                supabase.from("invitaciones").update({ set("status", "rejected") }) {
                    filter { eq("cartera_id", cid); eq("invited_user_id", m.userId) }
                }
            }.onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("No se pudo quitar", friendlyError(it)) }
            load()
        }
    }

    fun cancelarInvite(id: String) = scope.launch {
        runCatching { supabase.from("invitaciones").delete { filter { eq("id", id) } } }; load()
    }

    fun responder(inv: Invitacion, accept: Boolean) = scope.launch {
        val uid = myUserId ?: return@launch
        try {
            Repo.respondInvitation(inv, uid, accept)
            loadMisInvites()
            if (accept) {
                app.fetchCarteras()
                app.carteras.find { it.id == inv.carteraId }?.let { app.activeCartera = it }
                app.triggerRefresh()
            }
            alerts.show(
                if (accept) "Te uniste a la cartera" else "Invitación rechazada",
                if (accept) "Ahora puedes ver y gestionar \"${inv.carteraNombre}\"" else "",
            )
        } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e; alerts.show("Error", friendlyError(e)) }
    }

    fun salir() {
        val c = cartera ?: return
        val uid = myUserId ?: return
        alerts.confirm("Salir de la cartera", "Dejarás de ver \"${c.nombre}\" y sus movimientos.", "Salir") {
            leaving = true
            scope.launch {
                try {
                    Repo.leaveCartera(c.id, uid)
                    app.activeCartera = null
                    app.triggerRefresh()
                    app.back()
                } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e; alerts.show("Error", friendlyError(e)) } finally { leaving = false }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(C.bg)) {
        Row(
            Modifier.fillMaxWidth()
                .statusBarsPadding().padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SquareIconButton("arrow-back", C.textSub, Color.White, { app.back() }, border = BORDER2)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Cartera compartida", color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(cartera?.nombre ?: "—", color = C.textMid, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
            }
            if (misInvites.isNotEmpty()) {
                Box(Modifier.padding(6.dp)) {
                    Ico("mail-unread-outline", 20.dp, ORANGE)
                    Box(Modifier.align(Alignment.TopEnd).padding(start = 12.dp).size(16.dp).clip(CircleShape).background(C.red), contentAlignment = Alignment.Center) {
                        Text("${misInvites.size}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            // ── Invitaciones que me llegaron ──
            if (misInvites.isNotEmpty()) Section {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    Ico("mail-outline", 15.dp, ORANGE)
                    SectionTitle("Tienes ${misInvites.size} invitación${if (misInvites.size > 1) "es" else ""}", ORANGE, bottom = 0)
                }
                misInvites.forEach { inv ->
                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
                            .border(1.dp, ORANGE.copy(alpha = 0.25f), RoundedCornerShape(14.dp)).padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                            Ico("wallet-outline", 16.dp, C.primary)
                            Column {
                                Text(inv.carteraNombre, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Te invitaron a esta cartera", color = C.textMid, fontSize = 12.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(C.primary).clickable { responder(inv, true) }.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Ico("checkmark", 14.dp, Color.White)
                                Text("Unirme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            SquareIconButton("close", C.red, C.redBg, { responder(inv, false) }, size = 34.dp, border = Color(0xFFFECACA), iconSize = 14.dp)
                        }
                    }
                }
            }

            // ── Invitar (solo owner) ──
            if (amOwner) Section {
                SectionTitle("Invitar persona")
                Text("Ingresa el correo de alguien con cuenta en SaveIO", color = C.textMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppField(
                        inviteEmail, { inviteEmail = it }, "correo@ejemplo.com", Modifier.weight(1f),
                        leadingIcon = "mail-outline", keyboardType = KeyboardType.Email, background = Color.White, borderColor = BORDER2,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp), capitalize = false, onDone = ::invitar,
                    )
                    Box(
                        Modifier.size(44.dp).alpha(if (sending) 0.5f else 1f).clip(RoundedCornerShape(12.dp)).background(C.primary).clickable(enabled = !sending, onClick = ::invitar),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (sending) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Ico("send", 18.dp, Color.White)
                    }
                }
            }

            if (cartera == null) {
                Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Ico("wallet-outline", 44.dp, BORDER2)
                    Text("Selecciona una cartera desde Inicio", color = C.textMuted, fontSize = 14.sp)
                }
            } else {
                Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabPill("Miembros (${miembros.size})", tab == "miembros") { tab = "miembros" }
                    if (amOwner) TabPill("Pendientes (${pendientes.size})", tab == "pendientes") { tab = "pendientes" }
                }
                when {
                    loading -> Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = C.primary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    }
                    tab == "miembros" -> Section {
                        if (miembros.isEmpty()) Text("Sin miembros aún", color = C.textMuted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        miembros.forEach { m ->
                            val isMe = m.userId == myUserId
                            val canRemove = amOwner && !isMe && m.role != "owner"
                            PersonCard(m.email, trailing = if (canRemove) ({
                                Ico("person-remove-outline", 17.dp, C.red, Modifier.tap { expulsar(m) }.padding(6.dp))
                            }) else null) {
                                Text(m.email + if (isMe) " (yo)" else "", color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
                                val owner = m.role == "owner"
                                Text(
                                    if (owner) "Propietario" else "Miembro", color = if (owner) C.primary else C.textSub, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (owner) Color(0xFFEFF4FF) else BORDER2)
                                        .then(if (owner) Modifier.border(1.dp, C.primary, RoundedCornerShape(8.dp)) else Modifier)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    else -> Section {
                        if (pendientes.isEmpty()) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Ico("checkmark-circle-outline", 40.dp, BORDER2)
                                Text("Sin invitaciones pendientes", color = C.textMuted, fontSize = 14.sp)
                            }
                        } else pendientes.forEach { inv ->
                            PersonCard(inv.invitedEmail, trailing = {
                                Ico("close-circle-outline", 18.dp, C.textSub, Modifier.tap { cancelarInvite(inv.id) }.padding(6.dp))
                            }) {
                                Text(inv.invitedEmail, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("Pendiente de respuesta", color = Color(0xFFFBBF24), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }
            }

            if (cartera != null && !amOwner) {
                Row(
                    Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.redBg)
                        .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(14.dp)).clickable(enabled = !leaving, onClick = ::salir).padding(14.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Ico("log-out-outline", 17.dp, C.red)
                    Text(if (leaving) "Saliendo..." else "Salir de esta cartera", color = C.red, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
                    .border(1.dp, BORDER2, RoundedCornerShape(14.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Ico("information-circle-outline", 18.dp, C.textMid)
                Text("Los miembros pueden ver y agregar gastos. Solo el propietario puede invitar y quitar personas.", color = C.textMid, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp).fillMaxWidth(), content = content)

@Composable
private fun SectionTitle(text: String, color: Color = C.textSub, bottom: Int = 8) = Text(
    text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(bottom = bottom.dp),
)

@Composable
private fun TabPill(text: String, active: Boolean, onClick: () -> Unit) = Text(
    text, color = if (active) C.primary else C.textMid, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (active) C.primaryLt else Color.White)
        .border(1.dp, if (active) C.primary else BORDER2, RoundedCornerShape(8.dp)).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 8.dp),
)

@Composable
private fun PersonCard(email: String, trailing: (@Composable () -> Unit)? = null, body: @Composable ColumnScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(1.dp, BORDER2, RoundedCornerShape(14.dp)).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(avatarColor(email)), contentAlignment = Alignment.Center) {
            Text(initials(email), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f), content = body)
        trailing?.invoke()
    }
}
