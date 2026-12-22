package com.savefinancial.saveio.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MovimientoTest {
    @Test fun `suma exacta sin errores de punto flotante`() {
        assertEquals(0.3, listOf(0.1, 0.2).sumaExacta(), 0.0)
        assertEquals(0.0, emptyList<Double>().sumaExacta(), 0.0)
        assertEquals(2.68, redondear2(2.675), 0.0)
        assertEquals(1.0, redondear2(1.004), 0.0)
    }
}
