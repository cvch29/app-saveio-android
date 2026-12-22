package com.savefinancial.saveio.feature.sincronizacion.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.RelojSistema
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.feature.sincronizacion.ColaPendientes
import com.savefinancial.saveio.feature.sincronizacion.OperacionPendiente
import com.savefinancial.saveio.feature.sincronizacion.ResumenSincronizacion
import com.savefinancial.saveio.feature.sincronizacion.TipoOperacion
import com.savefinancial.saveio.ui.components.AlertAction
import com.savefinancial.saveio.ui.components.AlertStyle
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.components.tap
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.launch

fun colaPendientes(almacen: AlmacenClaveValor) = ColaPendientes(almacen, RelojSistema)

suspend fun enviarOperacion(op: OperacionPendiente) = when (op.tipo) {
    TipoOperacion.GASTO -> Repo.insertGasto(NuevoGasto(op.descripcion, op.monto, op.carteraId, op.categoria, op.fecha))
    TipoOperacion.INGRESO -> Repo.insertIngreso(NuevoIngreso(op.descripcion, op.monto, op.categoria ?: "otro", op.carteraId, op.fecha))
}

suspend fun sincronizar(cola: ColaPendientes): ResumenSincronizacion = cola.procesar(::enviarOperacion)

@Composable
fun PendientesScreen(cola: ColaPendientes, onSincronizado: (Int) -> Unit, onBack: () -> Unit) {
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var todas by remember { mutableStateOf(cola.todas()) }
    var enviando by remember { mutableStateOf(false) }
    fun recargar() { todas = cola.todas() }

    PantallaFuncion("Pendientes de enviar", null, onBack) {
        if (todas.isEmpty()) {
            EmptyState("checkmark-circle-outline", "Todo está sincronizado.", Modifier.padding(top = 40.dp))
            NotaInfo("Si registras un movimiento sin conexión, se guarda aquí y se envía solo cuando vuelve la red.")
            return@PantallaFuncion
        }
        PrimaryButton(if (enviando) "Enviando…" else "Enviar ahora", {
            enviando = true
            scope.launch {
                cola.reanudar()
                val r = sincronizar(cola)
                enviando = false
                recargar()
                if (r.enviadas > 0) onSincronizado(r.enviadas)
                alerts.show(
                    if (r.sinConexion) "Sin conexión" else "Envío terminado",
                    "Enviados: ${r.enviadas}. Pendientes: ${r.pendientes}. Con error: ${r.fallidas}.",
                )
            }
        }, enabled = !enviando, icon = "send", radius = 14.dp)
        val (fallidas, pendientes) = todas.partition { it.fallida }
        if (pendientes.isNotEmpty()) Lista("En espera", pendientes, alerts, cola, ::recargar)
        if (fallidas.isNotEmpty()) Lista("No se pudieron enviar", fallidas, alerts, cola, ::recargar)
        NotaInfo("Toca un movimiento para reintentarlo o descartarlo.")
    }
}

@Composable
private fun Lista(titulo: String, ops: List<OperacionPendiente>, alerts: com.savefinancial.saveio.ui.components.AlertController, cola: ColaPendientes, recargar: () -> Unit) {
    SectionLabel(titulo)
    Tarjeta {
        ops.forEachIndexed { i, op ->
            if (i > 0) Separador()
            Row(
                Modifier.tap {
                    alerts.show(op.descripcion, op.ultimoError ?: "Aún no se intentó enviar.", listOf(
                        AlertAction("Cerrar", AlertStyle.Cancel),
                        AlertAction("Descartar", AlertStyle.Destructive) { cola.descartar(op.id); recargar() },
                        AlertAction("Reintentar") { cola.reintentarAhora(op.id); recargar() },
                    ))
                }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(op.descripcion, color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        (if (op.tipo == TipoOperacion.GASTO) "Gasto" else "Ingreso") + if (op.intentos > 0) " · ${op.intentos} intentos" else "",
                        color = if (op.fallida) C.red else C.textSub, fontSize = 12.sp,
                    )
                }
                Text(soles(op.monto), color = C.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

fun almacenSincronizacion(context: Context): AlmacenClaveValor =
    com.savefinancial.saveio.core.storage.AlmacenPreferencias(context, "saveio_pendientes")
