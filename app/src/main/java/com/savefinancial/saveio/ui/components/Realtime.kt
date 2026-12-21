package com.savefinancial.saveio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext

/** Tabla a escuchar; si [column] no es null filtra `column=eq.value`. */
data class RtTable(val table: String, val column: String? = null, val value: String? = null)

/**
 * Suscripción a cambios de Postgres mientras la pantalla está visible
 * (equivalente a supabase.channel(...).on("postgres_changes", ...)).
 */
@Composable
fun RealtimeEffect(key: String?, channelName: String, tables: List<RtTable>, onChange: () -> Unit) {
    val latest by rememberUpdatedState(onChange)
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        val channel = supabase.channel(channelName)
        tables.forEach { t ->
            channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = t.table
                if (t.column != null && t.value != null) filter(t.column, FilterOperator.EQ, t.value)
            }.onEach { latest() }.launchIn(this)
        }
        try {
            channel.subscribe()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { runCatching { supabase.realtime.removeChannel(channel) } }
        }
    }
}
