package com.savefinancial.saveio.feature.ajustes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.core.featureflags.Banderas
import com.savefinancial.saveio.core.money.Moneda
import com.savefinancial.saveio.feature.ajustes.Preferencias
import com.savefinancial.saveio.feature.ajustes.RepositorioPreferencias
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.Separador
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.theme.C

@Composable
fun AjustesScreen(repo: RepositorioPreferencias, banderas: Banderas, onCambio: (Preferencias) -> Unit, onBack: () -> Unit) {
    var p by remember { mutableStateOf(repo.leer()) }
    fun guardar(nueva: Preferencias) {
        if (nueva == p) return
        repo.guardar(nueva).valorOrNull()?.let { p = it; onCambio(it) }
    }

    PantallaFuncion("Ajustes", null, onBack) {
        PeriodoSection(p.diaCorte) { guardar(p.moverDiaCorte(it)) }
        SectionLabel("Moneda del conversor")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Moneda.entries.forEach { m -> FilterChip("${m.simbolo} ${m.codigo}", p.moneda == m, { guardar(p.copy(moneda = m)) }) }
        }
        SectionLabel("Avisar pagos con anticipación de")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Preferencias.DIAS_AVISO.forEach { d -> FilterChip(Preferencias.etiquetaDias(d), p.diasAviso == d, { guardar(p.copy(diasAviso = d)) }) }
        }
        FuncionesSection(banderas)
        NotaInfo("Los ajustes se guardan en este dispositivo.")
    }
}

@Composable
private fun PeriodoSection(diaCorte: Int, onMover: (Int) -> Unit) {
    SectionLabel("Período")
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Día de inicio del período", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Útil si te pagan a fin de mes. Afecta Presupuestos y Tendencias.", color = C.textSub, fontSize = 12.sp)
            }
            SquareIconButton("remove", C.primary, C.surface, { onMover(-1) }, size = 32.dp)
            Text(diaCorte.toString(), color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(0.12f))
            SquareIconButton("add", C.primary, C.surface, { onMover(1) }, size = 32.dp)
        }
    }
}

@Composable
private fun FuncionesSection(banderas: Banderas) {
    var activas by remember { mutableStateOf(banderas.activas()) }
    SectionLabel("Funciones")
    Tarjeta {
        Bandera.entries.forEachIndexed { i, b ->
            if (i > 0) Separador()
            FilaBandera(b, banderas.disponible(b), b in activas) { banderas.forzar(b, it); activas = banderas.activas() }
        }
    }
}

@Composable
private fun FilaBandera(bandera: Bandera, disponible: Boolean, activa: Boolean, onCambio: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(bandera.descripcion, color = if (disponible) C.text else C.textMuted, fontSize = 14.sp)
            if (!disponible) Text("Disponible con Premium", color = C.textSub, fontSize = 12.sp)
        }
        Switch(checked = activa, onCheckedChange = onCambio, enabled = disponible, colors = SwitchDefaults.colors(checkedTrackColor = C.primary))
    }
}
