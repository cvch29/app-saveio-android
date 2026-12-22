package com.savefinancial.saveio.feature.vencimientos.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.RelojSistema
import com.savefinancial.saveio.core.storage.AlmacenPreferencias
import com.savefinancial.saveio.feature.vencimientos.Estado
import com.savefinancial.saveio.feature.vencimientos.EstadoVencimiento
import com.savefinancial.saveio.feature.vencimientos.Frecuencia
import com.savefinancial.saveio.feature.vencimientos.RepositorioVencimientos
import com.savefinancial.saveio.ui.components.AlertAction
import com.savefinancial.saveio.ui.components.AlertStyle
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.AppSheet
import com.savefinancial.saveio.ui.components.DateField
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.SheetTitle
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.diaMesAnio
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import java.time.LocalDate

fun repositorioVencimientos(context: Context) = RepositorioVencimientos(AlmacenPreferencias(context, "saveio_vencimientos"), RelojSistema)

private fun colorEstado(e: Estado): Color = when (e) {
    Estado.VENCIDO -> C.red
    Estado.PROXIMO -> C.orange
    Estado.PENDIENTE -> C.textSub
    Estado.PAGADO -> C.green
}

private fun textoDias(e: EstadoVencimiento): String {
    val dias = e.diasRestantes ?: return "Pagado"
    return when {
        dias < -1 -> "Venció hace ${-dias} días"
        dias == -1L -> "Venció ayer"
        dias == 0L -> "Vence hoy"
        dias == 1L -> "Vence mañana"
        else -> "Vence en $dias días"
    }
}

@Composable
fun VencimientosScreen(diasAviso: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val alerts = LocalAlerts.current
    val repo = remember { repositorioVencimientos(ctx) }
    var estados by remember { mutableStateOf(repo.estados(diasAviso)) }
    var nuevo by remember { mutableStateOf(false) }
    fun recargar() { estados = repo.estados(diasAviso) }

    PantallaFuncion("Pagos por vencer", "Aviso con $diasAviso días de anticipación", onBack, trailing = {
        SquareIconButton("add", Color.White, C.primary, { nuevo = true }, radius = 12.dp)
    }) {
        if (estados.isEmpty()) {
            EmptyState("calendar-outline", "Registra tus pagos fijos (alquiler, luz, tarjeta) y te avisaremos antes de que venzan.", Modifier.padding(top = 40.dp)) {
                PrimaryButton("Agregar pago", { nuevo = true }, icon = "add", radius = 14.dp)
            }
        } else {
            val porAtender = estados.count { it.estado == Estado.VENCIDO || it.estado == Estado.PROXIMO }
            if (porAtender > 0) SectionLabel(if (porAtender == 1) "1 pago necesita atención" else "$porAtender pagos necesitan atención", color = C.orange)
            Tarjeta {
                estados.forEachIndexed { i, e ->
                    if (i > 0) Separador()
                    Row(
                        Modifier.fillMaxWidth().tap {
                            alerts.show(
                                e.vencimiento.nombre, "${soles(e.vencimiento.monto)} · ${e.vencimiento.frecuencia.etiqueta}",
                                listOfNotNull(
                                    AlertAction("Cerrar", AlertStyle.Cancel),
                                    AlertAction("Eliminar", AlertStyle.Destructive) { repo.eliminar(e.vencimiento.id); recargar() },
                                    if (e.estado != Estado.PAGADO) AlertAction("Marcar pagado") { repo.marcarPagado(e.vencimiento.id); recargar() } else null,
                                ),
                            )
                        }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBox("calendar-outline", colorEstado(e.estado), C.surface2, box = 36.dp, radius = 18.dp)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(e.vencimiento.nombre, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOfNotNull(e.estado.etiqueta, textoDias(e).takeIf { e.estado != Estado.PAGADO }, e.fecha?.let(::diaMesAnio)).joinToString(" · "),
                                color = colorEstado(e.estado), fontSize = 12.sp,
                            )
                        }
                        Text(soles(e.vencimiento.monto), color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            NotaInfo("Toca un pago para marcarlo como pagado o eliminarlo. Se guardan en este dispositivo.")
        }
    }

    if (nuevo) HojaNuevo(onDismiss = { nuevo = false }) { nombre, monto, frecuencia, fecha ->
        val r = repo.agregar(nombre, monto, frecuencia, fecha)
        r.errorOrNull()?.let { return@HojaNuevo it.mensaje }
        nuevo = false
        recargar()
        null
    }
}

@Composable
private fun HojaNuevo(onDismiss: () -> Unit, onGuardar: (String, Double?, Frecuencia, LocalDate) -> String?) {
    var nombre by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var frecuencia by remember { mutableStateOf(Frecuencia.MENSUAL) }
    var fecha by remember { mutableStateOf(LocalDate.now()) }
    var error by remember { mutableStateOf<String?>(null) }
    AppSheet(onDismiss) {
        SheetTitle("Nuevo pago", "Indica cuándo vence el próximo pago.")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppField(nombre, { nombre = it; error = null }, "Nombre (ej. Alquiler)", leadingIcon = "document-text-outline")
            AppField(monto, { monto = it; error = null }, "Monto (S/)", keyboardType = KeyboardType.Decimal, leadingIcon = "cash-outline")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Frecuencia.entries.forEach { f -> FilterChip(f.etiqueta, frecuencia == f, { frecuencia = f }) }
            }
            DateField(fecha, { fecha = it }, background = C.bg)
        }
        error?.let { Text(it, color = C.red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Guardar", { error = onGuardar(nombre, monto.replace(',', '.').toDoubleOrNull(), frecuencia, fecha) })
    }
}
