package com.savefinancial.saveio.core.featureflags

import com.savefinancial.saveio.core.common.AlmacenClaveValor

enum class Edicion { PERSONAL, NEGOCIOS }

enum class Bandera(val clave: String, val descripcion: String, private val porDefecto: Set<Edicion>) {
    PRESUPUESTOS("presupuestos", "Seguimiento de límites por categoría", Edicion.entries.toSet()),
    TENDENCIAS("tendencias", "Comparativas y gastos inusuales", Edicion.entries.toSet()),
    CALENDARIO("calendario", "Calendario de gastos", Edicion.entries.toSet()),
    BUSQUEDA("busqueda", "Búsqueda avanzada de movimientos", Edicion.entries.toSet()),
    VENCIMIENTOS("vencimientos", "Pagos por vencer", Edicion.entries.toSet()),
    BLOQUEO_PIN("bloqueo_pin", "Bloqueo con PIN", Edicion.entries.toSet()),
    IMPORTAR_CSV("importar_csv", "Importar movimientos desde CSV", setOf(Edicion.NEGOCIOS)),
    CONVERSOR("conversor", "Conversor de monedas", setOf(Edicion.NEGOCIOS)),
    MOVIMIENTOS_SIN_CONEXION("sin_conexion", "Guardar movimientos sin conexión", Edicion.entries.toSet());

    fun activaPorDefecto(edicion: Edicion) = edicion in porDefecto
}

class Banderas(private val edicion: Edicion, private val ajustes: AlmacenClaveValor) {
    fun activa(bandera: Bandera): Boolean =
        ajustes.texto(CLAVE + bandera.clave)?.toBooleanStrictOrNull() ?: bandera.activaPorDefecto(edicion)

    fun forzar(bandera: Bandera, activa: Boolean?) {
        if (activa == null) ajustes.borrar(CLAVE + bandera.clave) else ajustes.guardarTexto(CLAVE + bandera.clave, activa.toString())
    }

    fun activas(): Set<Bandera> = Bandera.entries.filter(::activa).toSet()

    private companion object {
        const val CLAVE = "bandera."
    }
}
