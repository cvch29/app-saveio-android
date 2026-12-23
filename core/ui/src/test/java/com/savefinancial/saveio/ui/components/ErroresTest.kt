package com.savefinancial.saveio.ui.components

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.data.Gasto
import com.savefinancial.saveio.data.Ingreso
import com.savefinancial.saveio.domain.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class ErroresTest {
    @Test fun traduce_cada_error_conocido() {
        val casos = mapOf(
            "Invalid login credentials" to "Correo o contraseña incorrectos.",
            "email_not_confirmed" to "Confirma tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada.",
            "User already registered" to "Ya existe una cuenta con este correo.",
            "weak_password" to "La contraseña es demasiado débil. Usa al menos 6 caracteres.",
            "same_password" to "La nueva contraseña debe ser distinta a la actual.",
            "Too many requests" to "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.",
            "invalid format" to "El correo electrónico no es válido.",
            "Unable to resolve host" to "No hay conexión a internet. Revisa tu red e inténtalo de nuevo.",
        )
        casos.forEach { (mensaje, esperado) -> assertEquals(mensaje, esperado, friendlyError(Exception(mensaje))) }
    }

    @Test fun errores_de_red_y_desconocidos() {
        assertEquals("No hay conexión a internet. Revisa tu red e inténtalo de nuevo.", friendlyError(IOException()))
        assertEquals("Primera línea", friendlyError(Exception("\nPrimera línea\nsegunda")))
        assertEquals("Ocurrió un error", friendlyError(Exception()))
    }

    @Test fun mensaje_de_error_de_la_app() {
        assertEquals("Correo o contraseña incorrectos.", mensajeDe(ErrorApp.Desconocido(Exception("invalid_credentials"))))
        assertEquals("Ocurrió un error", mensajeDe(ErrorApp.Desconocido()))
        assertEquals(ErrorApp.SinPermiso().mensaje, mensajeDe(ErrorApp.SinPermiso()))
    }

    @Test fun convierte_gastos_e_ingresos_en_movimientos() {
        val gasto = Gasto("g1", "c", "Taxi al centro", 12.5, null, "2026-11-20T10:00:00+00:00").aMovimiento()!!
        assertEquals(TipoMovimiento.GASTO, gasto.tipo)
        assertEquals("Transporte", gasto.categoria)
        assertEquals(LocalDate.of(2026, 11, 20), gasto.fecha)
        val ingreso = Ingreso("i1", "c", "Pago", 1500.0, "sueldo", "2026-11-22T10:00:00+00:00").aMovimiento()!!
        assertEquals(TipoMovimiento.INGRESO, ingreso.tipo)
        assertEquals("Sueldo", ingreso.categoria)
        assertNull(Gasto("g2", "c", "Sin fecha", 1.0, null, null).aMovimiento())
    }
}
