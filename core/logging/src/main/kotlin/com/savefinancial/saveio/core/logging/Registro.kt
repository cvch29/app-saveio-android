package com.savefinancial.saveio.core.logging

enum class Nivel { DEBUG, INFO, ADVERTENCIA, ERROR }

fun interface Destino {
    fun escribir(nivel: Nivel, etiqueta: String, mensaje: String, error: Throwable?)
}

object Redactor {
    private val REGLAS = listOf(
        Regex("""eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""") to "[token]",
        Regex("""(?i)(bearer|apikey|api_key|password|contraseña|token)(["'\s:=]+)[^\s"',;&]+""") to "$1$2[oculto]",
        Regex("""\b(?:\d[ -]?){13,19}\b""") to "[tarjeta]",
        Regex("""([A-Za-z0-9._%+-])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\.[A-Za-z]{2,})""") to "$1***@$2",
    )

    fun redactar(texto: String): String = REGLAS.fold(texto) { acc, (re, reemplazo) -> re.replace(acc, reemplazo) }
}

object Registro {
    @Volatile var nivelMinimo: Nivel = Nivel.INFO
    private val destinos = java.util.concurrent.CopyOnWriteArrayList<Destino>()

    fun agregar(destino: Destino) { destinos += destino }
    fun limpiar() { destinos.clear() }

    fun d(etiqueta: String, mensaje: () -> String) = log(Nivel.DEBUG, etiqueta, null, mensaje)
    fun i(etiqueta: String, mensaje: () -> String) = log(Nivel.INFO, etiqueta, null, mensaje)
    fun w(etiqueta: String, error: Throwable? = null, mensaje: () -> String) = log(Nivel.ADVERTENCIA, etiqueta, error, mensaje)
    fun e(etiqueta: String, error: Throwable? = null, mensaje: () -> String) = log(Nivel.ERROR, etiqueta, error, mensaje)

    private fun log(nivel: Nivel, etiqueta: String, error: Throwable?, mensaje: () -> String) {
        if (nivel < nivelMinimo || destinos.isEmpty()) return
        val texto = Redactor.redactar(mensaje())
        destinos.forEach { runCatching { it.escribir(nivel, etiqueta, texto, error) } }
    }
}
