package com.savefinancial.saveio.feature.seguridad.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.feature.seguridad.GestorBloqueo
import com.savefinancial.saveio.ui.components.AmountKeypad
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.LogoMark
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaBloqueo(gestor: GestorBloqueo, onDesbloquear: () -> Unit, onCerrarSesion: () -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var verificando by remember { mutableStateOf(false) }
    BackHandler { (ctx as? Activity)?.moveTaskToBack(true) }

    fun verificar() {
        verificando = true
        val intento = pin
        scope.launch {
            val r = withContext(Dispatchers.Default) { gestor.verificar(intento) }
            verificando = false
            pin = ""
            when (r) {
                is Resultado.Exito -> onDesbloquear()
                is Resultado.Fallo -> mensaje = r.error.mensaje
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(C.ink).statusBarsPadding().navigationBarsPadding().padding(24.dp).testTag("pantalla-bloqueo"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        LogoMark(56.dp)
        Spacer(Modifier.height(18.dp))
        Text("Ingresa tu PIN", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.semantics { contentDescription = "${pin.length} dígitos ingresados" }) {
            repeat(6) { i -> Box(Modifier.size(14.dp).clip(CircleShape).background(if (i < pin.length) C.primary else C.inkLine)) }
        }
        Text(mensaje.orEmpty(), color = C.redBg, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp).height(40.dp))
        Spacer(Modifier.weight(1f))
        AmountKeypad({ k ->
            if (verificando) return@AmountKeypad
            when {
                k == "⌫" -> pin = pin.dropLast(1)
                k.length == 1 && k[0].isDigit() && pin.length < 6 -> { pin += k; mensaje = null }
            }
        })
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Desbloquear", ::verificar, enabled = pin.length >= 4 && !verificando, radius = 14.dp)
        GhostButton("¿Olvidaste tu PIN? Cerrar sesión", onCerrarSesion, C.sky)
    }
}

private enum class Modo { NINGUNO, ACTIVAR, DESACTIVAR }

@Composable
fun SeguridadScreen(gestor: GestorBloqueo, minutosBloqueo: Int, opcionesMinutos: List<Int>, onMinutos: (Int) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var activo by remember { mutableStateOf(gestor.activo) }
    var modo by remember { mutableStateOf(Modo.NINGUNO) }
    var pin by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    fun cambiarModo(nuevo: Modo) { modo = nuevo; pin = ""; confirmacion = ""; error = null }
    fun soloDigitos(valor: String) = valor.length <= 6 && valor.all(Char::isDigit)

    PantallaFuncion("Bloqueo con PIN", null, onBack) {
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pedir PIN al abrir la app", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (activo) "Activado" else "Desactivado", color = C.textSub, fontSize = 12.sp)
                }
                Switch(
                    checked = activo,
                    onCheckedChange = { cambiarModo(if (it) Modo.ACTIVAR else Modo.DESACTIVAR) },
                    colors = SwitchDefaults.colors(checkedTrackColor = C.primary),
                    modifier = Modifier.testTag("interruptor-bloqueo"),
                )
            }
        }
        if (modo != Modo.NINGUNO) Tarjeta {
            Text(
                if (modo == Modo.ACTIVAR) "Elige un PIN de 4 a 6 números" else "Ingresa tu PIN para desactivar el bloqueo",
                color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
            AppField(pin, { if (soloDigitos(it)) { pin = it; error = null } }, "PIN", keyboardType = KeyboardType.NumberPassword, password = true)
            if (modo == Modo.ACTIVAR) {
                AppField(confirmacion, { if (soloDigitos(it)) { confirmacion = it; error = null } }, "Repite el PIN", keyboardType = KeyboardType.NumberPassword, password = true)
            }
            error?.let { Text(it, color = C.red, fontSize = 13.sp) }
            PrimaryButton(if (modo == Modo.ACTIVAR) "Activar bloqueo" else "Desactivar bloqueo", {
                guardando = true
                scope.launch {
                    val r = withContext(Dispatchers.Default) {
                        if (modo == Modo.ACTIVAR) gestor.configurar(pin, confirmacion) else gestor.desactivar(pin)
                    }
                    guardando = false
                    when (r) {
                        is Resultado.Exito -> { activo = gestor.activo; cambiarModo(Modo.NINGUNO) }
                        is Resultado.Fallo -> error = r.error.mensaje
                    }
                }
            }, enabled = !guardando && pin.length >= 4)
            GhostButton("Cancelar", { cambiarModo(Modo.NINGUNO) })
        }
        SectionLabel("Bloquear al salir de la app después de")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcionesMinutos.forEach { m -> FilterChip(if (m == 0) "Inmediato" else "$m min", m == minutosBloqueo, { onMinutos(m) }) }
        }
        NotaInfo("El PIN se guarda cifrado solo en este dispositivo. Tras 5 intentos fallidos hay que esperar antes de volver a intentarlo. Si lo olvidas, cierra sesión y vuelve a ingresar.")
    }
}
