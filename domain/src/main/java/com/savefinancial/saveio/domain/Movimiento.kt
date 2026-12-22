package com.savefinancial.saveio.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

enum class TipoMovimiento { GASTO, INGRESO }

data class Movimiento(
    val id: String,
    val tipo: TipoMovimiento,
    val descripcion: String,
    val categoria: String,
    val monto: Double,
    val fecha: LocalDate,
)

fun Iterable<Double>.sumaExacta(): Double =
    fold(BigDecimal.ZERO) { acc, v -> acc + BigDecimal.valueOf(v) }.setScale(2, RoundingMode.HALF_EVEN).toDouble()

fun redondear2(valor: Double): Double = BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_EVEN).toDouble()
