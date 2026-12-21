package com.savefinancial.saveio.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import android.graphics.Color as AColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.data.Gasto
import com.savefinancial.saveio.data.Ingreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.ui.components.detectGastoCat
import com.savefinancial.saveio.ui.components.ingresoCat
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.signedSoles
import com.savefinancial.saveio.ui.LocalApp
import com.savefinancial.saveio.ui.components.Ico
import com.savefinancial.saveio.ui.components.IconBox
import com.savefinancial.saveio.ui.components.LocalAlerts
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.fmtLongToday
import com.savefinancial.saveio.ui.components.fmtShortDate
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.theme.C
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun csvEscape(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

internal data class Fila(val tipo: String, val descripcion: String, val categoria: String, val monto: Double, val fecha: String?, val ingreso: Boolean)

internal fun filas(gastos: List<Gasto>, ingresos: List<Ingreso>): List<Fila> =
    (gastos.map { Fila("Gasto", it.descripcion, detectGastoCat(it.descripcion), it.monto, it.createdAt, false) } +
        ingresos.map { Fila("Ingreso", it.descripcion, ingresoCat(it.categoria).nombre, it.monto, it.createdAt, true) })
        .sortedByDescending { parseDate(it.fecha)?.toInstant() }

internal fun toCSV(rows: List<Fila>, cartera: String): String =
    "Cartera,Tipo,Descripcion,Categoria,Monto,Fecha\n" + rows.joinToString("\n") {
        "${csvEscape(cartera)},${it.tipo},${csvEscape(it.descripcion)},${csvEscape(it.categoria)},${money(it.monto)},${csvEscape(fmtShortDate(it.fecha))}"
    }

/** Reporte PDF real (A4) dibujado con PdfDocument: encabezado, tabla paginada y totales. */
private fun writePDF(file: File, rows: List<Fila>, cartera: Cartera) {
    val W = 595; val H = 842; val M = 40f
    val blue = AColor.parseColor("#2563EB"); val dark = AColor.parseColor("#1E293B"); val muted = AColor.parseColor("#64748B")
    val line = AColor.parseColor("#E2E8F0"); val zebra = AColor.parseColor("#F8FAFC")
    val green = AColor.parseColor("#10B981"); val red = AColor.parseColor("#EF4444")
    fun paint(size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; textAlign = align
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    val fill = Paint().apply { style = Paint.Style.FILL }
    val cols = floatArrayOf(M, M + 60, M + 300, W - M - 80)   // Tipo, Descripción, Monto(der.), Fecha
    val doc = PdfDocument()
    var pageNo = 0
    lateinit var page: PdfDocument.Page
    lateinit var c: Canvas
    var y = 0f

    fun header() {
        val h = paint(10f, AColor.WHITE, bold = true)
        fill.color = blue; c.drawRect(M, y, W - M, y + 24, fill)
        c.drawText("Tipo", cols[0] + 8, y + 16, h); c.drawText("Descripción", cols[1] + 8, y + 16, h)
        c.drawText("Monto", cols[3] - 12, y + 16, paint(10f, AColor.WHITE, true, Paint.Align.RIGHT)); c.drawText("Fecha", cols[3] + 8, y + 16, h)
        y += 24
    }
    fun newPage(first: Boolean) {
        if (pageNo > 0) doc.finishPage(page)
        pageNo++
        page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create()); c = page.canvas
        y = M
        if (first) {
            c.drawText("saveio", M, y + 18, paint(20f, blue, true)); y += 40
            c.drawText(cartera.nombre, M, y + 16, paint(18f, dark, true)); y += 24
            c.drawText("Reporte generado el ${fmtLongToday()}", M, y + 12, paint(10f, muted)); y += 28
        }
        header()
        c.drawText("Página $pageNo", W - M, H - 20f, paint(8f, muted, align = Paint.Align.RIGHT))
    }

    newPage(first = true)
    val body = paint(9.5f, dark); val bodyR = paint(9.5f, dark, align = Paint.Align.RIGHT)
    rows.forEachIndexed { i, r ->
        if (y + 22 > H - 70) newPage(first = false)
        if (i % 2 == 1) { fill.color = zebra; c.drawRect(M, y, W - M, y + 22, fill) }
        c.drawText(r.tipo, cols[0] + 8, y + 15, paint(9.5f, if (r.ingreso) green else red, true))
        val desc = TextUtils.ellipsize(r.descripcion, body, cols[2] - cols[1] + 40, TextUtils.TruncateAt.END).toString()
        c.drawText(desc, cols[1] + 8, y + 15, body)
        c.drawText("${if (r.ingreso) "+" else "-"}S/ ${money(r.monto)}", cols[3] - 12, y + 15, bodyR)
        c.drawText(fmtShortDate(r.fecha), cols[3] + 8, y + 15, body)
        fill.color = line; c.drawRect(M, y + 22, W - M, y + 23, fill)
        y += 23
    }
    if (y + 70 > H - 40) newPage(first = false)
    val tI = rows.filter { it.ingreso }.sumOf { it.monto }; val tG = rows.filter { !it.ingreso }.sumOf { it.monto }
    y += 20
    val right = W - M
    c.drawText("Ingresos: +S/ ${money(tI)}", right, y, paint(11f, green, true, Paint.Align.RIGHT)); y += 16
    c.drawText("Gastos: -S/ ${money(tG)}", right, y, paint(11f, red, true, Paint.Align.RIGHT)); y += 18
    c.drawText("Balance: ${signedSoles(tI - tG)}", right, y, paint(13f, blue, true, Paint.Align.RIGHT))
    doc.finishPage(page)
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
}

private fun shareFile(context: Context, file: File, mime: String, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title))
}

