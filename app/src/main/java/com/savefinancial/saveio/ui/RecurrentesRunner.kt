package com.savefinancial.saveio.ui

import android.content.Context
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.domain.Recurrencia
import com.savefinancial.saveio.domain.RecurrentesStore
import com.savefinancial.saveio.ui.components.customCategorias
import com.savefinancial.saveio.ui.components.isoTimestamp
import java.time.LocalDate

/**
 * Registra los movimientos recurrentes vencidos (alquiler, suscripciones, sueldo…).
 * Se ejecuta al abrir la app; devuelve cuántos movimientos se crearon.
 */
object RecurrentesRunner {
    suspend fun ejecutar(ctx: Context, carterasValidas: Set<String>, hoy: LocalDate = LocalDate.now()): Int {
        var creados = 0
        for (r in RecurrentesStore.all(ctx)) {
            // La cartera ya no existe o el usuario salió de ella: se descarta
            if (r.carteraId !in carterasValidas) { RecurrentesStore.remove(ctx, r.id); continue }
            val (fechas, _) = Recurrencia.vencidas(r, hoy)
            if (fechas.isEmpty()) continue
            var ultima = LocalDate.parse(r.proxima)
            for (f in fechas) {
                val ok = runCatching {
                    if (r.ingreso) Repo.insertIngreso(NuevoIngreso(r.descripcion, r.monto, r.categoria, r.carteraId, isoTimestamp(f)))
                    else {
                        val custom = customCategorias.firstOrNull { it.nombre.equals(r.categoria, ignoreCase = true) }
                        Repo.insertGasto(NuevoGasto("${r.descripcion} (${r.categoria})", r.monto, r.carteraId, custom?.id, isoTimestamp(f)))
                    }
                }.isSuccess
                // Si falla (sin conexión) se reintenta en la próxima apertura desde esta fecha
                if (!ok) break
                creados++
                ultima = Recurrencia.fechaEn(java.time.YearMonth.from(f).plusMonths(1), r.dia)
            }
            // `ultima` es la próxima fecha pendiente; coincide con `siguiente` si todo se registró
            if (ultima != LocalDate.parse(r.proxima)) RecurrentesStore.upsert(ctx, r.copy(proxima = ultima.toString()))
        }
        return creados
    }
}
