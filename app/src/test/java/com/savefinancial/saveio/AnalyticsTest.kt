package com.savefinancial.saveio

import com.savefinancial.saveio.domain.Analytics
import com.savefinancial.saveio.domain.BudgetLevel
import com.savefinancial.saveio.domain.Mov
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AnalyticsTest {
    private val hoy = LocalDate.of(2026, 11, 22)
    private fun g(m: Double, d: LocalDate, cat: String = "Comida") = Mov(m, d, false, cat)
    private fun i(m: Double, d: LocalDate) = Mov(m, d, true, "Sueldo")
    private val eps = 1e-9

    @Test fun totales_separa_ingresos_y_gastos() {
        val (ing, gas) = Analytics.totals(listOf(i(1500.0, hoy), g(50.0, hoy), g(12.0, hoy)))
        assertEquals(1500.0, ing, eps); assertEquals(62.0, gas, eps)
    }

    @Test fun inMonth_filtra_por_mes_calendario() {
        val movs = listOf(g(10.0, hoy), g(20.0, hoy.minusMonths(1)), g(30.0, LocalDate.of(2026, 11, 1)))
        assertEquals(2, Analytics.inMonth(movs, YearMonth.of(2026, 11)).size)
    }

    @Test fun porCategoria_ordena_y_calcula_porcentajes() {
        val r = Analytics.byCategory(listOf(g(50.0, hoy, "Mascota"), g(12.0, hoy, "Transporte"), g(38.0, hoy, "Mascota"), i(999.0, hoy)))
        assertEquals(listOf("Mascota", "Transporte"), r.map { it.categoria })
        assertEquals(88.0, r[0].total, eps)
        assertEquals(0.88, r[0].pct, eps)
        assertEquals(1.0, r.sumOf { it.pct }, eps)
    }

    @Test fun porCategoria_desempata_por_nombre_y_vacio_sin_gastos() {
        assertEquals(listOf("A", "B"), Analytics.byCategory(listOf(g(5.0, hoy, "B"), g(5.0, hoy, "A"))).map { it.categoria })
        assertEquals(emptyList<Any>(), Analytics.byCategory(listOf(i(10.0, hoy))))
    }

    @Test fun saldoAcumulado_hasta_hoy_en_mes_actual() {
        val movs = listOf(i(100.0, LocalDate.of(2026, 11, 1)), g(30.0, LocalDate.of(2026, 11, 3)), g(20.0, LocalDate.of(2026, 10, 30)))
        val s = Analytics.cumulativeNet(movs, YearMonth.of(2026, 11), hoy)
        assertEquals(22, s.size)
        assertEquals(100.0, s[0], eps); assertEquals(100.0, s[1], eps); assertEquals(70.0, s[2], eps); assertEquals(70.0, s.last(), eps)
    }

    @Test fun saldoAcumulado_mes_pasado_cubre_todo_el_mes() {
        assertEquals(31, Analytics.cumulativeNet(emptyList(), YearMonth.of(2026, 10), hoy).size)
    }

    @Test fun ultimosDias_devuelve_n_dias_en_orden() {
        val r = Analytics.lastDays(listOf(g(12.0, hoy), i(1500.0, hoy), g(5.0, hoy.minusDays(6)), g(9.0, hoy.minusDays(7))), 7, hoy)
        assertEquals(7, r.size)
        assertEquals(hoy.minusDays(6), r.first().fecha); assertEquals(hoy, r.last().fecha)
        assertEquals(5.0, r.first().gastos, eps)
        assertEquals(12.0, r.last().gastos, eps); assertEquals(1500.0, r.last().ingresos, eps)
    }

    @Test fun presupuesto_niveles() {
        assertNull(Analytics.budget(100.0, 0.0))
        assertEquals(BudgetLevel.OK, Analytics.budget(79.0, 100.0)!!.level)
        assertEquals(BudgetLevel.WARNING, Analytics.budget(80.0, 100.0)!!.level)
        assertEquals(BudgetLevel.EXCEEDED, Analytics.budget(100.0, 100.0)!!.level)
        val st = Analytics.budget(150.0, 100.0)!!
        assertEquals(-50.0, st.remaining, eps); assertEquals(1.5, st.fraction, eps)
    }

    @Test fun insights_variacion_categoria_promedio_y_proyeccion() {
        val movs = listOf(
            g(200.0, LocalDate.of(2026, 10, 5)),                // mes anterior
            g(150.0, LocalDate.of(2026, 11, 2), "Mascota"),
            g(70.0, LocalDate.of(2026, 11, 10), "Comida"),
            i(1000.0, LocalDate.of(2026, 11, 1)),
        )
        val r = Analytics.insights(movs, hoy)
        assertEquals(10.0, r.changeVsPrevMonth!!, eps)      // 220 vs 200
        assertEquals("Mascota", r.topCategory!!.categoria)
        assertEquals(10.0, r.dailyAverage, eps)              // 220 / 22 días
        assertEquals(300.0, r.projectedMonth, eps)           // 10 * 30 días de noviembre
    }

    @Test fun balance_mensual_variacion_y_tasa_de_ahorro() {
        val movs = listOf(i(1000.0, LocalDate.of(2026, 10, 1)), g(600.0, LocalDate.of(2026, 10, 2)),   // octubre: +400
            i(1000.0, LocalDate.of(2026, 11, 1)), g(400.0, LocalDate.of(2026, 11, 2)))                  // noviembre: +600
        assertEquals(600.0, Analytics.monthNet(movs, YearMonth.of(2026, 11)), eps)
        assertEquals(50.0, Analytics.netChangeVsPrev(movs, YearMonth.of(2026, 11))!!, eps)
        assertNull(Analytics.netChangeVsPrev(movs, YearMonth.of(2026, 10)))
        assertEquals(0.6, Analytics.savingRate(1000.0, 400.0)!!, eps)
        assertNull(Analytics.savingRate(0.0, 10.0))
    }

    @Test fun insights_sin_mes_anterior_no_calcula_variacion() {
        assertNull(Analytics.insights(listOf(g(10.0, hoy)), hoy).changeVsPrevMonth)
    }
}
