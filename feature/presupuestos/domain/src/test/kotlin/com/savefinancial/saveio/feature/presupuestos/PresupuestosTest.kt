package com.savefinancial.saveio.feature.presupuestos

import com.savefinancial.saveio.core.datetime.Periodo
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PresupuestosTest {
    private val abril = Periodo.mes(YearMonth.of(2026, 4))
    private fun g(cat: String, monto: Double, dia: Int, tipo: TipoMovimiento = TipoMovimiento.GASTO) =
        Movimiento("$cat$dia$monto", tipo, "x", cat, monto, LocalDate.of(2026, 4, dia))

    @Test fun `clasifica cada categoria y ordena por gravedad`() {
        val movs = listOf(
            g("Comida", 300.0, 2), g("Comida", 250.0, 9),
            g("Transporte", 90.0, 3),
            g("Ocio", 85.0, 1),
            g("Salud", 10.0, 1),
            g("Sueldo", 5000.0, 1, TipoMovimiento.INGRESO),
            Movimiento("viejo", TipoMovimiento.GASTO, "x", "Comida", 999.0, LocalDate.of(2026, 3, 31)),
        )
        val limites = mapOf("comida" to 500.0, "Transporte" to 200.0, "Ocio" to 100.0, "Salud" to 400.0, "Hogar" to 0.0)
        val r = CalculadoraPresupuestos.calcular(limites, movs, abril, LocalDate.of(2026, 4, 10))
        assertEquals(listOf("comida", "Ocio", "Transporte", "Salud"), r.estados.map { it.categoria })
        assertEquals(listOf(Nivel.EXCEDIDO, Nivel.EN_RIESGO, Nivel.EN_RIESGO, Nivel.EN_ORDEN), r.estados.map { it.nivel })
        val comida = r.estados[0]
        assertEquals(550.0, comida.gastado, 0.0)
        assertEquals(-50.0, comida.disponible, 0.0)
        assertEquals(0.0, comida.disponiblePorDia, 0.0)
        assertEquals(1650.0, comida.proyeccion, 0.0)
        val transporte = r.estados[2]
        assertEquals(270.0, transporte.proyeccion, 0.0)
        assertEquals(5.5, transporte.disponiblePorDia, 0.0)
        assertEquals(20, r.diasRestantes)
        assertEquals(1200.0, r.totalLimite, 0.0)
        assertEquals(735.0, r.totalGastado, 0.0)
        assertEquals(3, r.conAlerta)
        assertEquals(emptyMap<String, Double>(), r.sinLimite)
    }

    @Test fun `alerta al llegar al ochenta por ciento al final del periodo`() {
        val r = CalculadoraPresupuestos.calcular(mapOf("Ocio" to 100.0), listOf(g("Ocio", 85.0, 1)), abril, LocalDate.of(2026, 4, 30))
        assertEquals(Nivel.ALERTA, r.estados.single().nivel)
        assertEquals(0.85, r.estados.single().proporcion, 1e-9)
    }

    @Test fun `gastos sin limite se informan aparte`() {
        val r = CalculadoraPresupuestos.calcular(emptyMap(), listOf(g("Mascotas", 40.0, 5), g("Mascotas", 2.5, 6)), abril, LocalDate.of(2026, 4, 6))
        assertEquals(mapOf("mascotas" to 42.5), r.sinLimite)
        assertEquals(0.0, EstadoPresupuesto("x", 0.0, 1.0, 1.0, 0.0, 0.0, Nivel.EN_ORDEN).proporcion, 0.0)
    }

    @Test fun `antes de empezar el periodo proyecta con un dia`() {
        val r = CalculadoraPresupuestos.calcular(mapOf("Ocio" to 100.0), emptyList(), abril, LocalDate.of(2026, 3, 20))
        assertEquals(30, r.diasRestantes)
        assertEquals(3.33, r.estados.single().disponiblePorDia, 0.0)
    }
}
