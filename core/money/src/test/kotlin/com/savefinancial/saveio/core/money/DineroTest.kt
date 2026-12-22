package com.savefinancial.saveio.core.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class DineroTest {
    @Test fun `opera en centimos sin errores de punto flotante`() {
        val a = Dinero.de(0.1) + Dinero.de(0.2)
        assertEquals(Dinero(30), a)
        assertEquals(Dinero(-10), Dinero.de(0.2) - Dinero.de(0.3))
        assertEquals(Dinero(1250), Dinero(1000) * BigDecimal("1.25"))
        assertEquals(Dinero(180), Dinero(1000).porcentaje(BigDecimal(18)))
        assertEquals(Dinero(500), (-Dinero(500)).abs())
        assertTrue(Dinero(-1).esNegativo)
        assertTrue(Dinero.cero().esCero)
        assertTrue(Dinero(5) > Dinero(4))
        assertEquals(Dinero(600), listOf(Dinero(100), Dinero(200), Dinero(300)).suma())
    }

    @Test fun `redondea al par mas cercano`() {
        assertEquals(Dinero(2), Dinero.de(BigDecimal("0.025")))
        assertEquals(Dinero(4), Dinero.de(BigDecimal("0.035")))
        assertThrows(IllegalArgumentException::class.java) { Dinero.de(Double.NaN) }
    }

    @Test fun `reparte sin perder centimos`() {
        val partes = Dinero(1000).repartir(3)
        assertEquals(listOf(Dinero(334), Dinero(333), Dinero(333)), partes)
        assertEquals(Dinero(1000), partes.suma())
        assertEquals(listOf(Dinero(-334), Dinero(-333), Dinero(-333)), Dinero(-1000).repartir(3))
        assertThrows(IllegalArgumentException::class.java) { Dinero(1).repartir(0) }
    }

    @Test fun `no mezcla monedas`() {
        assertThrows(IllegalArgumentException::class.java) { Dinero(1, Moneda.PEN) + Dinero(1, Moneda.USD) }
        assertThrows(ArithmeticException::class.java) { Dinero(Long.MAX_VALUE) + Dinero(1) }
    }

    @Test fun `formatea con simbolo y separadores`() {
        assertEquals("S/ 1,234.50", Dinero(123450).formatear())
        assertEquals("-US$ 0.05", Dinero(-5, Moneda.USD).toString())
        assertEquals("1,000.00", Dinero(100000, Moneda.EUR).formatear(conSimbolo = false))
        assertEquals(Moneda.USD, Moneda.desdeCodigo(" usd "))
        assertNull(Moneda.desdeCodigo("ARS"))
    }

    @Test fun `lee montos en formatos locales`() {
        val casos = mapOf(
            "12" to 1200L, "12.5" to 1250L, "12,5" to 1250L, "1,234.56" to 123456L, "1.234,56" to 123456L,
            "1.234" to 123400L, "1,234" to 123400L, "0,750" to 75L, "S/ 1 234,50" to 123450L, "S/. 99.90" to 9990L,
            "-45.10" to -4510L, "(20.00)" to -2000L, "1,234,567.89" to 123456789L, "US$ 3" to 300L, "  7  " to 700L,
            "1'500.25" to 150025L, "1.000.000" to 100000000L,
        )
        casos.forEach { (texto, esperado) -> assertEquals(texto, esperado, LectorMontos.leer(texto)?.centimos) }
    }

    @Test fun `rechaza montos ambiguos o mal formados`() {
        listOf(null, "", "abc", "1.2.3,4,5", "12.345.6", "1,23,456", "12.3456", "--5", ",5,", "1,2345.00", "5-0").forEach {
            assertNull(it, LectorMontos.leer(it))
        }
        assertFalse(LectorMontos.leer("1.50")!!.esNegativo)
        assertEquals(Moneda.USD, LectorMontos.leer("1", Moneda.USD)!!.moneda)
    }
}
