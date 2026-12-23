package com.savefinancial.saveio.core.featureflags

import com.savefinancial.saveio.core.common.AlmacenClaveValor

enum class Plan {
    GRATIS,
    PREMIUM;

    companion object {
        fun desde(valor: String?): Plan = if (valor.equals("premium", ignoreCase = true)) PREMIUM else GRATIS
    }
}

enum class Bandera(val clave: String, val descripcion: String, val premium: Boolean = false) {
    PRESUPUESTOS("presupuestos", "Seguimiento de límites por categoría"),
    TENDENCIAS("tendencias", "Comparativas y gastos inusuales"),
    CALENDARIO("calendario", "Calendario de gastos"),
    BUSQUEDA("busqueda", "Búsqueda avanzada de movimientos"),
    VENCIMIENTOS("vencimientos", "Pagos por vencer"),
    BLOQUEO_PIN("bloqueo_pin", "Bloqueo con PIN"),
    IMPORTAR_CSV("importar_csv", "Importar movimientos desde CSV", premium = true),
    CONVERSOR("conversor", "Conversor de monedas", premium = true),
    MOVIMIENTOS_SIN_CONEXION("sin_conexion", "Guardar movimientos sin conexión"),
}

class Banderas(private val plan: () -> Plan, private val ajustes: AlmacenClaveValor) {
    fun disponible(bandera: Bandera): Boolean = !bandera.premium || plan() == Plan.PREMIUM

    fun activa(bandera: Bandera): Boolean =
        disponible(bandera) && (ajustes.texto(CLAVE + bandera.clave)?.toBooleanStrictOrNull() ?: true)

    fun forzar(bandera: Bandera, activa: Boolean?) {
        if (activa == null) ajustes.borrar(CLAVE + bandera.clave) else ajustes.guardarTexto(CLAVE + bandera.clave, activa.toString())
    }

    fun activas(): Set<Bandera> = Bandera.entries.filter(::activa).toSet()

    private companion object {
        const val CLAVE = "bandera."
    }
}
