package com.savefinancial.saveio.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max

/** Movimiento normalizado para cálculos (independiente de la UI y de Supabase). */
data class Mov(val monto: Double, val fecha: LocalDate, val ingreso: Boolean, val categoria: String)

data class DayBar(val fecha: LocalDate, val ingresos: Double, val gastos: Double)
data class CatTotal(val categoria: String, val total: Double, val pct: Double)

enum class BudgetLevel { OK, WARNING, EXCEEDED }
data class BudgetStatus(val budget: Double, val spent: Double, val fraction: Double, val remaining: Double, val level: BudgetLevel)

data class Insights(
    /** Variación % de gastos vs. el mes anterior (null si el mes anterior no tuvo gastos). */
    val changeVsPrevMonth: Double?,
    val topCategory: CatTotal?,
    val dailyAverage: Double,
    /** Proyección de gasto a fin de mes al ritmo actual. */
    val projectedMonth: Double,
)

/**
 * Cálculos financieros puros. La misma lógica existe en iOS (Analytics.swift) y ambas
 * implementaciones se validan con pruebas equivalentes.
 */
object Analytics {
    const val WARNING_THRESHOLD = 0.8

    fun inMonth(movs: List<Mov>, month: YearMonth) = movs.filter { YearMonth.from(it.fecha) == month }

    fun totals(movs: List<Mov>): Pair<Double, Double> =
        movs.filter { it.ingreso }.sumOf { it.monto } to movs.filter { !it.ingreso }.sumOf { it.monto }

    /** Gastos por categoría, de mayor a menor, con su porcentaje sobre el total. */
    fun byCategory(movs: List<Mov>): List<CatTotal> {
        val gastos = movs.filter { !it.ingreso }
        val total = gastos.sumOf { it.monto }
        if (total <= 0) return emptyList()
        return gastos.groupBy { it.categoria }
            .map { (cat, l) -> l.sumOf { it.monto }.let { CatTotal(cat, it, it / total) } }
            .sortedWith(compareByDescending<CatTotal> { it.total }.thenBy { it.categoria })
    }

    /** Saldo acumulado día a día dentro del mes (1..hasta [today] si es el mes actual). */
    fun cumulativeNet(movs: List<Mov>, month: YearMonth, today: LocalDate): List<Double> {
        val lastDay = if (YearMonth.from(today) == month) today.dayOfMonth else month.lengthOfMonth()
        val delMes = inMonth(movs, month)
        var acc = 0.0
        return (1..lastDay).map { d ->
            delMes.filter { it.fecha.dayOfMonth == d }.forEach { acc += if (it.ingreso) it.monto else -it.monto }
            acc
        }
    }

    /** Ingresos y gastos de los últimos [n] días terminando en [today]. */
    fun lastDays(movs: List<Mov>, n: Int, today: LocalDate): List<DayBar> =
        (n - 1 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            val del = movs.filter { it.fecha == d }
            DayBar(d, del.filter { it.ingreso }.sumOf { it.monto }, del.filter { !it.ingreso }.sumOf { it.monto })
        }

    /** Balance neto (ingresos - gastos) de un mes. */
    fun monthNet(movs: List<Mov>, month: YearMonth): Double =
        totals(inMonth(movs, month)).let { (ing, gas) -> ing - gas }

    /** Variación % del balance vs. el mes anterior (null si el anterior fue 0). Usa el valor absoluto como base. */
    fun netChangeVsPrev(movs: List<Mov>, month: YearMonth): Double? {
        val prev = monthNet(movs, month.minusMonths(1))
        if (prev == 0.0) return null
        return (monthNet(movs, month) - prev) / kotlin.math.abs(prev) * 100
    }

    /** Margen sobre ingresos: (ingresos - gastos) / ingresos. Null sin ingresos. */
    fun savingRate(ingresos: Double, gastos: Double): Double? = if (ingresos > 0) (ingresos - gastos) / ingresos else null

    fun budget(spent: Double, budget: Double): BudgetStatus? {
        if (budget <= 0) return null
        val f = spent / budget
        val level = when {
            f >= 1.0 -> BudgetLevel.EXCEEDED
            f >= WARNING_THRESHOLD -> BudgetLevel.WARNING
            else -> BudgetLevel.OK
        }
        return BudgetStatus(budget, spent, f, budget - spent, level)
    }

    /**
     * Estado de cada límite por categoría en el mes ([limites] usa el nombre en minúsculas).
     * Ordenado de más a menos consumido.
     */
    fun categoryBudgets(movsMes: List<Mov>, limites: Map<String, Double>): List<Pair<String, BudgetStatus>> {
        val gastado = movsMes.filter { !it.ingreso }.groupBy { it.categoria.lowercase() }.mapValues { e -> e.value.sumOf { it.monto } }
        return limites.mapNotNull { (cat, lim) -> budget(gastado[cat] ?: 0.0, lim)?.let { cat to it } }
            .sortedWith(compareByDescending<Pair<String, BudgetStatus>> { it.second.fraction }.thenBy { it.first })
    }

    fun insights(movs: List<Mov>, today: LocalDate): Insights {
        val month = YearMonth.from(today)
        val gastosMes = inMonth(movs, month).filter { !it.ingreso }.sumOf { it.monto }
        val gastosPrev = inMonth(movs, month.minusMonths(1)).filter { !it.ingreso }.sumOf { it.monto }
        val change = if (gastosPrev > 0) (gastosMes - gastosPrev) / gastosPrev * 100 else null
        val dias = max(today.dayOfMonth, 1)
        val avg = gastosMes / dias
        return Insights(
            changeVsPrevMonth = change,
            topCategory = byCategory(inMonth(movs, month)).firstOrNull(),
            dailyAverage = avg,
            projectedMonth = avg * month.lengthOfMonth(),
        )
    }
}
