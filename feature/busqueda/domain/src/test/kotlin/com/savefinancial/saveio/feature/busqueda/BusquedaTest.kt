package com.savefinancial.saveio.feature.busqueda

import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import com.savefinancial.saveio.domain.TipoMovimiento.GASTO
import com.savefinancial.saveio.domain.TipoMovimiento.INGRESO
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BusquedaTest {
    private fun m(id: String, tipo: TipoMovimiento, desc: String, cat: String, monto: Double, dia: Int) =
        Movimiento(id, tipo, desc, cat, monto, LocalDate.of(2026, 7, dia))

    private val movs = listOf(
        m("a", GASTO, "Café con pan", "Comida", 12.5, 3),
        m("b", GASTO, "Menú del día", "Comida", 15.0, 5),
        m("c", GASTO, "Taxi aeropuerto", "Transporte", 45.0, 5),
        m("d", INGRESO, "Sueldo julio", "Sueldo", 3500.0, 1),
        m("e", GASTO, "Cafetería universidad", "Comida", 8.0, 10),
    )

    private fun ids(f: Filtro) = MotorBusqueda.buscar(movs, f).movimientos.map { it.id }

    @Test fun `busca sin tildes ni mayusculas y con todos los terminos`() {
        assertEquals(listOf("e", "a"), ids(Filtro(texto = "CAFE")))
        assertEquals(listOf("b"), ids(Filtro(texto = "menu dia")))
        assertEquals(listOf("c"), ids(Filtro(texto = "transporte")))
        assertEquals(listOf("a"), ids(Filtro(texto = "12,5")))
        assertEquals(emptyList<String>(), ids(Filtro(texto = "cafe taxi")))
    }

    @Test fun `filtra por tipo, categoria, montos y fechas`() {
        assertEquals(listOf("d"), ids(Filtro(tipos = setOf(INGRESO))))
        assertEquals(listOf("e", "b", "a"), ids(Filtro(categorias = setOf("comida"))))
        assertEquals(listOf("c", "b"), ids(Filtro(montoMinimo = 15.0, montoMaximo = 100.0)))
        assertEquals(listOf("c", "b"), ids(Filtro(montoMinimo = 100.0, montoMaximo = 15.0)))
        assertEquals(listOf("c", "b", "a"), ids(Filtro(desde = LocalDate.of(2026, 7, 2), hasta = LocalDate.of(2026, 7, 5))))
    }

    @Test fun `ordena y totaliza`() {
        assertEquals(listOf("d", "a", "b", "c", "e"), ids(Filtro(orden = Orden.ANTIGUOS)))
        assertEquals(listOf("d", "c", "b", "a", "e"), ids(Filtro(orden = Orden.MAYOR_MONTO)))
        assertEquals(listOf("e", "a", "b", "c", "d"), ids(Filtro(orden = Orden.MENOR_MONTO)))
        val r = MotorBusqueda.buscar(movs, Filtro())
        assertEquals(80.5, r.totalGastos, 0.0)
        assertEquals(3500.0, r.totalIngresos, 0.0)
        assertEquals(3419.5, r.balance, 0.0)
    }

    @Test fun `cuenta los filtros activos`() {
        assertEquals(0, Filtro().activos)
        assertEquals(5, Filtro("x", setOf(GASTO), setOf("Comida"), 1.0, null, null, LocalDate.of(2026, 1, 1)).activos)
        assertEquals("cancion", MotorBusqueda.normalizar("  Canción "))
    }
}
