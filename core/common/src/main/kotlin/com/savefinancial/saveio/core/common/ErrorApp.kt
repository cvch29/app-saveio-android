package com.savefinancial.saveio.core.common

import java.io.IOException

sealed class ErrorApp(val mensaje: String, open val causa: Throwable? = null) {
    data class SinConexion(override val causa: Throwable? = null) :
        ErrorApp("No hay conexión a internet. Revisa tu red e inténtalo de nuevo.", causa)

    data class SinPermiso(override val causa: Throwable? = null) :
        ErrorApp("No tienes permiso para realizar esta acción.", causa)

    data class NoEncontrado(val recurso: String) : ErrorApp("No se encontró $recurso.")

    data class Validacion(val campo: String, val detalle: String) : ErrorApp(detalle)

    data class Bloqueado(val segundosRestantes: Long) :
        ErrorApp("Demasiados intentos. Espera $segundosRestantes s e inténtalo de nuevo.")

    data class Desconocido(override val causa: Throwable? = null) :
        ErrorApp(causa?.message?.lineSequence()?.firstOrNull { it.isNotBlank() } ?: "Ocurrió un error", causa)

    val esReintentable: Boolean get() = this is SinConexion

    companion object {
        private val SIN_CONEXION = listOf("unable to resolve host", "timeout", "timed out", "failed to connect", "connection reset")
        private val SIN_PERMISO = listOf("permission denied", "row-level security", "42501", "jwt expired", "not authorized")

        fun desde(e: Throwable): ErrorApp {
            val texto = generateSequence(e) { it.cause }.take(5).joinToString(" ") { it.message.orEmpty() }.lowercase()
            return when {
                e is IOException || SIN_CONEXION.any { it in texto } -> SinConexion(e)
                SIN_PERMISO.any { it in texto } -> SinPermiso(e)
                else -> Desconocido(e)
            }
        }
    }
}
