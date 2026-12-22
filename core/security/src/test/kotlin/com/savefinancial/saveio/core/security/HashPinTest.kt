package com.savefinancial.saveio.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HashPinTest {
    private val h = HashPin(iteraciones = 10_000)

    @Test fun `verifica el pin correcto y rechaza otros`() {
        val guardado = h.hash("482915".toCharArray())
        assertTrue(guardado.startsWith("pbkdf2-sha256$10000$"))
        assertTrue(h.verificar("482915".toCharArray(), guardado))
        assertFalse(h.verificar("482916".toCharArray(), guardado))
    }

    @Test fun `cada hash usa una sal distinta`() {
        assertNotEquals(h.hash("1357".toCharArray()), h.hash("1357".toCharArray()))
    }

    @Test fun `rechaza formatos alterados`() {
        listOf("", "md5\$1\$2\$3", "pbkdf2-sha256\$100\$AAAA\$AAAA", "pbkdf2-sha256\$x\$AAAA\$AAAA", "pbkdf2-sha256\$10000\$***\$AAAA", "pbkdf2-sha256\$10000\$AAAA\$***", "a\$b").forEach {
            assertFalse(it, h.verificar("1".toCharArray(), it))
        }
    }

    @Test fun `detecta hashes con otras iteraciones`() {
        val guardado = h.hash("2468".toCharArray())
        assertFalse(h.necesitaActualizar(guardado))
        assertTrue(HashPin(iteraciones = 20_000).necesitaActualizar(guardado))
        assertTrue(HashPin(iteraciones = 20_000).verificar("2468".toCharArray(), guardado))
        assertThrows(IllegalArgumentException::class.java) { HashPin(iteraciones = 1) }
    }
}
