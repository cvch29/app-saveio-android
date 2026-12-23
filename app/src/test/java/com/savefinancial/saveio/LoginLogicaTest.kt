package com.savefinancial.saveio

import com.savefinancial.saveio.ui.screens.AvisoError
import com.savefinancial.saveio.ui.screens.avisoDeLogin
import com.savefinancial.saveio.ui.screens.conAviso
import com.savefinancial.saveio.ui.screens.faltanCampos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class LoginLogicaTest {
    @Test fun exige_correo_y_contrasena() {
        assertTrue(faltanCampos(" ", "secreta"))
        assertTrue(faltanCampos("ana@saveio.app", ""))
        assertFalse(faltanCampos("ana@saveio.app", "secreta"))
    }

    @Test fun sin_conexion_usa_su_propio_aviso() {
        assertEquals(
            AvisoError("Sin conexión", "No hay conexión a internet. Revisa tu red e inténtalo de nuevo.", "error-conexion"),
            avisoDeLogin(IOException("timeout")),
        )
    }

    @Test fun credenciales_invalidas_usan_el_aviso_general() {
        assertEquals(AvisoError("Error", "Correo o contraseña incorrectos.", "alert-message"), avisoDeLogin(Exception("invalid_credentials")))
    }

    @Test fun con_aviso_reporta_el_error() = runBlocking {
        var error: Throwable? = null
        conAviso({ error = it }) { throw IllegalStateException("falla") }
        assertEquals("falla", error?.message)
    }

    @Test fun con_aviso_no_reporta_si_todo_sale_bien() = runBlocking {
        var error: Throwable? = null
        var corrio = false
        conAviso({ error = it }) { corrio = true }
        assertTrue(corrio)
        assertNull(error)
    }

    @Test(expected = CancellationException::class)
    fun con_aviso_propaga_la_cancelacion() = runBlocking {
        conAviso({ throw AssertionError("no debe reportarse") }) { throw CancellationException("cancelado") }
    }
}
