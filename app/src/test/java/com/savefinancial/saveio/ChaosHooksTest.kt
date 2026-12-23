package com.savefinancial.saveio

import com.savefinancial.saveio.chaos.ChaosHooks
import org.junit.Assert.assertNull
import org.junit.Test

class ChaosHooksTest {
    @Test fun la_build_estandar_no_intercepta_solicitudes() {
        assertNull(ChaosHooks.antesDeSolicitud)
    }
}
