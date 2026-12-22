package com.savefinancial.saveio.core.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class Moneda(val codigo: String, val simbolo: String, val nombre: String) {
    PEN("PEN", "S/", "Sol peruano"),
    USD("USD", "US$", "Dólar estadounidense"),
    EUR("EUR", "€", "Euro");

    companion object {
        fun desdeCodigo(codigo: String?): Moneda? = entries.find { it.codigo.equals(codigo?.trim(), ignoreCase = true) }
    }
}

data class Dinero(val centimos: Long, val moneda: Moneda = Moneda.PEN) : Comparable<Dinero> {
    val esCero get() = centimos == 0L
    val esNegativo get() = centimos < 0
    val decimal: BigDecimal get() = BigDecimal.valueOf(centimos, 2)

    operator fun plus(otro: Dinero) = Dinero(Math.addExact(centimos, mismaMoneda(otro).centimos), moneda)
    operator fun minus(otro: Dinero) = Dinero(Math.subtractExact(centimos, mismaMoneda(otro).centimos), moneda)
    operator fun unaryMinus() = Dinero(Math.negateExact(centimos), moneda)
    operator fun times(factor: BigDecimal) = de(decimal.multiply(factor), moneda)
    override fun compareTo(other: Dinero) = centimos.compareTo(mismaMoneda(other).centimos)

    fun abs() = Dinero(abs(centimos), moneda)

    fun porcentaje(pct: BigDecimal) = times(pct.divide(CIEN))

    fun repartir(partes: Int): List<Dinero> {
        require(partes > 0) { "partes debe ser mayor que 0" }
        val base = centimos / partes
        val resto = centimos % partes
        val paso = if (resto >= 0) 1 else -1
        return List(partes) { i -> Dinero(base + if (i < abs(resto)) paso else 0, moneda) }
    }

    fun formatear(conSimbolo: Boolean = true): String {
        val numero = FORMATO.get()!!.format(decimal.abs())
        val signo = if (esNegativo) "-" else ""
        return if (conSimbolo) "$signo${moneda.simbolo} $numero" else "$signo$numero"
    }

    override fun toString() = formatear()

    private fun mismaMoneda(otro: Dinero): Dinero {
        require(otro.moneda == moneda) { "No se pueden combinar ${moneda.codigo} y ${otro.moneda.codigo} sin convertir" }
        return otro
    }

    companion object {
        private val CIEN = BigDecimal(100)
        private val FORMATO = ThreadLocal.withInitial { DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)) }

        fun cero(moneda: Moneda = Moneda.PEN) = Dinero(0, moneda)
        fun de(valor: BigDecimal, moneda: Moneda = Moneda.PEN) =
            Dinero(valor.setScale(2, RoundingMode.HALF_EVEN).unscaledValue().longValueExact(), moneda)
        fun de(valor: Double, moneda: Moneda = Moneda.PEN): Dinero {
            require(valor.isFinite()) { "Monto no numérico" }
            return de(BigDecimal.valueOf(valor), moneda)
        }
    }
}

fun Iterable<Dinero>.suma(moneda: Moneda = Moneda.PEN): Dinero = fold(Dinero.cero(moneda)) { acc, d -> acc + d }
