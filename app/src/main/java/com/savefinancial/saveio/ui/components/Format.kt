package com.savefinancial.saveio.ui.components

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

val LocaleES: Locale = Locale.forLanguageTag("es-PE")

fun money(v: Double): String = String.format(Locale.US, "%.2f", v)
fun money0(v: Double): String = String.format(Locale.US, "%.0f", v)
fun pct1(v: Double): String = String.format(Locale.US, "%.1f", v)

/** Balance con signo: "+S/ 10.00" / "S/ 10.00" (igual que la app original). */
fun signedSoles(v: Double): String = "${if (v >= 0) "+" else ""}S/ ${money(abs(v))}"

fun parseDate(iso: String?): ZonedDateTime? = try {
    iso?.let { OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault()) }
} catch (_: Exception) {
    try { iso?.let { java.time.LocalDateTime.parse(it).atZone(ZoneId.systemDefault()) } } catch (_: Exception) { null }
}

fun localDate(iso: String?): LocalDate? = parseDate(iso)?.toLocalDate()

private val fmtDayMonth = DateTimeFormatter.ofPattern("dd MMM", LocaleES)
private val fmtDayMonthYear = DateTimeFormatter.ofPattern("dd MMM yyyy", LocaleES)
private val fmtShort = DateTimeFormatter.ofPattern("d/M/yyyy", LocaleES)
private val fmtLong = DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", LocaleES)

fun fmtDayMonth(iso: String?) = parseDate(iso)?.format(fmtDayMonth).orEmpty()
fun fmtDayMonthYear(iso: String?) = parseDate(iso)?.format(fmtDayMonthYear).orEmpty()
fun fmtShortDate(iso: String?) = parseDate(iso)?.format(fmtShort).orEmpty()
fun fmtLongToday(): String = LocalDate.now().format(fmtLong)

val MESES = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
val MESES_FULL = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")

/** Traduce los errores de Supabase Auth / red a mensajes comprensibles. */
fun friendlyError(e: Throwable): String {
    val raw = buildString {
        append(e.message.orEmpty())
        (e as? io.github.jan.supabase.auth.exception.AuthRestException)?.let { append(" "); append(it.error) }
    }.lowercase()
    return when {
        "invalid_credentials" in raw || "invalid login" in raw -> "Correo o contraseña incorrectos."
        "email_not_confirmed" in raw || "not confirmed" in raw -> "Confirma tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada."
        "user_already_exists" in raw || "already registered" in raw -> "Ya existe una cuenta con este correo."
        "weak_password" in raw -> "La contraseña es demasiado débil. Usa al menos 6 caracteres."
        "same_password" in raw -> "La nueva contraseña debe ser distinta a la actual."
        "rate_limit" in raw || "too many" in raw -> "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
        "validation_failed" in raw || "invalid format" in raw -> "El correo electrónico no es válido."
        e is java.io.IOException || "unable to resolve host" in raw || "timeout" in raw || "failed to connect" in raw ->
            "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
        else -> e.message?.lineSequence()?.firstOrNull { it.isNotBlank() } ?: "Ocurrió un error"
    }
}
