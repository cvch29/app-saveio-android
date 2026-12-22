package com.savefinancial.saveio.core.logging

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistroTest {
    @After fun limpiar() { Registro.limpiar(); Registro.nivelMinimo = Nivel.INFO }

    @Test fun `oculta datos sensibles`() {
        assertEquals("usuario a***@correo.com", Redactor.redactar("usuario ana.perez@correo.com"))
        assertEquals("Authorization: Bearer [oculto]", Redactor.redactar("Authorization: Bearer abc123"))
        assertEquals("password=[oculto]&x=1", Redactor.redactar("password=secreto&x=1"))
        assertEquals("tarjeta [tarjeta]", Redactor.redactar("tarjeta 4111 1111 1111 1111"))
        assertEquals("jwt [token]", Redactor.redactar("jwt eyJhbGciOi.eyJzdWIiOi.firma_123"))
        assertEquals("monto 1234.50", Redactor.redactar("monto 1234.50"))
    }

    @Test fun `filtra por nivel y no evalua mensajes descartados`() {
        val escritos = mutableListOf<String>()
        Registro.agregar { nivel, etiqueta, mensaje, error -> escritos += "$nivel/$etiqueta/$mensaje/${error?.message}" }
        Registro.agregar { _, _, _, _ -> error("un destino roto no detiene a los demás") }
        var evaluado = false
        Registro.d("x") { evaluado = true; "debug" }
        Registro.i("app") { "hola ana@correo.com" }
        Registro.w("red", IllegalStateException("caída")) { "reintento" }
        Registro.e("db") { "falló" }
        assertEquals(false, evaluado)
        assertEquals(listOf("INFO/app/hola a***@correo.com/null", "ADVERTENCIA/red/reintento/caída", "ERROR/db/falló/null"), escritos)
        Registro.nivelMinimo = Nivel.DEBUG
        Registro.d("x") { "debug" }
        assertTrue(escritos.last().startsWith("DEBUG"))
    }
}
