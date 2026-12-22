package com.savefinancial.saveio.data

import android.content.Context
import androidx.core.content.edit
import com.savefinancial.saveio.domain.Recurrente
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Lista de recurrentes guardada en el dispositivo, igual que el presupuesto. */
object RecurrentesStore {
    private const val PREFS = "saveio_recurrentes"
    private val json = Json { ignoreUnknownKeys = true }
    fun all(ctx: Context): List<Recurrente> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", null)
            ?.let { runCatching { json.decodeFromString<List<Recurrente>>(it) }.getOrNull() } ?: emptyList()
    fun save(ctx: Context, items: List<Recurrente>) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString("items", json.encodeToString(items)) }
    fun upsert(ctx: Context, r: Recurrente) = save(ctx, all(ctx).filter { it.id != r.id } + r)
    fun remove(ctx: Context, id: String) = save(ctx, all(ctx).filter { it.id != id })
}
