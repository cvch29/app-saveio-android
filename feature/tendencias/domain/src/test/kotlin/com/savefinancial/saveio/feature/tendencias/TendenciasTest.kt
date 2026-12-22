package com.savefinancial.saveio.feature.tendencias

import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class TendenciasTest {
    private var n = 0
    private fun g(cat: String, monto: Double, fecha: LocalDate, desc: String = cat, tipo: TipoMovimiento = TipoMovimiento.GASTO) =
        Movimiento("m${n++}", tipo, desc, cat, monto, fecha)
    private fun d(m: Int, day: Int) = LocalDate.of(2026, m, day)
    private val mayo = Periodo.mes(YearMonth.of(2026, 5))

    @Test fun `compara contra los mismos dias del periodo anterior`() {
        val movs = listOf(
            g("Comida", 100.0, d(5, 1), "Tambo (Comida)"), g("Comida", 50.0, d(5, 3), "TAMBO"), g("Transporte", 30.0, d(5, 4)),
            g("Comida", 80.0, d(4, 2)), g("Ocio", 40.0, d(4, 3)), g("Ocio", 500.0, d(4, 20)),
            g("Comida", 999.0, d(5, 20)), g("Sueldo", 3000.0, d(5, 1), tipo = TipoMovimiento.INGRESO),
        )
        val t = AnalizadorTendencias.analizar(movs, mayo, d(5, 5))
        assertEquals(180.0, t.totalActual, 0.0)
        assertEquals(120.0, t.totalAnterior, 0.0)
        assertEquals(36.0, t.promedioDiario, 0.0)
        assertEquals(2, t.diasSinGasto)
        assertEquals(DayOfWeek.FRIDAY, t.diaSemanaMayorGasto)
        assertEquals(50.0, t.variacionTotal.porcentaje!!, 0.0)
        assertEquals(listOf("Comida", "Ocio", "Transporte"), t.variaciones.map { it.categoria })
        assertEquals(87.5, t.variaciones[0].porcentaje!!, 0.0)
        assertEquals(-40.0, t.variaciones[1].diferencia, 0.0)
        assertNull(t.variaciones[2].porcentaje)
        assertEquals("Tambo", t.comercios.first().nombre)
        assertEquals(2, t.comercios.first().veces)
        assertEquals(150.0, t.comercios.first().total, 0.0)
    }

    @Test fun `detecta gastos inusuales con mediana robusta`() {
        val historial = listOf(20.0, 22.0, 25.0, 18.0, 21.0, 23.0).mapIndexed { i, v -> g("Comida", v, d(4, i + 1)) }
        val enorme = g("Comida", 240.0, d(5, 2))
        val normal = g("Comida", 26.0, d(5, 3))
        val sinHistorial = g("Viajes", 900.0, d(5, 4))
        val r = AnalizadorTendencias.inusuales(historial + enorme + normal + sinHistorial, listOf(enorme, normal, sinHistorial))
        assertEquals(listOf(enorme), r.map { it.movimiento })
        assertEquals(10.91, r.single().vecesLaMediana, 0.0)
    }

    @Test fun `con montos identicos solo marca lo que triplica la mediana`() {
        val iguales = (1..5).map { g("Cafe", 10.0, d(4, it)) }
        val r = AnalizadorTendencias.inusuales(iguales, listOf(g("Cafe", 31.0, d(5, 1)), g("Cafe", 12.0, d(5, 2))))
        assertEquals(listOf(31.0), r.map { it.movimiento.monto })
    }

    @Test fun `normaliza nombres de comercios`() {
        assertEquals("cafe peru", AnalizadorTendencias.normalizarComercio("  Café   Perú! (Comida)"))
        assertEquals("plaza vea", AnalizadorTendencias.normalizarComercio("Plaza Vea · semanal"))
        val vacio = AnalizadorTendencias.analizar(emptyList(), mayo, d(5, 1))
        assertNull(vacio.diaSemanaMayorGasto)
        assertTrue(vacio.comercios.isEmpty())
        assertEquals(1, vacio.diasSinGasto)
    }
}
