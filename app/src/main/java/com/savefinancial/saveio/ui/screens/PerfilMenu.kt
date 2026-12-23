package com.savefinancial.saveio.ui.screens

import androidx.compose.ui.graphics.Color
import com.savefinancial.saveio.core.featureflags.Bandera
import com.savefinancial.saveio.core.featureflags.Plan
import com.savefinancial.saveio.data.Cartera
import com.savefinancial.saveio.ui.Route
import com.savefinancial.saveio.ui.theme.C

internal data class MenuItem(val icon: String, val color: Color, val label: String, val route: Route?)

internal data class PerfilUsuario(val nombre: String, val inicial: Char) {
    companion object {
        fun desde(email: String): PerfilUsuario {
            val nombre = email.substringBefore("@").ifBlank { "Usuario" }
            return PerfilUsuario(nombre, nombre.first().uppercaseChar())
        }
    }
}

private val COLORES_AVATAR = listOf(0xFF1F75EE, 0xFF10305F, 0xFF0E9CC4, 0xFF4F6BED, 0xFF3FA9E8, 0xFF1A5FD0)

internal fun colorAvatar(inicial: Char): Color =
    if (inicial in 'A'..'Z') Color(COLORES_AVATAR[(inicial - 'A') % COLORES_AVATAR.size]) else C.primary

internal fun etiquetaPlan(plan: Plan): String = if (plan == Plan.PREMIUM) "Plan Premium" else "Plan gratuito"

internal fun etiquetaVersion(version: String, plan: Plan): String =
    if (plan == Plan.PREMIUM) "Versión $version · Premium" else "Versión $version"

internal fun etiquetaPendientes(pendientes: Int): String =
    if (pendientes == 0) "Pendientes de enviar" else "Pendientes de enviar ($pendientes)"

internal fun rolEnCartera(cartera: Cartera?): String? = cartera?.let { if (it.isOwner) "Propietario" else "Miembro" }

internal fun seccionesPerfil(
    activa: (Bandera) -> Boolean,
    pendientes: Int,
    version: String,
    plan: Plan,
): List<Pair<String, List<MenuItem>>> {
    fun MenuItem.si(bandera: Bandera) = takeIf { activa(bandera) }
    val analisis = listOfNotNull(
        MenuItem("pie-chart-outline", C.primary, "Presupuestos", Route.Presupuestos).si(Bandera.PRESUPUESTOS),
        MenuItem("trending-up-outline", C.indigo, "Tendencias", Route.Tendencias).si(Bandera.TENDENCIAS),
        MenuItem("calendar-outline", C.cian, "Calendario de gastos", Route.Calendario).si(Bandera.CALENDARIO),
        MenuItem("search-outline", C.marino, "Buscar movimientos", Route.Buscar).si(Bandera.BUSQUEDA),
        MenuItem("receipt-outline", C.primary, "Pagos por vencer", Route.Vencimientos).si(Bandera.VENCIMIENTOS),
    )
    val herramientas = listOfNotNull(
        MenuItem("repeat-outline", C.primary, "Gastos recurrentes", Route.Recurrentes),
        MenuItem("split-outline", C.cian, "Dividir gastos", Route.Dividir),
        MenuItem("pricetags-outline", C.primary, "Categorías", Route.Categorias),
        MenuItem("download-outline", C.marino, "Exportar datos", Route.Exportar),
        MenuItem("people-outline", C.indigo, "Compartir cartera", Route.Miembros),
        MenuItem("document-text-outline", C.cian, "Importar CSV", Route.Importar).si(Bandera.IMPORTAR_CSV),
        MenuItem("cash-outline", C.marino, "Conversor de monedas", Route.Conversor).si(Bandera.CONVERSOR),
        MenuItem("send", C.orange, etiquetaPendientes(pendientes), Route.Pendientes).si(Bandera.MOVIMIENTOS_SIN_CONEXION),
    )
    val cuenta = listOfNotNull(
        MenuItem("lock-closed-outline", C.primary, "Cambiar contraseña", Route.CambiarPassword),
        MenuItem("lock-open-outline", C.indigo, "Bloqueo con PIN", Route.Seguridad).si(Bandera.BLOQUEO_PIN),
        MenuItem("construct-outline", C.pizarra, "Ajustes", Route.Ajustes),
        MenuItem("shield-checkmark-outline", C.indigo, "Privacidad", Route.Privacidad),
        MenuItem("help-circle-outline", C.celeste, "Ayuda", Route.Ayuda),
        MenuItem("information-circle-outline", C.textMuted, etiquetaVersion(version, plan), null),
    )
    return listOfNotNull(
        ("Análisis y control" to analisis).takeIf { analisis.isNotEmpty() },
        "Herramientas" to herramientas,
        "Cuenta" to cuenta,
    )
}
