package com.savefinancial.saveio.data

import android.content.Context
import androidx.core.content.edit

/** Presupuesto mensual por cartera, guardado en el dispositivo. */
object BudgetStore {
    private const val PREFS = "saveio_budgets"
    fun get(ctx: Context, carteraId: String): Double =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(carteraId, 0f).toDouble()
    fun set(ctx: Context, carteraId: String, value: Double) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            if (value > 0) putFloat(carteraId, value.toFloat()) else remove(carteraId)
        }
}
