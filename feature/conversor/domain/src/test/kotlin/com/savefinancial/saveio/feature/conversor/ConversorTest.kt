package com.savefinancial.saveio.feature.conversor

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.money.Dinero
import com.savefinancial.saveio.core.money.Moneda
import com.savefinancial.saveio.core.testing.RelojFijo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate

class ConversorTest {
    private val reloj = RelojFijo.en(LocalDate.of(2026, 10, 1))
    private val almacen = AlmacenEnMemoria()
    private val repo = RepositorioTasas(almacen, reloj)

    private fun detalle(r: com.savefinancial.saveio.core.common.Resultado<*>) = (r.errorOrNull() as ErrorApp.Validacion).detalle

    @Test fun `convierte directo y cruzado a traves de la base`() {
        repo.guardar(Moneda.USD, "3,75")
        val tasas = repo.guardar(Moneda.EUR, "4.05").valorOrNull()!!
        assertEquals(Dinero(37500, Moneda.PEN), tasas.convertir(Dinero(10000, Moneda.USD), Moneda.PEN).valorOrNull())
        assertEquals(Dinero(2667, Moneda.USD), tasas.convertir(Dinero(10000, Moneda.PEN), Moneda.USD).valorOrNull())
        assertEquals(Dinero(10800, Moneda.USD), tasas.convertir(Dinero(10000, Moneda.EUR), Moneda.USD).valorOrNull())
        assertEquals(Dinero(5, Moneda.EUR), tasas.convertir(Dinero(5, Moneda.EUR), Moneda.EUR).valorOrNull())
        val total = tasas.total(listOf(Dinero(10000, Moneda.PEN), Dinero(1000, Moneda.USD)), Moneda.PEN).valorOrNull()
        assertEquals(Dinero(13750), total)
        assertEquals(BigDecimal.ONE, tasas.tasa(Moneda.PEN))
    }

    @Test fun `avisa cuando falta una tasa o esta desactualizada`() {
        val vacias = repo.leer()
        assertEquals("Configura el tipo de cambio de USD.", detalle(vacias.convertir(Dinero(1, Moneda.USD), Moneda.PEN)))
        assertEquals("Configura el tipo de cambio de EUR.", detalle(vacias.total(listOf(Dinero(1, Moneda.EUR)), Moneda.PEN)))
        assertTrue(vacias.desactualizado(reloj.ahora()))
        repo.guardar(Moneda.USD, "3.7")
        assertFalse(repo.leer().desactualizado(reloj.ahora()))
        reloj.avanzar(Duration.ofDays(8))
        assertTrue(repo.leer().desactualizado(reloj.ahora()))
    }

    @Test fun `valida los tipos de cambio`() {
        assertEquals("La moneda base siempre vale 1.", detalle(repo.guardar(Moneda.PEN, "1")))
        assertEquals("Ingresa un tipo de cambio mayor que cero.", detalle(repo.guardar(Moneda.USD, "0")))
        assertEquals("Ingresa un tipo de cambio mayor que cero.", detalle(repo.guardar(Moneda.USD, "abc")))
        assertEquals("El tipo de cambio es demasiado alto.", detalle(repo.guardar(Moneda.USD, "20000")))
        assertEquals("Usa como máximo 4 decimales.", detalle(repo.guardar(Moneda.USD, "3.123456")))
        almacen.guardarTexto("tasa.EUR", "-1")
        assertEquals(emptyMap<Moneda, BigDecimal>(), repo.leer().tasas)
        assertEquals("3.7", repo.guardar(Moneda.USD, "3.7000").valorOrNull()!!.tasas[Moneda.USD]!!.toPlainString())
    }
}
