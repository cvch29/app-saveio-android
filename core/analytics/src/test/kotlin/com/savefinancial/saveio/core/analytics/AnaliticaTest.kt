package com.savefinancial.saveio.core.analytics

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.logging.Registro
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnaliticaTest {
    @After fun limpiar() = Registro.limpiar()

    @Test fun `solo registra con consentimiento`() {
        val vistos = mutableListOf<String>()
        val r = RastreadorConConsentimiento(AlmacenEnMemoria(), { vistos += it.nombre })
        r.registrar(Evento.PantallaVista("inicio"))
        assertFalse(r.consentimiento)
        r.consentimiento = true
        r.registrar(Evento.FuncionUsada("calendario"))
        assertTrue(r.consentimiento)
        assertEquals(listOf("funcion_usada"), vistos)
    }

    @Test fun `el compuesto sigue aunque un destino falle`() {
        val vistos = mutableListOf<Map<String, String>>()
        RastreadorCompuesto(listOf(Rastreador { error("x") }, Rastreador { vistos += it.propiedades })).registrar(Evento.ImportacionTerminada(10, 2))
        assertEquals(listOf(mapOf("filas" to "10", "errores" to "2")), vistos)
    }

    @Test fun `el registro escribe nombre y propiedades`() {
        val lineas = mutableListOf<String>()
        Registro.agregar { _, etiqueta, mensaje, _ -> lineas += "$etiqueta: $mensaje" }
        RastreadorRegistro.registrar(Evento.SincronizacionTerminada(3, 1))
        RastreadorRegistro.registrar(Evento.ErrorMostrado("SinConexion"))
        assertEquals(listOf("analitica: sincronizacion_terminada enviadas=3 pendientes=1", "analitica: error_mostrado tipo=SinConexion"), lineas)
    }
}
