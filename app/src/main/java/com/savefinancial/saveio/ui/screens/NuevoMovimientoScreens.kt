package com.savefinancial.saveio.ui.screens

import androidx.compose.ui.platform.LocalContext
import com.savefinancial.saveio.Servicios
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.feature.sincronizacion.TipoOperacion
import com.savefinancial.saveio.servicios
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.savefinancial.saveio.ui.components.StateTextField
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.CATS_GASTO_DEFAULT
import com.savefinancial.saveio.ui.components.CATS_INGRESO
import com.savefinancial.saveio.ui.components.CatGastoOption
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.softShadow
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import com.savefinancial.saveio.ui.theme.hexColor
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import com.savefinancial.saveio.ui.components.AmountKeypad
import com.savefinancial.saveio.ui.components.GlassCircle
import com.savefinancial.saveio.ui.components.InkBackground
import com.savefinancial.saveio.ui.components.SlideToConfirm
import com.savefinancial.saveio.ui.components.applyKey
import com.savefinancial.saveio.ui.components.formatTyping
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.DateField
import com.savefinancial.saveio.ui.components.isoTimestamp
import java.time.LocalDate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

private data class CatOption(val id: String, val nombre: String, val icono: String, val color: Color, val bg: Color, val isDefault: Boolean)

private fun CatGastoOption.toOption() = CatOption(id, nombre, icono, color, bg, isDefault)

