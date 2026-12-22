package com.savefinancial.saveio.feature.calendario

import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarioTest {
    private fun m(dia: Int, monto: Double, tipo: TipoMovimiento = TipoMovimiento.GASTO, mes: Int = 6) =
        Movimiento("$mes-$dia-$monto", tipo, "x", "c", monto, LocalDate.of(2026, mes, dia))

    @Test fun `arma semanas completas empezando en lunes`() {
        val cal = ConstructorCalendario.construir(YearMonth.of(2026, 6), emptyList(), LocalDate.of(2026, 6, 15))
        assertEquals(5, cal.semanas.size)
        assertTrue(cal.semanas.all { it.size == 7 })
        assertEquals(LocalDate.of(2026, 6, 1), cal.semanas[0][0]!!.fecha)
        assertEquals(30, cal.dias.size)
        assertTrue(cal.dia(LocalDate.of(2026, 6, 15))!!.esHoy)
        assertNull(cal.semanas[4][6])
        assertNull(cal.diaMayorGasto)
        val domingo = ConstructorCalendario.construir(YearMonth.of(2026, 6), emptyList(), LocalDate.of(2026, 6, 1), DayOfWeek.SUNDAY)
        assertNull(domingo.semanas[0][0])
        assertEquals(listOf("D", "L", "M", "M", "J", "V", "S"), ConstructorCalendario.encabezados(DayOfWeek.SUNDAY))
        assertEquals("L", ConstructorCalendario.encabezados().first())
    }

    @Test fun `suma por dia y asigna intensidad por cuantiles`() {
        val movs = listOf(m(1, 10.0), m(2, 20.0), m(3, 30.0), m(4, 40.0), m(5, 400.0), m(5, 100.0), m(6, 50.0, TipoMovimiento.INGRESO), m(1, 999.0, mes = 7))
        val cal = ConstructorCalendario.construir(YearMonth.of(2026, 6), movs, LocalDate.of(2026, 6, 30))
        assertEquals(listOf(1, 2, 3, 4, 4), (1..5).map { cal.dia(LocalDate.of(2026, 6, it))!!.intensidad })
        assertEquals(0, cal.dia(LocalDate.of(2026, 6, 6))!!.intensidad)
        assertEquals(600.0, cal.totalGastos, 0.0)
        assertEquals(50.0, cal.totalIngresos, 0.0)
        assertEquals(LocalDate.of(2026, 6, 5), cal.diaMayorGasto!!.fecha)
        assertEquals(listOf(400.0, 100.0), cal.diaMayorGasto!!.movimientos.map { it.monto })
    }

    @Test fun `un solo dia con gasto queda en el primer nivel`() {
        val cal = ConstructorCalendario.construir(YearMonth.of(2026, 6), listOf(m(9, 15.0)), LocalDate.of(2026, 6, 9))
        assertEquals(1, cal.dia(LocalDate.of(2026, 6, 9))!!.intensidad)
    }
}
