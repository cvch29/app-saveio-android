package com.savefinancial.saveio.data

import android.content.Context
import androidx.core.content.edit

/** Límite mensual por categoría de gasto, por cartera (en el dispositivo). */
object CategoryBudgetStore {
    private const val PREFS = "saveio_cat_budgets"
    private fun key(carteraId: String, cat: String) = "$carteraId|${cat.lowercase()}"
    fun all(ctx: Context, carteraId: String): Map<String, Double> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all
            .filterKeys { it.startsWith("$carteraId|") }
            .mapNotNull { (k, v) -> (v as? Float)?.let { k.substringAfter('|') to it.toDouble() } }.toMap()
    fun set(ctx: Context, carteraId: String, cat: String, value: Double) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            if (value > 0) putFloat(key(carteraId, cat), value.toFloat()) else remove(key(carteraId, cat))
        }
}
