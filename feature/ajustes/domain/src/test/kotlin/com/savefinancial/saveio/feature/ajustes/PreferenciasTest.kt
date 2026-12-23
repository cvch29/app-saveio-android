package com.savefinancial.saveio.feature.ajustes

import com.savefinancial.saveio.core.common.AlmacenEnMemoria
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.money.Moneda
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferenciasTest {
    @Test fun `guarda y lee las preferencias`() {
        val repo = RepositorioPreferencias(AlmacenEnMemoria())
        assertEquals(Preferencias(), repo.leer())
        val p = Preferencias(diaCorte = 25, moneda = Moneda.USD, diasAviso = 7, minutosBloqueo = 0)
        assertEquals(p, repo.guardar(p).valorOrNull())
        assertEquals(p, repo.leer())
    }

    @Test fun `rechaza valores fuera de rango`() {
        val repo = RepositorioPreferencias(AlmacenEnMemoria())
        assertEquals("diaCorte", (repo.guardar(Preferencias(diaCorte = 31)).errorOrNull() as ErrorApp.Validacion).campo)
        assertEquals("diasAviso", (repo.guardar(Preferencias(diasAviso = 2)).errorOrNull() as ErrorApp.Validacion).campo)
        assertEquals("minutosBloqueo", (repo.guardar(Preferencias(minutosBloqueo = 2)).errorOrNull() as ErrorApp.Validacion).campo)
    }

    @Test fun `datos invalidos guardados vuelven al valor por defecto`() {
        val almacen = AlmacenEnMemoria(mapOf("ajustes.dia_corte" to 40L, "ajustes.moneda" to "XYZ", "ajustes.dias_aviso" to 9L, "ajustes.minutos_bloqueo" to 3L))
        assertEquals(Preferencias(), RepositorioPreferencias(almacen).leer())
    }

    @Test fun `mueve el dia de corte dentro del rango`() {
        assertEquals(6, Preferencias(diaCorte = 5).moverDiaCorte(1).diaCorte)
        assertEquals(4, Preferencias(diaCorte = 5).moverDiaCorte(-1).diaCorte)
        assertEquals(Preferencias.DIA_CORTE_MIN, Preferencias(diaCorte = 1).moverDiaCorte(-1).diaCorte)
        assertEquals(Preferencias.DIA_CORTE_MAX, Preferencias(diaCorte = 28).moverDiaCorte(1).diaCorte)
    }

    @Test fun `etiqueta de dias de aviso`() {
        assertEquals("1 día", Preferencias.etiquetaDias(1))
        assertEquals("5 días", Preferencias.etiquetaDias(5))
    }
}
