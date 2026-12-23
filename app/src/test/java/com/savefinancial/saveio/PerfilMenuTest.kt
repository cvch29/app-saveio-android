package com.savefinancial.saveio

import androidx.compose.ui.graphics.Color
import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.core.featureflags.Plan
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.screens.PerfilUsuario
import com.savefinancial.saveio.ui.screens.colorAvatar
import com.savefinancial.saveio.ui.screens.etiquetaPendientes
import com.savefinancial.saveio.ui.screens.etiquetaPlan
import com.savefinancial.saveio.ui.screens.etiquetaVersion
import com.savefinancial.saveio.ui.screens.rolEnCartera
import com.savefinancial.saveio.ui.screens.seccionesPerfil
import com.savefinancial.saveio.ui.theme.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerfilMenuTest {
    @Test fun usuario_desde_el_correo() {
        assertEquals(PerfilUsuario("ana.lopez", 'A'), PerfilUsuario.desde("ana.lopez@saveio.app"))
        assertEquals(PerfilUsuario("Usuario", 'U'), PerfilUsuario.desde(""))
    }

    @Test fun color_del_avatar_por_inicial() {
        assertEquals(Color(0xFF1F75EE), colorAvatar('A'))
        assertEquals(Color(0xFF1F75EE), colorAvatar('G'))
        assertEquals(Color(0xFF10305F), colorAvatar('Z'))
        assertEquals(C.primary, colorAvatar('9'))
    }

    @Test fun etiquetas_segun_el_plan() {
        assertEquals("Plan gratuito", etiquetaPlan(Plan.GRATIS))
        assertEquals("Plan Premium", etiquetaPlan(Plan.PREMIUM))
        assertEquals("Versión 2.0.0", etiquetaVersion("2.0.0", Plan.GRATIS))
        assertEquals("Versión 2.0.0 · Premium", etiquetaVersion("2.0.0", Plan.PREMIUM))
    }

    @Test fun etiqueta_de_pendientes() {
        assertEquals("Pendientes de enviar", etiquetaPendientes(0))
        assertEquals("Pendientes de enviar (3)", etiquetaPendientes(3))
    }

    @Test fun rol_en_la_cartera() {
        assertNull(rolEnCartera(null))
        assertEquals("Propietario", rolEnCartera(Cartera("c1", "Casa", "u1", myRole = "owner")))
        assertEquals("Miembro", rolEnCartera(Cartera("c1", "Casa", "u1")))
    }

    @Test fun todas_las_funciones_activas() {
        val secciones = seccionesPerfil({ true }, pendientes = 2, version = "2.0.0", plan = Plan.PREMIUM).toMap()
        assertEquals(listOf("Análisis y control", "Herramientas", "Cuenta"), secciones.keys.toList())
        assertEquals(5, secciones.getValue("Análisis y control").size)
        assertTrue(secciones.getValue("Herramientas").any { it.label == "Pendientes de enviar (2)" && it.route == Route.Pendientes })
        val version = secciones.getValue("Cuenta").last()
        assertEquals("Versión 2.0.0 · Premium", version.label)
        assertNull(version.route)
    }

    @Test fun sin_funciones_opcionales_oculta_analisis() {
        val secciones = seccionesPerfil({ false }, pendientes = 0, version = "2.0.0", plan = Plan.GRATIS).toMap()
        assertFalse("Análisis y control" in secciones)
        val rutas = secciones.values.flatten().mapNotNull { it.route }
        listOf(Route.Importar, Route.Conversor, Route.Pendientes, Route.Seguridad).forEach { assertFalse(it in rutas) }
        assertTrue(Route.Ajustes in rutas)
    }

    @Test fun solo_las_banderas_activas() {
        val secciones = seccionesPerfil({ it == Bandera.TENDENCIAS }, pendientes = 0, version = "1.0", plan = Plan.GRATIS).toMap()
        assertEquals(listOf(Route.Tendencias), secciones.getValue("Análisis y control").map { it.route })
    }
}
