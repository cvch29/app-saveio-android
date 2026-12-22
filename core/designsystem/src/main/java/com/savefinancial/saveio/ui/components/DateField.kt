package com.savefinancial.saveio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savefinancial.saveio.ui.theme.C
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val fmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", LocaleES)

fun dateLabel(d: LocalDate): String = when (d) {
    LocalDate.now() -> "Hoy"
    LocalDate.now().minusDays(1) -> "Ayer"
    else -> d.format(fmt).replaceFirstChar { it.uppercase() }
}

/**
 * Timestamp ISO para created_at. Si es hoy se usa la hora actual; para otro día se conserva
 * [keepTimeFrom] (al editar) o el mediodía, para que el movimiento no cambie de día por la zona horaria.
 */
fun isoTimestamp(d: LocalDate, keepTimeFrom: String? = null): String {
    val zone = ZoneId.systemDefault()
    val time = parseDate(keepTimeFrom)?.toLocalTime()
        ?: if (d == LocalDate.now()) LocalTime.now() else LocalTime.NOON
    return d.atTime(time).atZone(zone).toOffsetDateTime().toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(date: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier, background: Color = C.surface, dark: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    if (dark) Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f)).border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
            .clickable { open = true }.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico("calendar-outline", 15.dp, Color.White)
        Spacer(Modifier.width(6.dp))
        Text(dateLabel(date), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    } else Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(background).border(1.dp, C.border, RoundedCornerShape(14.dp))
            .clickable { open = true }.padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ico("calendar-outline", 18.dp, C.primary)
        Spacer(Modifier.width(10.dp))
        Text(dateLabel(date), color = C.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("Cambiar", color = C.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (open) {
        val today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("Aceptar", color = C.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar", color = C.textSub) } },
            colors = DatePickerDefaults.colors(containerColor = C.surface),
        ) {
            DatePicker(state, colors = DatePickerDefaults.colors(containerColor = C.surface, selectedDayContainerColor = C.primary, todayDateBorderColor = C.primary, todayContentColor = C.primary))
        }
    }
}
