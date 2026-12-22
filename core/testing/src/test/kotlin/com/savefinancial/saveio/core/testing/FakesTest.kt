package com.savefinancial.saveio.core.testing

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class FakesTest {
    @Test fun `el reloj fijo avanza solo cuando se le pide`() {
        val r = RelojFijo.en(LocalDate.of(2026, 3, 31), hora = 23)
        assertEquals(LocalDate.of(2026, 3, 31), r.hoy())
        r.avanzar(Duration.ofHours(2))
        assertEquals(LocalDate.of(2026, 4, 1), r.hoy())
    }

    @Test fun `la espera registrada guarda cada pausa`() = runBlocking {
        val e = EsperaRegistrada()
        e.dormir(100); e.dormir(250)
        assertEquals(listOf(100L, 250L), e.esperas)
    }
}
