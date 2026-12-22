package com.savefinancial.saveio

import org.junit.Assert.assertEquals
import org.junit.Test

class IdentidadTest {
    @Test fun identidad_de_la_app() {
        assertEquals("com.savefinancial.saveio", BuildConfig.APPLICATION_ID)
        assertEquals("saveio", BuildConfig.AUTH_SCHEME)
    }
}
