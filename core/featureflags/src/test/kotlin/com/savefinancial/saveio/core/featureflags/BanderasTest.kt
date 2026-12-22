package com.savefinancial.saveio.core.featureflags

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BanderasTest {
    @Test fun `cada edicion tiene sus valores por defecto`() {
        val personal = Banderas(Edicion.PERSONAL, AlmacenEnMemoria())
        val negocios = Banderas(Edicion.NEGOCIOS, AlmacenEnMemoria())
        assertFalse(personal.activa(Bandera.IMPORTAR_CSV))
        assertTrue(negocios.activa(Bandera.IMPORTAR_CSV))
        assertTrue(personal.activa(Bandera.PRESUPUESTOS))
        assertEquals(Bandera.entries.size - 2, personal.activas().size)
        assertEquals(Bandera.entries.toSet(), negocios.activas())
    }

    @Test fun `se puede forzar y volver al valor por defecto`() {
        val almacen = AlmacenEnMemoria(mapOf("bandera.conversor" to "valor-roto"))
        val b = Banderas(Edicion.PERSONAL, almacen)
        assertFalse(b.activa(Bandera.CONVERSOR))
        b.forzar(Bandera.CONVERSOR, true)
        assertTrue(b.activa(Bandera.CONVERSOR))
        b.forzar(Bandera.CALENDARIO, false)
        assertFalse(b.activa(Bandera.CALENDARIO))
        b.forzar(Bandera.CALENDARIO, null)
        assertTrue(b.activa(Bandera.CALENDARIO))
    }
}
