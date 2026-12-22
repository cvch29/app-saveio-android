package com.savefinancial.saveio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.ui.theme.C

sealed interface Carga<out T> {
    data object Cargando : Carga<Nothing>
    data class Lista<T>(val valor: T) : Carga<T>
    data class Error(val mensaje: String) : Carga<Nothing>
}

class EstadoCarga<T>(val carga: Carga<T>, val recargar: () -> Unit)

@Composable
fun rememberMovimientos(carteraId: String?): EstadoCarga<List<Movimiento>> {
    var intento by remember { mutableIntStateOf(0) }
    val carga by produceState<Carga<List<Movimiento>>>(Carga.Cargando, carteraId, intento) {
        value = Carga.Cargando
        value = when (val r = carteraId?.let { cargarMovimientos(it) } ?: Resultado.Exito(emptyList())) {
            is Resultado.Exito -> Carga.Lista(r.valor)
            is Resultado.Fallo -> Carga.Error(mensajeDe(r.error))
        }
    }
    return EstadoCarga(carga) { intento++ }
}

@Composable
fun PantallaFuncion(
    titulo: String,
    sub: String?,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {},
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(C.bg)) {
        ScreenHeader(titulo, sub, onBack = onBack, trailing = trailing)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = contenido,
        )
    }
}

@Composable
fun <T> ContenidoCarga(estado: EstadoCarga<T>, contenido: @Composable (T) -> Unit) {
    when (val c = estado.carga) {
        Carga.Cargando -> Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = C.primary)
        }
        is Carga.Error -> EmptyState("warning-outline", c.mensaje, Modifier.fillMaxWidth().padding(top = 40.dp)) {
            PrimaryButton("Reintentar", estado.recargar, icon = "repeat-outline", radius = 14.dp)
        }
        is Carga.Lista -> contenido(c.valor)
    }
}

@Composable
fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().card(18.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = contenido)
}

@Composable
fun FilaDato(etiqueta: String, valor: String, color: Color = C.text, detalle: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(etiqueta, color = C.textMid, fontSize = 14.sp)
            if (detalle != null) Text(detalle, color = C.textMuted, fontSize = 12.sp)
        }
        Text(valor, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Separador() = HorizontalDivider(color = C.divider)

@Composable
fun NotaInfo(texto: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Ico("information-circle-outline", 18.dp, C.textSub)
        Text(texto, color = C.textSub, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

fun soles(valor: Double): String = "${if (valor < 0) "-" else ""}S/ ${money(kotlin.math.abs(valor))}"

private val DIA_MES = java.time.format.DateTimeFormatter.ofPattern("dd MMM", LocaleES)
private val DIA_MES_ANIO = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", LocaleES)

fun diaMes(fecha: java.time.LocalDate): String = fecha.format(DIA_MES)
fun diaMesAnio(fecha: java.time.LocalDate): String = fecha.format(DIA_MES_ANIO)
