package com.savefinancial.saveio.core.validation

import com.savefinancial.saveio.core.common.ErrorApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesTest {
    private fun detalle(r: com.savefinancial.saveio.core.common.Resultado<*>) = (r.errorOrNull() as ErrorApp.Validacion).detalle

    @Test fun `emails validos se normalizan`() {
        assertEquals("ana.perez+gastos@correo.com.pe", Validaciones.email("  Ana.Perez+gastos@Correo.com.PE ").valorOrNull())
        listOf("", "ana", "ana@", "ana@correo", "ana..b@correo.com", "a@b.c", "ana @correo.com").forEach {
            assertTrue(it, Validaciones.email(it).errorOrNull() is ErrorApp.Validacion)
        }
        assertEquals("Ingresa tu correo electrónico.", detalle(Validaciones.email(" ")))
    }

    @Test fun `montos positivos con dos decimales`() {
        assertEquals(12.5, Validaciones.monto(12.5).valorOrNull()!!, 0.0)
        assertEquals("Ingresa un monto.", detalle(Validaciones.monto(null)))
        assertEquals("Ingresa un monto.", detalle(Validaciones.monto(Double.NaN)))
        assertEquals("El monto debe ser mayor que cero.", detalle(Validaciones.monto(0.0)))
        assertEquals("El monto es demasiado alto.", detalle(Validaciones.monto(1e9)))
        assertEquals("Usa como máximo dos decimales.", detalle(Validaciones.monto(1.005)))
    }

    @Test fun `nombres sin espacios extra ni caracteres de control`() {
        assertEquals("Casa de playa", Validaciones.nombre("  Casa   de playa ").valorOrNull())
        assertEquals("Ingresa un nombre.", detalle(Validaciones.nombre("   ")))
        assertEquals("Usa como máximo 5 caracteres.", detalle(Validaciones.nombre("Cartera", maximo = 5)))
        assertEquals("El nombre tiene caracteres no permitidos.", detalle(Validaciones.nombre("Hola\u0007")))
        assertEquals(15, Validaciones.diaDelMes(15).valorOrNull())
        assertEquals("Elige un día entre 1 y 28.", detalle(Validaciones.diaDelMes(30, maximo = 28)))
    }

    @Test fun `evalua la fortaleza de la contrasena`() {
        assertEquals(Fortaleza.DEBIL, Validaciones.password("abc").fortaleza)
        assertEquals(Fortaleza.DEBIL, Validaciones.password("12345678").fortaleza)
        assertEquals(Fortaleza.MEDIA, Validaciones.password("Gastos2026").fortaleza)
        assertEquals(listOf("Agrega un símbolo."), Validaciones.password("Gastos2026").sugerencias)
        val fuerte = Validaciones.password("Cartera#2026")
        assertEquals(Fortaleza.FUERTE, fuerte.fortaleza)
        assertTrue(fuerte.sugerencias.isEmpty())
    }
}
