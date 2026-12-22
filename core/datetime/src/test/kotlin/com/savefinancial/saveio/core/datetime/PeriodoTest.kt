package com.savefinancial.saveio.core.datetime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class PeriodoTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun `mes calendario y conteo de dias`() {
        val p = Periodo.mes(YearMonth.of(2028, 2))
        assertEquals(29, p.dias)
        assertEquals(d(2028, 2, 29), p.ultimoDia)
        assertTrue(d(2028, 2, 29) in p)
        assertFalse(d(2028, 3, 1) in p)
        assertEquals(0, p.diasTranscurridos(d(2028, 1, 31)))
        assertEquals(10, p.diasTranscurridos(d(2028, 2, 10)))
        assertEquals(19, p.diasRestantes(d(2028, 2, 10)))
        assertEquals(29, p.diasTranscurridos(d(2028, 4, 1)))
        assertEquals(29, p.fechas().count())
        assertThrows(IllegalArgumentException::class.java) { Periodo(d(2026, 1, 2), d(2026, 1, 2)) }
    }

    @Test fun `periodo con dia de corte`() {
        val p = Periodo.queContiene(d(2026, 3, 10), diaCorte = 25)
        assertEquals(Periodo(d(2026, 2, 25), d(2026, 3, 25)), p)
        assertEquals(Periodo(d(2026, 3, 25), d(2026, 4, 25)), Periodo.queContiene(d(2026, 3, 25), 25))
        assertEquals(Periodo(d(2026, 1, 25), d(2026, 2, 25)), p.anterior())
        assertEquals(Periodo(d(2026, 3, 25), d(2026, 4, 25)), p.siguiente())
        assertThrows(IllegalArgumentException::class.java) { Periodo.queContiene(d(2026, 1, 1), 31) }
    }

    @Test fun `mes anterior respeta meses cortos`() {
        val marzo = Periodo.mes(YearMonth.of(2026, 3))
        assertEquals(Periodo.mes(YearMonth.of(2026, 2)), marzo.anterior())
        assertEquals(Periodo.mes(YearMonth.of(2026, 4)), marzo.siguiente())
    }

    @Test fun `semana empieza en lunes por defecto`() {
        assertEquals(Periodo(d(2026, 12, 21), d(2026, 12, 28)), Periodo.semana(d(2026, 12, 24)))
        assertEquals(d(2026, 12, 20), Periodo.semana(d(2026, 12, 24), DayOfWeek.SUNDAY).inicio)
    }

    @Test fun `lee fechas en varios formatos`() {
        val lima = ZoneId.of("America/Lima")
        assertEquals(d(2026, 1, 1), Fechas.fechaLocal("2026-01-02T03:00:00+00:00", lima))
        assertEquals(d(2026, 1, 2), Fechas.fechaLocal("2026-01-02T03:00:00Z", ZoneOffset.UTC))
        assertEquals(d(2026, 1, 1), Fechas.fechaLocal("2026-01-02T03:00:00Z[UTC]", lima))
        assertEquals(d(2026, 5, 7), Fechas.fechaLocal("2026-05-07 10:20:30"))
        assertEquals(d(2026, 5, 6), Fechas.fechaLocal("2026-05-07 01:00:00+00", lima))
        assertEquals(d(2026, 5, 7), Fechas.fechaLocal("07/05/2026"))
        assertEquals(d(2026, 5, 7), Fechas.fechaLocal("7-5-2026"))
        assertEquals(d(2026, 5, 7), Fechas.fechaLocal("2026/05/07"))
        assertEquals(d(2026, 5, 7), Fechas.fechaLocal("07.05.2026"))
        assertNull(Fechas.fechaLocal("31/02/2026x"))
        assertNull(Fechas.fechaLocal("   "))
        assertNull(Fechas.fechaLocal(null))
    }

    @Test fun `nombres de meses en espanol`() {
        assertEquals("Septiembre 2026", Fechas.nombreMes(YearMonth.of(2026, 9)))
        assertEquals("Enero", Fechas.nombreMes(YearMonth.of(2026, 1), conAnio = false))
        assertEquals("Dic", Fechas.nombreMesCorto(12))
    }
}
