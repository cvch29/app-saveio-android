package com.savefinancial.saveio.core.featureflags

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BanderasTest {
    private val premium = Bandera.entries.filter { it.premium }.toSet()

    @Test fun `el plan gratis activa todo menos lo premium`() {
        val gratis = Banderas({ Plan.GRATIS }, AlmacenEnMemoria())
        assertEquals(setOf(Bandera.IMPORTAR_CSV, Bandera.CONVERSOR), premium)
        assertFalse(gratis.disponible(Bandera.IMPORTAR_CSV))
        assertTrue(gratis.disponible(Bandera.PRESUPUESTOS))
        assertEquals(Bandera.entries.toSet() - premium, gratis.activas())
    }

    @Test fun `el plan premium activa todo`() {
        assertEquals(Bandera.entries.toSet(), Banderas({ Plan.PREMIUM }, AlmacenEnMemoria()).activas())
    }

    @Test fun `forzar no activa lo premium sin el plan`() {
        val almacen = AlmacenEnMemoria()
        var plan = Plan.GRATIS
        val b = Banderas({ plan }, almacen)
        b.forzar(Bandera.CONVERSOR, true)
        assertFalse(b.activa(Bandera.CONVERSOR))
        plan = Plan.PREMIUM
        assertTrue(b.activa(Bandera.CONVERSOR))
        b.forzar(Bandera.CONVERSOR, false)
        assertFalse(b.activa(Bandera.CONVERSOR))
    }

    @Test fun `se puede forzar y volver al valor por defecto`() {
        val b = Banderas({ Plan.GRATIS }, AlmacenEnMemoria(mapOf("bandera.calendario" to "valor-roto")))
        assertTrue(b.activa(Bandera.CALENDARIO))
        b.forzar(Bandera.CALENDARIO, false)
        assertFalse(b.activa(Bandera.CALENDARIO))
        b.forzar(Bandera.CALENDARIO, null)
        assertTrue(b.activa(Bandera.CALENDARIO))
    }

    @Test fun `lee el plan del perfil`() {
        assertEquals(Plan.PREMIUM, Plan.desde("premium"))
        assertEquals(Plan.PREMIUM, Plan.desde("Premium"))
        assertEquals(Plan.GRATIS, Plan.desde("gratis"))
        assertEquals(Plan.GRATIS, Plan.desde(null))
        assertEquals(Plan.GRATIS, Plan.desde("negocios"))
    }
}
