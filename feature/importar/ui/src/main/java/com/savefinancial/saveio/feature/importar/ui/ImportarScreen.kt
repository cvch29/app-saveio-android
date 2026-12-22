package com.savefinancial.saveio.feature.importar.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.feature.importar.Importador
import com.savefinancial.saveio.feature.importar.Lectura
import com.savefinancial.saveio.feature.importar.PlanImportacion
import com.savefinancial.saveio.ui.components.CATS_INGRESO
import com.savefinancial.saveio.ui.components.EmptyState
import com.savefinancial.saveio.ui.components.FilaDato
import com.savefinancial.saveio.ui.components.GhostButton
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.components.cargarMovimientos
import com.savefinancial.saveio.ui.components.diaMesAnio
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.components.isoTimestamp
import com.savefinancial.saveio.ui.components.mensajeDe
import com.savefinancial.saveio.ui.components.soles
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

private const val TAMANO_MAXIMO = 2 * 1024 * 1024

private fun leerTexto(context: Context, uri: Uri): String {
    val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo.")
    return stream.use { s ->
        val salida = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val leidos = s.read(buffer)
            if (leidos < 0) break
            salida.write(buffer, 0, leidos)
            if (salida.size() > TAMANO_MAXIMO) throw IOException("El archivo supera los 2 MB.")
        }
        salida.toString(Charsets.UTF_8.name())
    }
}

private suspend fun guardar(m: Movimiento, carteraId: String) {
    val fecha = isoTimestamp(m.fecha)
    if (m.tipo == TipoMovimiento.GASTO) {
        val descripcion = if (m.categoria.isBlank() || m.descripcion.endsWith(")")) m.descripcion else "${m.descripcion} (${m.categoria})"
        Repo.insertGasto(NuevoGasto(descripcion, m.monto, carteraId, null, fecha))
    } else {
        val categoria = CATS_INGRESO.firstOrNull { Importador.normalizar(it.nombre) == Importador.normalizar(m.categoria) }?.id ?: "otro"
        Repo.insertIngreso(NuevoIngreso(m.descripcion, m.monto, categoria, carteraId, fecha))
    }
}

@Composable
fun ImportarScreen(cartera: Cartera?, onBack: () -> Unit, onImportado: (Int) -> Unit) {
    val ctx = LocalContext.current
    val alerts = LocalAlerts.current
    val scope = rememberCoroutineScope()
    var plan by remember { mutableStateOf<PlanImportacion?>(null) }
    var leyendo by remember { mutableStateOf(false) }
    var progreso by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = cartera?.id ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        leyendo = true
        scope.launch {
            try {
                val texto = withContext(Dispatchers.IO) { leerTexto(ctx, uri) }
                val existentes = when (val r = cargarMovimientos(id)) {
                    is Resultado.Exito -> r.valor
                    is Resultado.Fallo -> { alerts.show("No se pudo leer la cartera", mensajeDe(r.error)); return@launch }
                }
                when (val l = withContext(Dispatchers.Default) { Importador.leer(texto, existentes, LocalDate.now()) }) {
                    is Lectura.Invalido -> alerts.show("Archivo no válido", l.motivo)
                    is Lectura.Plan -> plan = l.plan
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                alerts.show("No se pudo leer el archivo", friendlyError(e))
            } finally {
                leyendo = false
            }
        }
    }

    fun importar(p: PlanImportacion) {
        val id = cartera?.id ?: return
        scope.launch {
            var hechas = 0
            val fallidas = mutableListOf<Int>()
            p.nuevas.forEachIndexed { i, fila ->
                progreso = i to p.nuevas.size
                try { guardar(fila.movimiento, id); hechas++ } catch (e: CancellationException) { throw e } catch (_: Exception) { fallidas += fila.numero }
            }
            progreso = null
            plan = null
            if (hechas > 0) onImportado(hechas)
            alerts.show(
                "Importación terminada",
                buildString {
                    append(if (hechas == 1) "Se importó 1 movimiento." else "Se importaron $hechas movimientos.")
                    if (fallidas.isNotEmpty()) append(" No se pudieron guardar las filas ${fallidas.take(10).joinToString()}${if (fallidas.size > 10) "…" else ""}.")
                },
            )
        }
    }

    PantallaFuncion("Importar movimientos", cartera?.nombre, onBack) {
        if (cartera == null) {
            EmptyState("wallet-outline", "Crea o elige una cartera para importar movimientos.", Modifier.padding(top = 40.dp))
            return@PantallaFuncion
        }
        val p = plan
        val avance = progreso
        when {
            avance != null -> Tarjeta {
                Text("Importando ${avance.first + 1} de ${avance.second}…", color = C.text, fontSize = 15.sp)
            }
            p == null -> {
                NotaInfo("Elige un archivo CSV con columnas de fecha y monto. También se reconocen descripción, categoría, tipo (gasto o ingreso) y las columnas cargo y abono de los extractos bancarios. Sirve el archivo que genera Exportar.")
                PrimaryButton(if (leyendo) "Leyendo archivo…" else "Elegir archivo CSV", { selector.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }, enabled = !leyendo, icon = "document-text-outline", radius = 14.dp)
            }
            else -> {
                Tarjeta {
                    FilaDato("Filas leídas", p.total.toString())
                    FilaDato("Nuevas para importar", p.nuevas.size.toString(), C.green)
                    FilaDato("Ya registradas (se omiten)", p.duplicadas.size.toString())
                    FilaDato("Con errores (se omiten)", p.errores.size.toString(), if (p.errores.isEmpty()) C.text else C.red)
                }
                if (p.nuevas.isNotEmpty()) {
                    SectionLabel("Vista previa")
                    Tarjeta {
                        p.nuevas.take(5).forEachIndexed { i, f ->
                            if (i > 0) Separador()
                            val m = f.movimiento
                            FilaDato(m.descripcion, (if (m.tipo == TipoMovimiento.INGRESO) "+" else "-") + soles(m.monto), detalle = "${m.categoria} · ${diaMesAnio(m.fecha)}")
                        }
                    }
                }
                if (p.errores.isNotEmpty()) {
                    SectionLabel("Errores")
                    Tarjeta {
                        p.errores.take(10).forEach { Text("Fila ${it.numero}: ${it.motivo}", color = C.textMid, fontSize = 13.sp) }
                        if (p.errores.size > 10) Text("y ${p.errores.size - 10} más", color = C.textMuted, fontSize = 12.sp)
                    }
                }
                PrimaryButton(
                    if (p.nuevas.size == 1) "Importar 1 movimiento" else "Importar ${p.nuevas.size} movimientos",
                    { importar(p) }, enabled = p.nuevas.isNotEmpty(), radius = 14.dp,
                )
                GhostButton("Elegir otro archivo", { plan = null })
            }
        }
    }
}
