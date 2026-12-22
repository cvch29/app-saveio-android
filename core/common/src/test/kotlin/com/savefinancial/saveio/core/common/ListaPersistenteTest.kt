package com.savefinancial.saveio.core.common

import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListaPersistenteTest {
    @Serializable data class Item(val id: String, val n: Int = 0)

    @Test fun `guarda, actualiza y borra la clave al quedar vacia`() {
        val almacen = AlmacenEnMemoria()
        val l = ListaPersistente(almacen, "items", Item.serializer())
        assertEquals(emptyList<Item>(), l.leer())
        l.escribir(listOf(Item("a", 1)))
        assertEquals(listOf(Item("a", 1), Item("b")), l.actualizar { it + Item("b") })
        assertEquals(2, l.leer().size)
        l.actualizar { emptyList() }
        assertNull(almacen.texto("items"))
    }

    @Test fun `ignora campos desconocidos y respalda datos corruptos`() {
        val almacen = AlmacenEnMemoria(mapOf("items" to """[{"id":"a","n":2,"nuevo":true}]"""))
        val l = ListaPersistente(almacen, "items", Item.serializer())
        assertEquals(listOf(Item("a", 2)), l.leer())
        almacen.guardarTexto("items", "{roto")
        assertEquals(emptyList<Item>(), l.leer())
        assertEquals("{roto", almacen.texto("items.respaldo"))
        assertNull(almacen.texto("items"))
        almacen.guardarTexto("items", """[{"n":1}]""")
        assertEquals(emptyList<Item>(), l.leer())
    }
}
