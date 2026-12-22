package com.savefinancial.saveio.core.analytics

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.logging.Registro

sealed class Evento(val nombre: String, val propiedades: Map<String, String> = emptyMap()) {
    class PantallaVista(pantalla: String) : Evento("pantalla_vista", mapOf("pantalla" to pantalla))
    class FuncionUsada(funcion: String) : Evento("funcion_usada", mapOf("funcion" to funcion))
    class ImportacionTerminada(filas: Int, errores: Int) : Evento("importacion_terminada", mapOf("filas" to "$filas", "errores" to "$errores"))
    class SincronizacionTerminada(enviadas: Int, pendientes: Int) :
        Evento("sincronizacion_terminada", mapOf("enviadas" to "$enviadas", "pendientes" to "$pendientes"))
    class ErrorMostrado(tipo: String) : Evento("error_mostrado", mapOf("tipo" to tipo))
}

fun interface Rastreador {
    fun registrar(evento: Evento)
}

class RastreadorCompuesto(private val rastreadores: List<Rastreador>) : Rastreador {
    override fun registrar(evento: Evento) = rastreadores.forEach { runCatching { it.registrar(evento) } }
}

class RastreadorConConsentimiento(private val ajustes: AlmacenClaveValor, private val destino: Rastreador) : Rastreador {
    var consentimiento: Boolean
        get() = ajustes.booleano(CLAVE)
        set(valor) = ajustes.guardarBooleano(CLAVE, valor)

    override fun registrar(evento: Evento) {
        if (consentimiento) destino.registrar(evento)
    }

    private companion object {
        const val CLAVE = "analitica.consentimiento"
    }
}

object RastreadorRegistro : Rastreador {
    override fun registrar(evento: Evento) = Registro.i("analitica") {
        evento.nombre + evento.propiedades.entries.joinToString(prefix = " ", separator = " ") { "${it.key}=${it.value}" }
    }
}
