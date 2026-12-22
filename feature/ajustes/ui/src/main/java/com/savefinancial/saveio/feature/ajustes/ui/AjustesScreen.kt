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
    var activas by remember { mutableStateOf(banderas.activas()) }
    fun guardar(nueva: Preferencias) {
        repo.guardar(nueva).valorOrNull()?.let { p = it; onCambio(it) }
    }

    PantallaFuncion("Ajustes", null, onBack) {
        SectionLabel("Período")
        Tarjeta {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Día de inicio del período", color = C.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Útil si te pagan a fin de mes. Afecta Presupuestos y Tendencias.", color = C.textSub, fontSize = 12.sp)
                }
                SquareIconButton("remove", C.primary, C.surface, { if (p.diaCorte > 1) guardar(p.copy(diaCorte = p.diaCorte - 1)) }, size = 32.dp)
                Text(p.diaCorte.toString(), color = C.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(0.12f))
                SquareIconButton("add", C.primary, C.surface, { if (p.diaCorte < 28) guardar(p.copy(diaCorte = p.diaCorte + 1)) }, size = 32.dp)
            }
        }
        SectionLabel("Moneda del conversor")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Moneda.entries.forEach { m -> FilterChip("${m.simbolo} ${m.codigo}", p.moneda == m, { guardar(p.copy(moneda = m)) }) }
        }
        SectionLabel("Avisar pagos con anticipación de")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Preferencias.DIAS_AVISO.forEach { d -> FilterChip(if (d == 1) "1 día" else "$d días", p.diasAviso == d, { guardar(p.copy(diasAviso = d)) }) }
        }
        SectionLabel("Funciones")
        Tarjeta {
            Bandera.entries.forEachIndexed { i, b ->
                if (i > 0) Separador()
                val disponible = banderas.disponible(b)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(b.descripcion, color = if (disponible) C.text else C.textMuted, fontSize = 14.sp)
                        if (!disponible) Text("Disponible con Premium", color = C.textSub, fontSize = 12.sp)
                    }
                    Switch(
                        checked = b in activas,
                        onCheckedChange = { banderas.forzar(b, it); activas = banderas.activas() },
                        enabled = disponible,
                        colors = SwitchDefaults.colors(checkedTrackColor = C.primary),
                    )
                }
            }
        }
        NotaInfo("Los ajustes se guardan en este dispositivo.")
    }
}
