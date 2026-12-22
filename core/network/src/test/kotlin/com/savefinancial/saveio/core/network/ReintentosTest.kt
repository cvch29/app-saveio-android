package com.savefinancial.saveio.core.network

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.testing.EsperaRegistrada
import com.savefinancial.saveio.core.testing.RelojFijo
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import kotlin.random.Random

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ReintentosTest {
    private val sinJitter = PoliticaReintento(maxIntentos = 4, esperaBaseMs = 100, esperaMaximaMs = 300, jitter = 0.0)

    @Test fun `espera exponencial con tope y jitter acotado`() {
        assertEquals(listOf(100L, 200L, 300L, 300L), (1..4).map { sinJitter.espera(it) })
        val conJitter = PoliticaReintento(esperaBaseMs = 1000, esperaMaximaMs = 1000, jitter = 0.5)
        repeat(50) { assertTrue(conJitter.espera(1, Random(it)) in 500..1000) }
        assertThrows(IllegalArgumentException::class.java) { PoliticaReintento(maxIntentos = 0) }
        assertThrows(IllegalArgumentException::class.java) { PoliticaReintento(esperaBaseMs = 10, esperaMaximaMs = 5) }
        assertThrows(IllegalArgumentException::class.java) { PoliticaReintento(jitter = 2.0) }
    }

    @Test fun `reintenta errores de red hasta tener exito`() = runTest {
        val espera = EsperaRegistrada()
        val r = conReintentos(sinJitter, dormir = espera.dormir) { intento ->
            if (intento < 3) throw IOException("sin red") else "listo"
        }
        assertEquals("listo", r.valorOrNull())
        assertEquals(listOf(100L, 200L), espera.esperas)
    }

    @Test fun `no reintenta errores que no son de red`() = runTest {
        val espera = EsperaRegistrada()
        var intentos = 0
        val r = conReintentos(sinJitter, dormir = espera.dormir) { intentos++; error("permission denied") }
        assertTrue(r.errorOrNull() is ErrorApp.SinPermiso)
        assertEquals(1, intentos)
        assertTrue(espera.esperas.isEmpty())
    }

    @Test fun `se rinde tras el maximo de intentos`() = runTest {
        val espera = EsperaRegistrada()
        var intentos = 0
        val r = conReintentos(sinJitter, dormir = espera.dormir) { intentos++; throw IOException("x") }
        assertTrue(r.errorOrNull() is ErrorApp.SinConexion)
        assertEquals(4, intentos)
        assertEquals(3, espera.esperas.size)
    }

    @Test fun `por defecto espera de verdad entre intentos`() = runTest {
        var intentos = 0
        val r = conReintentos { if (++intentos == 1) throw IOException("x") else "ok" }
        assertEquals("ok", r.valorOrNull())
        assertEquals(2, intentos)
        assertTrue(currentTime in 400L..600L)
    }

    @Test fun `el disyuntor abre, enfria y vuelve a cerrar`() {
        val reloj = RelojFijo.en(LocalDate.of(2026, 1, 1))
        val d = Disyuntor(reloj, umbralFallos = 2, enfriamiento = Duration.ofSeconds(10))
        assertTrue(d.permite())
        d.registrarFallo()
        assertEquals(Disyuntor.Estado.CERRADO, d.estado)
        d.registrarFallo()
        assertEquals(Disyuntor.Estado.ABIERTO, d.estado)
        assertFalse(d.permite())
        reloj.avanzar(Duration.ofSeconds(10))
        assertEquals(Disyuntor.Estado.SEMIABIERTO, d.estado)
        d.registrarFallo()
        assertEquals(Disyuntor.Estado.ABIERTO, d.estado)
        reloj.avanzar(Duration.ofSeconds(11))
        assertTrue(d.permite())
        d.registrarExito()
        assertEquals(Disyuntor.Estado.CERRADO, d.estado)
    }
}
