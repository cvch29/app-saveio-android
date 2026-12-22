package com.savefinancial.saveio.core.datetime

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object Fechas {
    val LOCALE: Locale = Locale.forLanguageTag("es-PE")
    private val MESES = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")
    private val SOLO_FECHA = listOf("yyyy-MM-dd", "dd/MM/yyyy", "d/M/yyyy", "dd-MM-yyyy", "d-M-yyyy", "dd.MM.yyyy", "yyyy/MM/dd", "dd/MM/yy")
        .map { DateTimeFormatter.ofPattern(it, LOCALE) }

    fun fechaLocal(texto: String?, zona: ZoneId = ZoneId.systemDefault()): LocalDate? {
        val t = texto?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        intentar { return OffsetDateTime.parse(t).atZoneSameInstant(zona).toLocalDate() }
        intentar { return ZonedDateTime.parse(t).withZoneSameInstant(zona).toLocalDate() }
        intentar { return LocalDateTime.parse(t.replace(' ', 'T')).toLocalDate() }
        intentar { return OffsetDateTime.parse(t.replace(' ', 'T').replace(Regex("([+-]\\d{2})$"), "$1:00")).atZoneSameInstant(zona).toLocalDate() }
        for (f in SOLO_FECHA) intentar { return LocalDate.parse(t, f) }
        return null
    }

    fun nombreMes(mes: YearMonth, conAnio: Boolean = true): String {
        val nombre = MESES[mes.monthValue - 1].replaceFirstChar { it.titlecase(LOCALE) }
        return if (conAnio) "$nombre ${mes.year}" else nombre
    }

    fun nombreMesCorto(mes: Int): String = MESES[mes - 1].take(3).replaceFirstChar { it.titlecase(LOCALE) }

    private inline fun intentar(bloque: () -> Unit) {
        try { bloque() } catch (_: DateTimeParseException) { }
    }
}