@Composable
fun NuevoGastoScreen() {
    val app = LocalApp.current
    val servicios = LocalContext.current.servicios
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var cats by remember { mutableStateOf(CATS_GASTO_DEFAULT.map { it.toOption() }) }

    LaunchedEffect(Unit) {
        val uid = currentUserId() ?: return@LaunchedEffect
        runCatching { Repo.categorias(uid) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { list ->
            val propias = list.map { c -> val col = hexColor(c.color); CatOption(c.id, c.nombre, c.icono, col, col.copy(alpha = 0.094f), false) }
            // Las predeterminadas se mantienen salvo que el usuario tenga una con el mismo nombre
            cats = CATS_GASTO_DEFAULT.map { it.toOption() }.filter { d -> propias.none { it.nombre.equals(d.nombre, ignoreCase = true) } } + propias
        }
    }

    NuevoMovimiento(
        title = "Nuevo gasto", question = "¿Cuánto gastaste?", descHint = "¿En qué gastaste?",
        accent = C.primary, tagBg = C.primaryLt, tagBorder = C.blueLight, submitText = "Agregar gasto",
        cats = cats, defaultIcon = "receipt-outline",
    ) { desc, monto, sel, fecha ->
        val cartera = app.activeCartera ?: return@NuevoMovimiento false
        val finalDesc = if (sel != null) "$desc (${sel.nombre})" else desc
        val categoriaId = if (sel != null && !sel.isDefault) sel.id else null
        try {
            Repo.insertGasto(NuevoGasto(finalDesc, monto, cartera.id, categoriaId, fecha))
            app.triggerRefresh(); app.navigate(Route.Gastos); true
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (guardarSinConexion(servicios, e, TipoOperacion.GASTO, cartera.id, finalDesc, monto, categoriaId, fecha)) {
                alerts.show("Guardado sin conexión", "El gasto se enviará cuando vuelva la conexión.")
                app.navigate(Route.Gastos); true
            } else { alerts.show("Error", friendlyError(e)); false }
        }
    }
}

@Composable
fun NuevoIngresoScreen() {
    val app = LocalApp.current
    val servicios = LocalContext.current.servicios
    val alerts = LocalAlerts.current
    val cats = remember { CATS_INGRESO.map { CatOption(it.id, it.nombre, it.icon, it.color, it.bg, true) } }

    NuevoMovimiento(
        title = "Nuevo ingreso", question = "¿Cuánto recibiste?", descHint = "¿De dónde proviene este ingreso?",
        accent = C.green, tagBg = C.greenBg, tagBorder = C.green, submitText = "Registrar ingreso",
        cats = cats, defaultIcon = "cash-outline",
    ) { desc, monto, sel, fecha ->
        val cartera = app.activeCartera ?: return@NuevoMovimiento false
        val categoria = (sel ?: cats.last()).id
        try {
            Repo.insertIngreso(NuevoIngreso(desc, monto, categoria, cartera.id, fecha))
            app.triggerRefresh(); app.navigate(Route.Ingresos); true
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (guardarSinConexion(servicios, e, TipoOperacion.INGRESO, cartera.id, desc, monto, categoria, fecha)) {
                alerts.show("Guardado sin conexión", "El ingreso se enviará cuando vuelva la conexión.")
                app.navigate(Route.Ingresos); true
            } else { alerts.show("Error", friendlyError(e)); false }
        }
    }
}

@Composable
private fun NuevoMovimiento(
    title: String, question: String, descHint: String, accent: Color, tagBg: Color, tagBorder: Color,
    submitText: String, cats: List<CatOption>, defaultIcon: String,
    onSubmit: suspend (desc: String, monto: Double, cat: CatOption?, fecha: String) -> Boolean,
) {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val cartera = app.activeCartera
    val esIngreso = title.contains("ingreso", ignoreCase = true)
    var descripcion by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var catId by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var fecha by remember { mutableStateOf(LocalDate.now()) }
    var saldoMes by remember { mutableStateOf<Double?>(null) }

    // Categoría elegida en "Registro rápido"
    LaunchedEffect(cats, app.quickCategory) {
        app.quickCategory?.let { q -> cats.firstOrNull { it.nombre.equals(q, true) }?.let { catId = it.id }; app.quickCategory = null }
    }
    // Saldo del mes de la cartera, para mostrar cómo queda después de registrar
    LaunchedEffect(cartera?.id) {
        val c = cartera ?: return@LaunchedEffect
        runCatching {
            val mes = java.time.YearMonth.now()
            fun delMes(iso: String?) = parseDate(iso)?.let { java.time.YearMonth.from(it) } == mes
            saldoMes = Repo.ingresos(c.id).filter { delMes(it.createdAt) }.sumOf { it.monto } - Repo.gastos(c.id).filter { delMes(it.createdAt) }.sumOf { it.monto }
        }
    }

    val valor = monto.toDoubleOrNull() ?: 0.0
    val listo = cartera != null && valor > 0 && descripcion.isNotBlank() && !loading

    fun submit() {
        if (cartera == null) { alerts.show("Sin cartera", "Selecciona una cartera desde Inicio"); return }
        if (valor <= 0 || valor >= 100_000_000) { alerts.show("Monto inválido", "Ingresa un monto mayor a 0"); return }
        if (descripcion.isBlank()) { alerts.show("Falta descripción", "Escribe una descripción"); return }
        loading = true
        scope.launch {
            val ok = onSubmit(descripcion.trim(), valor, cats.find { it.id == catId }, isoTimestamp(fecha))
            loading = false
            if (ok) { haptics.performHapticFeedback(HapticFeedbackType.Confirm); descripcion = ""; monto = ""; catId = null; fecha = LocalDate.now() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        InkBackground(Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassCircle("arrow-back", "Atrás") { app.back() }
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(44.dp))
            }
            // Cartera destino
            Row(
                Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp).padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(if (cartera == null) "warning-outline" else "wallet-outline", 20.dp, C.sky)
                Column(Modifier.padding(start = 8.dp)) {
                    Text(if (cartera == null) "Sin cartera" else "${if (esIngreso) "A" else "Desde"} ${cartera.nombre}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (cartera?.isOwner == true) "Cartera propia" else "Cartera compartida", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
            }

            // Monto gigante
            Spacer(Modifier.weight(1f))
            Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.Top) {
                Text("S/", color = Color.White.copy(alpha = if (monto.isEmpty()) 0.35f else 0.85f), fontSize = 24.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp, end = 4.dp))
                Text(
                    formatTyping(monto), color = Color.White.copy(alpha = if (monto.isEmpty()) 0.3f else 1f), fontSize = if (monto.length > 7) 52.sp else 66.sp,
                    fontWeight = FontWeight.Medium, letterSpacing = (-1.5).sp, maxLines = 1,
                    modifier = Modifier.semantics { contentDescription = "monto" },
                )
            }
            Text(
                saldoMes?.let { val v = if (esIngreso) it + valor else it - valor; "Balance ${if (v < 0) "-" else "+"}S/ ${money(kotlin.math.abs(v))} después de esto" } ?: question,
                color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Spacer(Modifier.weight(1f))

            // Descripción y fecha
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    if (descripcion.isEmpty()) Text(descHint, color = Color.White.copy(alpha = 0.45f), fontSize = 14.sp, maxLines = 1)
                    StateTextField(
                        descripcion, { descripcion = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = com.savefinancial.saveio.ui.theme.Manrope),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        onDone = { focus.clearFocus() }, cursorColor = C.sky,
                        modifier = Modifier.fillMaxWidth().testTag("descripcion"),
                    )
                }
                DateField(fecha, { fecha = it }, dark = true)
            }
            // Categorías
            LazyRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { c ->
                    val active = catId == c.id
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = if (active) 1f else 0.12f), RoundedCornerShape(50))
                            .clickable { catId = if (active) null else c.id; haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
                            .semantics { contentDescription = c.nombre }.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Ico(c.icono.ifBlank { defaultIcon }, 15.dp, if (active) C.ink else Color.White.copy(alpha = 0.85f))
                        Text(c.nombre, color = if (active) C.ink else Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
            // Teclado
            AmountKeypad({ k -> focus.clearFocus(); monto = applyKey(monto, k) }, Modifier.padding(top = 12.dp))
            // Deslizar para guardar
            SlideToConfirm(
                when { cartera == null -> "Elige una cartera en Inicio"; valor <= 0 -> "Ingresa un monto"; descripcion.isBlank() -> "Agrega una descripción"; else -> "Desliza para ${submitText.lowercase()}" },
                enabled = listo, loading = loading, onConfirm = ::submit, modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

private fun guardarSinConexion(
    servicios: Servicios, error: Exception, tipo: TipoOperacion, carteraId: String, descripcion: String, monto: Double, categoria: String?, fecha: String?,
): Boolean {
    if (!servicios.banderas.activa(Bandera.MOVIMIENTOS_SIN_CONEXION) || ErrorApp.desde(error) !is ErrorApp.SinConexion) return false
    servicios.cola.encolar(tipo, carteraId, descripcion, monto, categoria, fecha)
    return true
}
