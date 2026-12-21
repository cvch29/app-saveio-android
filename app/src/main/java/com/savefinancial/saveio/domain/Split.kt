package com.savefinancial.saveio.domain

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round

/** Gasto pagado por un miembro (pagadoPor = id de usuario). */
data class Pago(val pagadoPor: String, val monto: Double)
/** Pago entre miembros para saldar cuentas. */
data class Liquidacion(val de: String, val para: String, val monto: Double)
/** Resumen de un miembro: lo que pagó, lo que le corresponde y su saldo (+ le deben, − debe). */
data class SaldoMiembro(val userId: String, val pagado: Double, val parte: Double, val saldo: Double)
/** "de" le debe "monto" a "para". */
data class Transferencia(val de: String, val para: String, val monto: Double)

/**
 * División en partes iguales entre los miembros actuales de la cartera. La misma lógica
 * existe en iOS (Split.swift) y ambas se validan con pruebas equivalentes.
 */
object Split {
    private fun r2(v: Double) = round(v * 100) / 100

    fun saldos(miembros: List<String>, pagos: List<Pago>, liquidaciones: List<Liquidacion>): List<SaldoMiembro> {
        if (miembros.isEmpty()) return emptyList()
        // Solo cuentan los gastos pagados por miembros actuales
        val validos = pagos.filter { it.pagadoPor in miembros }
        val total = validos.sumOf { it.monto }
        val parte = total / miembros.size
        return miembros.map { u ->
            val pagado = validos.filter { it.pagadoPor == u }.sumOf { it.monto }
            // Quien paga una liquidación reduce su deuda; quien la recibe reduce lo que le deben
            val enviado = liquidaciones.filter { it.de == u }.sumOf { it.monto }
            val recibido = liquidaciones.filter { it.para == u }.sumOf { it.monto }
            SaldoMiembro(u, r2(pagado), r2(parte), r2(pagado - parte + enviado - recibido))
        }
    }

    /** Mínimo número de pagos para dejar a todos en cero (emparejando mayor deudor con mayor acreedor). */
    fun transferencias(saldos: List<SaldoMiembro>): List<Transferencia> {
        val deudores = saldos.filter { it.saldo < -0.009 }.map { it.userId to -it.saldo }.toMutableList()
        val acreedores = saldos.filter { it.saldo > 0.009 }.map { it.userId to it.saldo }.toMutableList()
        val out = mutableListOf<Transferencia>()
        while (deudores.isNotEmpty() && acreedores.isNotEmpty()) {
            deudores.sortByDescending { it.second }; acreedores.sortByDescending { it.second }
            val (d, dv) = deudores[0]; val (a, av) = acreedores[0]
            val m = r2(min(dv, av))
            if (m > 0) out += Transferencia(d, a, m)
            if (abs(dv - m) < 0.01) deudores.removeAt(0) else deudores[0] = d to dv - m
            if (abs(av - m) < 0.01) acreedores.removeAt(0) else acreedores[0] = a to av - m
        }
        return out
    }
}
