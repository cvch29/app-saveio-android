package com.savefinancial.saveio.ui.components

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.network.PoliticaReintento
import com.savefinancial.saveio.core.network.conReintentos
import com.savefinancial.saveio.data.Gasto
import com.savefinancial.saveio.data.Ingreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

fun Gasto.aMovimiento(): Movimiento? = localDate(createdAt)?.let {
    Movimiento(id, TipoMovimiento.GASTO, descripcion, detectGastoCat(descripcion), monto, it)
}

fun Ingreso.aMovimiento(): Movimiento? = localDate(createdAt)?.let {
    Movimiento(id, TipoMovimiento.INGRESO, descripcion, ingresoCat(categoria).nombre, monto, it)
}

suspend fun cargarMovimientos(carteraId: String): Resultado<List<Movimiento>> =
    conReintentos(PoliticaReintento(maxIntentos = 3, esperaBaseMs = 700)) {
        coroutineScope {
            val gastos = async { Repo.gastos(carteraId) }
            val ingresos = async { Repo.ingresos(carteraId) }
            gastos.await().mapNotNull { it.aMovimiento() } + ingresos.await().mapNotNull { it.aMovimiento() }
        }
    }

fun mensajeDe(error: ErrorApp): String = when (error) {
    is ErrorApp.Desconocido -> error.causa?.let(::friendlyError) ?: error.mensaje
    else -> error.mensaje
}
