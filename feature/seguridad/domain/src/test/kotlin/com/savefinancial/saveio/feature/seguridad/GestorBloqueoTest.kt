package com.savefinancial.saveio.feature.seguridad

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.security.HashPin
import com.savefinancial.saveio.core.testing.RelojFijo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class GestorBloqueoTest {
    private val reloj = RelojFijo.en(LocalDate.of(2026, 8, 1))
    private val almacen = AlmacenEnMemoria()
    private val gestor = GestorBloqueo(almacen, reloj, HashPin(iteraciones = 10_000))

    private fun detalle(r: com.savefinancial.saveio.core.common.Resultado<Unit>) = (r.errorOrNull() as ErrorApp.Validacion).detalle

    @Test fun `rechaza pines debiles o mal confirmados`() {
        assertEquals("El PIN debe tener entre 4 y 6 números.", detalle(gestor.validarNuevo("12a4", "12a4")))
        assertEquals("El PIN debe tener entre 4 y 6 números.", detalle(gestor.validarNuevo("123", "123")))
        listOf("0000", "1234", "9876", "2580", "456789").forEach { assertTrue(it, GestorBloqueo.esTrivial(it)) }
        assertFalse(GestorBloqueo.esTrivial("4829"))
        assertEquals("Ese PIN es fácil de adivinar. Elige otro.", detalle(gestor.validarNuevo("1111", "1111")))
        assertEquals("Los PIN no coinciden.", detalle(gestor.validarNuevo("4829", "4828")))
        assertFalse(gestor.configurar("4829", "4828").esExito)
        assertFalse(gestor.activo)
    }

    @Test fun `bloquea con espera creciente tras varios fallos`() {
        assertTrue(gestor.verificar("lo-que-sea").esExito)
        assertTrue(gestor.configurar("4829", "4829").esExito)
        assertTrue(gestor.activo)
        assertEquals("PIN incorrecto. Te quedan 4 intentos.", detalle(gestor.verificar("0001")))
        repeat(2) { gestor.verificar("0001") }
        assertEquals("PIN incorrecto. Te queda 1 intento.", detalle(gestor.verificar("0001")))
        assertEquals(ErrorApp.Bloqueado(30), gestor.verificar("0001").errorOrNull())
        assertEquals(ErrorApp.Bloqueado(30), gestor.verificar("4829").errorOrNull())
        reloj.avanzar(Duration.ofSeconds(10))
        assertEquals(20, gestor.segundosDeEspera())
        reloj.avanzar(Duration.ofSeconds(20))
        assertEquals(ErrorApp.Bloqueado(60), gestor.verificar("0001").errorOrNull())
        reloj.avanzar(Duration.ofMinutes(1))
        assertTrue(gestor.verificar("4829").esExito)
        assertEquals("PIN incorrecto. Te quedan 4 intentos.", detalle(gestor.verificar("0001")))
    }

    @Test fun `la espera tiene un maximo`() {
        gestor.configurar("4829", "4829")
        repeat(20) { gestor.verificar("0001"); reloj.avanzar(Duration.ofHours(1)) }
        gestor.verificar("0001")
        assertEquals(GestorBloqueo.ESPERA_MAXIMA.seconds, gestor.segundosDeEspera())
    }

    @Test fun `desactivar exige el pin y actualiza hashes antiguos`() {
        GestorBloqueo(almacen, reloj, HashPin(iteraciones = 20_000)).configurar("4829", "4829")
        val viejo = almacen.texto("bloqueo.hash")
        assertTrue(gestor.verificar("4829").esExito)
        assertTrue(almacen.texto("bloqueo.hash") != viejo)
        assertFalse(gestor.desactivar("0001").esExito)
        assertTrue(gestor.desactivar("4829").esExito)
        assertFalse(gestor.activo)
    }

    @Test fun `decide si bloquear al volver a la app`() {
        assertFalse(gestor.debeBloquear(null, 1))
        gestor.configurar("4829", "4829")
        assertTrue(gestor.debeBloquear(null, 1))
        val salida = reloj.ahora()
        reloj.avanzar(Duration.ofSeconds(59))
        assertFalse(gestor.debeBloquear(salida, 1))
        reloj.avanzar(Duration.ofSeconds(1))
        assertTrue(gestor.debeBloquear(salida, 1))
        assertTrue(gestor.debeBloquear(reloj.ahora(), 0))
        gestor.verificar("0001")
        gestor.olvidar()
        assertFalse(gestor.activo)
        assertEquals(0, gestor.segundosDeEspera())
    }
}
