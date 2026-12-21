package com.savefinancial.saveio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.data.Categoria
import com.savefinancial.saveio.data.NuevaCategoria
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.currentUserId
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.components.customCategorias
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import com.savefinancial.saveio.ui.theme.hexColor
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

private val ICONOS = listOf(
    "restaurant-outline", "car-outline", "flash-outline", "medkit-outline",
    "game-controller-outline", "shirt-outline", "home-outline", "airplane-outline",
    "barbell-outline", "book-outline", "gift-outline", "paw-outline",
    "musical-notes-outline", "cafe-outline", "beer-outline", "bus-outline",
    "card-outline", "school-outline", "briefcase-outline", "receipt-outline",
)
// Colores para categorías propias: tonos de la paleta del logo
private val COLORES = listOf(
    "#1F75EE", "#10305F", "#0E9CC4", "#4F6BED", "#3FA9E8",
    "#5B6B86", "#1A5FD0", "#8ED0F6", "#2B5C9E", "#0A1F40",
)
private val CATEGORIAS_DEFAULT = listOf(
    Triple("Comida", "restaurant-outline", "#1F75EE"),
    Triple("Transporte", "car-outline", "#10305F"),
    Triple("Servicios", "flash-outline", "#0E9CC4"),
    Triple("Salud", "medkit-outline", "#4F6BED"),
    Triple("Ocio", "game-controller-outline", "#3FA9E8"),
    Triple("Otro", "receipt-outline", "#5B6B86"),
)

private val BORDER2 = Color(0xFFE8EDF5)
private val SOFT = Color(0xFFEFF4FF)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriasScreen() {
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    val uid = remember { currentUserId() }
    var cats by remember { mutableStateOf<List<Categoria>>(emptyList()) }
    var showModal by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Categoria?>(null) }
    var nombre by remember { mutableStateOf("") }
    var icono by remember { mutableStateOf(ICONOS[0]) }
    var color by remember { mutableStateOf(COLORES[0]) }
    var saving by remember { mutableStateOf(false) }

    suspend fun load() {
        if (uid != null) cats = runCatching { Repo.categorias(uid) }.getOrDefault(cats)
        customCategorias = cats // las listas, filtros e informe usan estas categorías
    }
    LaunchedEffect(Unit) { load() }

    fun openNew() { editing = null; nombre = ""; icono = ICONOS[0]; color = COLORES[0]; showModal = true }
    fun openEdit(c: Categoria) { editing = c; nombre = c.nombre; icono = c.icono; color = c.color; showModal = true }

    fun save() {
        if (nombre.isBlank() || uid == null) return
        saving = true
        scope.launch {
            runCatching {
                val e = editing
                if (e != null) supabase.from("categorias").update({
                    set("nombre", nombre.trim()); set("icono", icono); set("color", color)
                }) { filter { eq("id", e.id) } }
                else supabase.from("categorias").insert(NuevaCategoria(nombre.trim(), icono, color, uid))
            }.onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("Error", friendlyError(it)) }
            saving = false; showModal = false; load()
        }
    }

    fun delete(c: Categoria) = alerts.confirm("Eliminar categoría", "¿Eliminar \"${c.nombre}\"?", "Eliminar") {
        scope.launch { runCatching { Repo.deleteById("categorias", c.id) }.onFailure { if (it !is kotlinx.coroutines.CancellationException) alerts.show("No se pudo eliminar", friendlyError(it)) }; load() }
    }

    fun seedDefaults() {
        if (uid == null) return
        scope.launch {
            CATEGORIAS_DEFAULT.forEach { (n, i, c) -> runCatching { supabase.from("categorias").insert(NuevaCategoria(n, i, c, uid)) } }
            load()
        }
    }

    Column(Modifier.fillMaxSize().background(C.bg)) {
        Row(
            Modifier.fillMaxWidth()
                .statusBarsPadding().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Categorías", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            SquareIconButton("add", C.primary, SOFT, ::openNew, border = C.border, iconSize = 22.dp)
        }

        if (cats.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                Ico("pricetags-outline", 48.dp, BORDER2)
                Text("Sin categorías", color = C.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Crea las tuyas o usa las predeterminadas", color = C.textMid, fontSize = 13.sp, textAlign = TextAlign.Center)
                Row(
                    Modifier.padding(top = 4.dp).clip(RoundedCornerShape(13.dp)).background(C.primary).clickable(onClick = ::seedDefaults)
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Ico("download-outline", 16.dp, Color.White)
                    Text("Agregar categorías por defecto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Text(
                    "+ Crear categoría", color = C.textMid, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, BORDER2, RoundedCornerShape(12.dp)).clickable(onClick = ::openNew).padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(
                        Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(SOFT).border(1.dp, C.border, RoundedCornerShape(10.dp))
                            .clickable(onClick = ::seedDefaults).padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Ico("download-outline", 13.dp, C.primary)
                        Text("Agregar predeterminadas", color = C.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                items(cats, key = { it.id }) { c ->
                    val col = hexColor(c.color)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconBox(c.icono, col, col.copy(alpha = 0.133f), iconSize = 20.dp)
                        Text(c.nombre, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Ico("pencil-outline", 16.dp, Color(0xFF3B82F6), Modifier.tap { openEdit(c) }.padding(4.dp))
                        Ico("trash-outline", 16.dp, C.red, Modifier.tap { delete(c) }.padding(4.dp))
                    }
                }
            }
        }
    }

    if (showModal) AppSheet(onDismiss = { showModal = false }) {
        val col = hexColor(color)
        SheetTitle(if (editing != null) "Editar categoría" else "Nueva categoría")
        SectionLabel("Nombre", Modifier.padding(bottom = 8.dp), color = C.textMid)
        AppField(nombre, { nombre = it }, "Ej: Supermercado", fontSize = 15.sp, autoFocus = true)
        Spacer(Modifier.height(16.dp))
        SectionLabel("Ícono", Modifier.padding(bottom = 8.dp), color = C.textMid)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ICONOS.forEach { ic ->
                val sel = icono == ic
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(if (sel) col.copy(alpha = 0.133f) else C.bg)
                        .border(1.dp, if (sel) col else BORDER2, RoundedCornerShape(11.dp)).clickable { icono = ic },
                    contentAlignment = Alignment.Center,
                ) { Ico(ic, 20.dp, if (sel) col else C.textMid) }
            }
        }
        SectionLabel("Color", Modifier.padding(bottom = 8.dp), color = C.textMid)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 18.dp)) {
            COLORES.forEach { c ->
                val sel = color == c
                Box(
                    Modifier.size(36.dp).clip(CircleShape)
                        .then(if (sel) Modifier.border(2.5.dp, hexColor(c), CircleShape) else Modifier)
                        .clickable { color = c }.padding(5.dp).clip(CircleShape).background(hexColor(c)),
                    contentAlignment = Alignment.Center,
                ) { if (sel) Ico("checkmark", 14.dp, Color.White) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 18.dp).clip(RoundedCornerShape(12.dp)).background(C.bg).border(1.dp, BORDER2, RoundedCornerShape(12.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconBox(icono, col, col.copy(alpha = 0.133f), iconSize = 20.dp)
            Text(nombre.ifBlank { "Vista previa" }, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        PrimaryButton(
            if (saving) "Guardando..." else if (editing != null) "Guardar cambios" else "Crear categoría",
            ::save, enabled = !saving, radius = 14.dp,
        )
        Spacer(Modifier.height(8.dp))
        GhostButton("Cancelar", { showModal = false }, color = C.textMid)
    }
}
