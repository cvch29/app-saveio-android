package com.savefinancial.saveio.core.common

import kotlin.coroutines.cancellation.CancellationException

sealed interface Resultado<out T> {
    data class Exito<out T>(val valor: T) : Resultado<T>
    data class Fallo(val error: ErrorApp) : Resultado<Nothing>

    val esExito: Boolean get() = this is Exito

    fun valorOrNull(): T? = (this as? Exito)?.valor
    fun errorOrNull(): ErrorApp? = (this as? Fallo)?.error
}

fun <T, R> Resultado<T>.map(transformar: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transformar(valor))
    is Resultado.Fallo -> this
}

fun <T, R> Resultado<T>.flatMap(transformar: (T) -> Resultado<R>): Resultado<R> = when (this) {
    is Resultado.Exito -> transformar(valor)
    is Resultado.Fallo -> this
}

fun <T> Resultado<T>.getOrElse(alternativa: (ErrorApp) -> T): T = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Fallo -> alternativa(error)
}

fun <T> Resultado<T>.onExito(accion: (T) -> Unit): Resultado<T> = also { if (it is Resultado.Exito) accion(it.valor) }

fun <T> Resultado<T>.onFallo(accion: (ErrorApp) -> Unit): Resultado<T> = also { if (it is Resultado.Fallo) accion(it.error) }

fun <T> resultadoDe(clasificar: (Throwable) -> ErrorApp = ErrorApp::desde, bloque: () -> T): Resultado<T> = try {
    Resultado.Exito(bloque())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Resultado.Fallo(clasificar(e))
}

suspend fun <T> resultadoDeSuspendible(clasificar: (Throwable) -> ErrorApp = ErrorApp::desde, bloque: suspend () -> T): Resultado<T> = try {
    Resultado.Exito(bloque())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Resultado.Fallo(clasificar(e))
}
