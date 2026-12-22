package com.savefinancial.saveio.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.ZoneId

class CommonTest {
    @Test fun `resultado encadena exito y fallo`() {
        val ok: Resultado<Int> = Resultado.Exito(2)
        assertEquals(6, ok.map { it * 3 }.valorOrNull())
        assertEquals(5, ok.flatMap { Resultado.Exito(it + 3) }.getOrElse { 0 })
        val fallo: Resultado<Int> = Resultado.Fallo(ErrorApp.NoEncontrado("la cartera"))
        assertEquals(-1, fallo.map { it * 3 }.getOrElse { -1 })
        assertEquals(-1, fallo.flatMap { Resultado.Exito(it) }.getOrElse { -1 })
        assertEquals("No se encontró la cartera.", fallo.errorOrNull()?.mensaje)
        assertNull(ok.errorOrNull())
        assertNull(fallo.valorOrNull())
        assertTrue(ok.esExito)
        assertFalse(fallo.esExito)
    }

    @Test fun `onExito y onFallo solo corren en su caso`() {
        val vistos = mutableListOf<String>()
        Resultado.Exito(1).onExito { vistos += "ok" }.onFallo { vistos += "mal" }
        Resultado.Fallo(ErrorApp.SinPermiso()).onExito { vistos += "ok2" }.onFallo { vistos += "mal2" }
        assertEquals(listOf("ok", "mal2"), vistos)
    }

    @Test fun `resultadoDe clasifica errores y deja pasar la cancelacion`() {
        assertTrue(resultadoDe { throw IOException("x") }.errorOrNull() is ErrorApp.SinConexion)
        assertEquals(4, resultadoDe { 4 }.valorOrNull())
        val cancelado = runCatching { resultadoDe { throw CancellationException("fin") } }
        assertTrue(cancelado.exceptionOrNull() is CancellationException)
    }

    @Test fun `la variante suspendible clasifica igual`() = runTest {
        assertEquals(3, resultadoDeSuspendible { 3 }.valorOrNull())
        assertTrue(resultadoDeSuspendible { throw IOException("x") }.errorOrNull() is ErrorApp.SinConexion)
        assertTrue(resultadoDeSuspendible({ ErrorApp.SinPermiso() }) { error("x") }.errorOrNull() is ErrorApp.SinPermiso)
        val cancelado = runCatching { resultadoDeSuspendible { throw CancellationException("fin") } }
        assertTrue(cancelado.exceptionOrNull() is CancellationException)
    }

    @Test fun `clasifica errores de red, permisos y desconocidos`() {
        assertTrue(ErrorApp.desde(SocketTimeoutException("timeout")) is ErrorApp.SinConexion)
        assertTrue(ErrorApp.desde(RuntimeException("wrap", RuntimeException("Unable to resolve host x"))) is ErrorApp.SinConexion)
        assertTrue(ErrorApp.desde(IllegalStateException("new row violates row-level security policy")) is ErrorApp.SinPermiso)
        val otro = ErrorApp.desde(IllegalStateException("\nfalla rara\nmás"))
        assertTrue(otro is ErrorApp.Desconocido)
        assertEquals("falla rara", otro.mensaje)
        assertEquals("Ocurrió un error", ErrorApp.Desconocido().mensaje)
        assertTrue(ErrorApp.SinConexion().esReintentable)
        assertFalse(ErrorApp.Validacion("monto", "Monto inválido").esReintentable)
        assertTrue(ErrorApp.Bloqueado(30).mensaje.contains("30 s"))
    }

    @Test fun `almacen en memoria y con prefijo`() {
        val base = AlmacenEnMemoria(mapOf("otro" to "x"))
        val a = AlmacenConPrefijo(base, "app")
        a.guardarTexto("nombre", "SaveIO")
        a.guardarNumero("n", 7)
        a.guardarBooleano("activo", true)
        assertEquals("SaveIO", a.texto("nombre"))
        assertEquals(7L, a.numero("n"))
        assertTrue(a.booleano("activo"))
        assertFalse(a.booleano("falta"))
        assertEquals(setOf("nombre", "n", "activo"), a.claves())
        assertEquals("SaveIO", base.texto("app.nombre"))
        a.borrar("nombre")
        assertNull(a.texto("nombre"))
        assertNull(base.numero("otro"))
        assertEquals(setOf("otro", "app.n", "app.activo"), base.claves())
    }

    @Test fun `reloj del sistema usa la zona por defecto`() {
        assertEquals(ZoneId.systemDefault(), RelojSistema.zona())
        assertEquals(RelojSistema.ahora().atZone(RelojSistema.zona()).toLocalDate(), RelojSistema.hoy())
    }
}
