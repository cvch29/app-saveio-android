package com.savefinancial.saveio.feature.conversor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.RelojSistema
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.money.LectorMontos
import com.savefinancial.saveio.core.money.Moneda
import com.savefinancial.saveio.core.storage.AlmacenPreferencias
import com.savefinancial.saveio.feature.conversor.RepositorioTasas
import com.savefinancial.saveio.ui.components.AppField
import com.savefinancial.saveio.ui.components.FilterChip
import com.savefinancial.saveio.ui.components.NotaInfo
import com.savefinancial.saveio.ui.components.PantallaFuncion
import com.savefinancial.saveio.ui.components.PrimaryButton
import com.savefinancial.saveio.ui.components.SectionLabel
import com.savefinancial.saveio.ui.components.SquareIconButton
import com.savefinancial.saveio.ui.components.Tarjeta
import com.savefinancial.saveio.ui.theme.C
import java.time.Instant

@Composable
fun ConversorScreen(monedaPrincipal: Moneda, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { RepositorioTasas(AlmacenPreferencias(ctx, "saveio_tasas"), RelojSistema) }
    var tasas by remember { mutableStateOf(repo.leer()) }
    var monto by remember { mutableStateOf("100") }
    var origen by remember { mutableStateOf(if (monedaPrincipal == Moneda.PEN) Moneda.USD else monedaPrincipal) }
    var destino by remember { mutableStateOf(Moneda.PEN) }
    val textos = remember { mutableStateOf(Moneda.entries.filter { it != Moneda.PEN }.associateWith { m -> tasas.tasas[m]?.toPlainString().orEmpty() }) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    PantallaFuncion("Conversor de monedas", "Con tu propio tipo de cambio", onBack) {
        Tarjeta {
            AppField(monto, { monto = it }, "Monto", keyboardType = KeyboardType.Decimal, leadingIcon = "cash-outline")
            Text("De", color = C.textSub, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Moneda.entries.forEach { m -> FilterChip(m.codigo, origen == m, { origen = m }) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("A", color = C.textSub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                SquareIconButton("swap-horizontal", C.primary, C.surface, { val o = origen; origen = destino; destino = o }, size = 32.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Moneda.entries.forEach { m -> FilterChip(m.codigo, destino == m, { destino = m }) } }
            val leido = LectorMontos.leer(monto, origen)
            val resultado = leido?.let { tasas.convertir(it, destino) }
            Text(
                when {
                    leido == null -> "Ingresa un monto válido"
                    resultado is Resultado.Exito -> "${leido.formatear()} = ${resultado.valor.formatear()}"
                    resultado is Resultado.Fallo -> resultado.error.mensaje
                    else -> ""
                },
                color = if (resultado is Resultado.Exito) C.text else C.orange,
                fontSize = if (resultado is Resultado.Exito) 20.sp else 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        SectionLabel("Tipo de cambio (soles por unidad)")
        Tarjeta {
            Moneda.entries.filter { it != Moneda.PEN }.forEach { m ->
                AppField(textos.value[m].orEmpty(), { v -> textos.value = textos.value + (m to v); mensaje = null }, "1 ${m.codigo} = ? PEN", keyboardType = KeyboardType.Decimal, leadingIcon = "trending-up-outline")
            }
            mensaje?.let { Text(it, color = if (it.startsWith("Guardado")) C.green else C.red, fontSize = 13.sp) }
            PrimaryButton("Guardar tipo de cambio", {
                var error: String? = null
                textos.value.filterValues { it.isNotBlank() }.forEach { (m, v) ->
                    when (val r = repo.guardar(m, v)) {
                        is Resultado.Exito -> tasas = r.valor
                        is Resultado.Fallo -> error = "${m.codigo}: ${r.error.mensaje}"
                    }
                }
                mensaje = error ?: "Guardado"
            })
        }
        if (tasas.desactualizado(Instant.now())) NotaInfo("Tu tipo de cambio tiene más de 7 días o no está configurado. Actualízalo para obtener conversiones confiables.")
    }
}
