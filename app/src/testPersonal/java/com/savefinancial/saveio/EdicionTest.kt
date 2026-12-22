package com.savefinancial.saveio

import org.junit.Assert.assertEquals
import org.junit.Test

class EdicionTest {
    @Test fun etiqueta_de_version() = assertEquals("Versión 2.0.0", Edicion.etiqueta("2.0.0"))

    @Test fun identidad_de_la_edicion() {
        assertEquals("com.savefinancial.saveio", BuildConfig.APPLICATION_ID)
        assertEquals("saveio", BuildConfig.AUTH_SCHEME)
    }
}