@Composable
fun ExportarScreen() {
    val app = LocalApp.current
    val alerts = LocalAlerts.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cartera = app.activeCartera
    var loading by remember { mutableStateOf<String?>(null) }

    fun export(kind: String) {
        val c = cartera ?: run { alerts.show("Selecciona una cartera primero"); return }
        loading = kind
        scope.launch {
            try {
                val rows = filas(Repo.gastos(c.id), Repo.ingresos(c.id))
                if (rows.isEmpty()) { alerts.show("Sin movimientos", "Esta cartera no tiene gastos ni ingresos para exportar"); return@launch }
                val base = "saveio_${c.nombre.replace(Regex("[^A-Za-z0-9_-]+"), "_")}_${System.currentTimeMillis()}"
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = withContext(Dispatchers.IO) {
                    if (kind == "csv") File(dir, "$base.csv").apply { writeText("\uFEFF" + toCSV(rows, c.nombre)) } // BOM: Excel detecta UTF-8
                    else File(dir, "$base.pdf").also { writePDF(it, rows, c) }
                }
                if (kind == "csv") shareFile(context, file, "text/csv", "Exportar CSV")
                else shareFile(context, file, "application/pdf", "Exportar PDF")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                alerts.show(if (kind == "csv") "Error exportando CSV" else "Error exportando PDF", friendlyError(e))
            } finally { loading = null }
        }
    }

    val border = Color(0xFFE8EDF5)
    Column(Modifier.fillMaxSize().background(C.bg)) {
        Text(
            "Exportar datos", color = C.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
                .statusBarsPadding().padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 16.dp),
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 24.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .border(1.dp, border, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Ico("wallet-outline", 18.dp, C.primary)
                Column(Modifier.weight(1f)) {
                    Text("Exportando cartera", color = C.textMid, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(cartera?.nombre ?: "Ninguna seleccionada", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
                }
                if (cartera == null) Ico("warning-outline", 18.dp, C.orange)
            }

            SectionLabel("Formato", Modifier.padding(bottom = 12.dp), color = C.textMid)
            ExportCard("grid-outline", Color(0xFF22C55E), "Excel / CSV", "Compatible con Excel, Google Sheets y Numbers", loading == "csv", loading == null) { export("csv") }
            ExportCard("document-text-outline", C.red, "PDF", "Reporte listo para imprimir o compartir", loading == "pdf", loading == null) { export("pdf") }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .border(1.dp, border, RoundedCornerShape(12.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Ico("information-circle-outline", 16.dp, C.textMid)
                Text("Se exportan los gastos e ingresos de la cartera activa.", color = C.textMid, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun ExportCard(icon: String, color: Color, title: String, desc: String, loading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).alpha(if (loading) 0.6f else 1f).clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, Color(0xFFE8EDF5), RoundedCornerShape(16.dp)).clickable(enabled = enabled, onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBox(icon, color, color.copy(alpha = 0.133f), 52.dp, 14.dp, 26.dp)
        Column(Modifier.weight(1f)) {
            Text(title, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 3.dp))
            Text(desc, color = C.textMid, fontSize = 12.sp, lineHeight = 16.sp)
        }
        if (loading) CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        else Ico("download-outline", 20.dp, color)
    }
}
