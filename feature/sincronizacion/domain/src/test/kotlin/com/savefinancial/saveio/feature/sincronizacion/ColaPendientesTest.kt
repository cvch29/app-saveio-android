package com.savefinancial.saveio.feature.sincronizacion

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.network.PoliticaReintento
import com.savefinancial.saveio.core.testing.RelojFijo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Duration
import java.time.LocalDate

class ColaPendientesTest {
    private val reloj = RelojFijo.en(LocalDate.of(2026, 11, 1))
    private val almacen = AlmacenEnMemoria()
    private var n = 0
    private val cola = ColaPendientes(almacen, reloj, PoliticaReintento(maxIntentos = 3, esperaBaseMs = 1_000, esperaMaximaMs = 10_000, jitter = 0.0)) { "op${n++}" }

    private fun encolar(desc: String) = cola.encolar(TipoOperacion.GASTO, "c1", desc, 10.0, "cat", "2026-11-01T10:00:00Z").also { reloj.avanzar(Duration.ofMillis(1)) }

    @Test fun `envia en orden y quita las enviadas`() = runTest {
        encolar("a"); encolar("b")
        val enviados = mutableListOf<String>()
        val r = cola.procesar { enviados += it.descripcion }
        assertEquals(listOf("a", "b"), enviados)
        assertEquals(ResumenSincronizacion(2, 0, 0, false), r)
        assertTrue(cola.todas().isEmpty())
    }

    @Test fun `sin conexion se detiene y espera con backoff`() = runTest {
        encolar("a"); encolar("b")
        var llamadas = 0
        val r = cola.procesar { llamadas++; throw IOException("sin red") }
        assertEquals(1, llamadas)
        assertEquals(ResumenSincronizacion(0, 2, 0, true), r)
        val op = cola.pendientes().first()
        assertEquals(1, op.intentos)
        assertEquals("No hay conexión a internet. Revisa tu red e inténtalo de nuevo.", op.ultimoError)
        assertEquals(ResumenSincronizacion(0, 2, 0, true), cola.procesar { error("no debería enviar mientras la cola está en pausa") })
        reloj.avanzar(Duration.ofSeconds(1))
        val enviados = mutableListOf<String>()
        assertEquals(2, cola.procesar { enviados += it.descripcion }.enviadas)
        assertEquals(listOf("a", "b"), enviados)
    }

    @Test fun `errores definitivos o demasiados intentos quedan como fallidos`() = runTest {
        encolar("sin permiso"); encolar("red")
        cola.procesar { if (it.descripcion == "red") throw IOException("x") else error("permission denied") }
        assertEquals(listOf("sin permiso"), cola.fallidas().map { it.descripcion })
        repeat(3) { reloj.avanzar(Duration.ofMinutes(1)); cola.procesar { throw IOException("x") } }
        assertEquals(2, cola.fallidas().size)
        assertEquals(ResumenSincronizacion(0, 0, 2, false), cola.procesar { })
        cola.reanudar()
        cola.reintentarAhora("op1")
        assertEquals(1, cola.procesar { }.enviadas)
        cola.descartar("op0")
        assertTrue(cola.todas().isEmpty())
    }

    @Test fun `la cola sobrevive a reinicios`() = runTest {
        encolar("persistente")
        val otra = ColaPendientes(almacen, reloj)
        assertEquals(listOf("persistente"), otra.pendientes().map { it.descripcion })
    }
}
