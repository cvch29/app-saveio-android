package com.savefinancial.saveio.domain

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

/**
 * Movimiento que se registra solo cada mes (alquiler, suscripciones, sueldo…).
 * [proxima] es la próxima fecha pendiente (ISO yyyy-MM-dd).
 */
@Serializable
data class Recurrente(
    val id: String,
    val carteraId: String,
    val descripcion: String,
    val monto: Double,
    val categoria: String,
    val dia: Int,
    val ingreso: Boolean = false,
    val proxima: String,
)

object Recurrencia {
    /** Fecha del día [dia] en el mes dado; si el mes es más corto, el último día. */
    fun fechaEn(mes: YearMonth, dia: Int): LocalDate = mes.atDay(dia.coerceIn(1, mes.lengthOfMonth()))

    /** Primera fecha de cobro a partir de [desde] (incluido). */
    fun primera(dia: Int, desde: LocalDate): LocalDate {
        val este = fechaEn(YearMonth.from(desde), dia)
        return if (!este.isBefore(desde)) este else fechaEn(YearMonth.from(desde).plusMonths(1), dia)
    }

    /** Fechas vencidas hasta [hoy] (incluido) y la siguiente fecha pendiente. */
    fun vencidas(r: Recurrente, hoy: LocalDate): Pair<List<LocalDate>, LocalDate> {
        var f = LocalDate.parse(r.proxima)
        val out = mutableListOf<LocalDate>()
        // Tope de seguridad: como mucho un año de atrasos
        while (!f.isAfter(hoy) && out.size < 12) {
            out += f
            f = fechaEn(YearMonth.from(f).plusMonths(1), r.dia)
        }
        return out to f
    }
}

/** Lista de recurrentes guardada en el dispositivo, igual que el presupuesto. */
object RecurrentesStore {
    private const val PREFS = "saveio_recurrentes"
    private val json = Json { ignoreUnknownKeys = true }
    fun all(ctx: Context): List<Recurrente> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", null)
            ?.let { runCatching { json.decodeFromString<List<Recurrente>>(it) }.getOrNull() } ?: emptyList()
    fun save(ctx: Context, items: List<Recurrente>) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("items", json.encodeToString(items)).apply()
    fun upsert(ctx: Context, r: Recurrente) = save(ctx, all(ctx).filter { it.id != r.id } + r)
    fun remove(ctx: Context, id: String) = save(ctx, all(ctx).filter { it.id != id })
}

/** Límite mensual por categoría de gasto, por cartera (en el dispositivo). */
object CategoryBudgetStore {
    private const val PREFS = "saveio_cat_budgets"
    private fun key(carteraId: String, cat: String) = "$carteraId|${cat.lowercase()}"
    fun all(ctx: Context, carteraId: String): Map<String, Double> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all
            .filterKeys { it.startsWith("$carteraId|") }
            .mapNotNull { (k, v) -> (v as? Float)?.let { k.substringAfter('|') to it.toDouble() } }.toMap()
    fun set(ctx: Context, carteraId: String, cat: String, value: Double) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (value > 0) putFloat(key(carteraId, cat), value.toFloat()) else remove(key(carteraId, cat))
        }.apply()
}
