package com.savefinancial.saveio.feature.vencimientos

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.testing.RelojFijo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class VencimientosTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun `ciclos mensuales respetan meses cortos sin perder el dia original`() {
        val v = Vencimiento("1", "Alquiler", 1200.0, Frecuencia.MENSUAL, "2026-01-31")
        assertEquals(listOf(d(2026, 1, 31), d(2026, 2, 28), d(2026, 3, 31), d(2026, 4, 30)), (0L..3L).map(v::fechaDelCiclo))
        assertEquals(d(2026, 1, 31), v.proximaFecha())
        assertEquals(d(2026, 3, 31), v.copy(ultimoPagado = "2026-02-28").proximaFecha())
        val anual = Vencimiento("2", "Seguro", 300.0, Frecuencia.ANUAL, "2024-02-29", "2024-02-29")
        assertEquals(d(2025, 2, 28), anual.proximaFecha())
        val unico = Vencimiento("3", "Matrícula", 500.0, Frecuencia.UNICO, "2026-03-10")
        assertEquals(d(2026, 3, 10), unico.proximaFecha())
        assertNull(unico.copy(ultimoPagado = "2026-03-10").proximaFecha())
        assertEquals(d(2026, 3, 10), unico.fechaDelCiclo(5))
    }

    @Test fun `evalua el estado segun los dias de aviso`() {
        val v = Vencimiento("1", "Luz", 80.0, Frecuencia.MENSUAL, "2026-05-10")
        assertEquals(Estado.VENCIDO, Evaluador.evaluar(v, d(2026, 5, 11), 3).estado)
        assertEquals(Estado.PROXIMO, Evaluador.evaluar(v, d(2026, 5, 7), 3).estado)
        assertEquals(Estado.PENDIENTE, Evaluador.evaluar(v, d(2026, 5, 6), 3).estado)
        assertEquals(4L, Evaluador.evaluar(v, d(2026, 5, 6), 3).diasRestantes)
        val pagado = Evaluador.evaluar(Vencimiento("2", "x", 1.0, Frecuencia.UNICO, "2026-01-01", "2026-01-01"), d(2026, 5, 6), 3)
        assertEquals(Estado.PAGADO, pagado.estado)
        assertNull(pagado.diasRestantes)
    }

    @Test fun `el repositorio valida, ordena, marca pagos y elimina`() {
        val reloj = RelojFijo.en(d(2026, 5, 8))
        var n = 0
        val repo = RepositorioVencimientos(AlmacenEnMemoria(), reloj) { "id${n++}" }
        assertTrue(repo.agregar(" ", 10.0, Frecuencia.MENSUAL, d(2026, 5, 9)).errorOrNull() is ErrorApp.Validacion)
        assertTrue(repo.agregar("Agua", -1.0, Frecuencia.MENSUAL, d(2026, 5, 9)).errorOrNull() is ErrorApp.Validacion)
        repo.agregar("Internet", 99.9, Frecuencia.MENSUAL, d(2026, 5, 20))
        repo.agregar("Agua", 45.0, Frecuencia.MENSUAL, d(2026, 5, 9))
        repo.agregar("Gimnasio", 120.0, Frecuencia.MENSUAL, d(2026, 5, 1))
        assertEquals(listOf("Gimnasio", "Agua", "Internet"), repo.estados(3).map { it.vencimiento.nombre })
        assertEquals(listOf(Estado.VENCIDO, Estado.PROXIMO), repo.porAtender(3).map { it.estado })
        val pagado = repo.marcarPagado("id2").valorOrNull()!!
        assertEquals("2026-05-01", pagado.ultimoPagado)
        assertEquals(d(2026, 6, 1), repo.estados(3).last().fecha)
        assertTrue(repo.marcarPagado("nada").errorOrNull() is ErrorApp.NoEncontrado)
        repo.eliminar("id0")
        assertEquals(listOf("Agua", "Gimnasio"), repo.todos().map { it.nombre })
        reloj.avanzar(Duration.ofDays(30))
        assertEquals(2, repo.porAtender(3).size)
        val unico = repo.agregar("Trámite", 30.0, Frecuencia.UNICO, d(2026, 6, 1)).valorOrNull()!!
        repo.marcarPagado(unico.id)
        assertEquals(unico.id, repo.marcarPagado(unico.id).valorOrNull()!!.id)
    }
}
