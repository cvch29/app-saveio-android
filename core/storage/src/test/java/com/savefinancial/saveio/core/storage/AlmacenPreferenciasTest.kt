package com.savefinancial.saveio.core.storage

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class AlmacenPreferenciasTest {
    private val editor = mock(SharedPreferences.Editor::class.java)
    private val prefs = mock(SharedPreferences::class.java).also {
        `when`(it.edit()).thenReturn(editor)
        `when`(it.all).thenReturn(mapOf("texto" to "hola", "numero" to 5L, "float" to 1.5f))
    }
    private val almacen = AlmacenPreferencias(prefs)

    @Test fun `lee valores del tipo esperado y tolera otros tipos`() {
        assertEquals("hola", almacen.texto("texto"))
        assertEquals(5L, almacen.numero("numero"))
        assertNull(almacen.texto("numero"))
        assertNull(almacen.numero("float"))
        assertNull(almacen.texto("falta"))
        assertEquals(setOf("texto", "numero", "float"), almacen.claves())
    }

    @Test fun `escribe y borra con el editor`() {
        almacen.guardarTexto("a", "b")
        almacen.guardarNumero("n", 9)
        almacen.borrar("a")
        verify(editor).putString("a", "b")
        verify(editor).putLong("n", 9)
        verify(editor).remove("a")
    }
}
