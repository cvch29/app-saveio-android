package com.savefinancial.saveio.ui.screens

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.ui.components.friendlyError
import kotlinx.coroutines.CancellationException

internal data class AvisoError(val titulo: String, val mensaje: String, val tag: String)

internal fun faltanCampos(email: String, password: String): Boolean = email.isBlank() || password.isEmpty()

internal fun avisoDeLogin(e: Throwable): AvisoError =
    if (ErrorApp.desde(e) is ErrorApp.SinConexion) AvisoError("Sin conexión", friendlyError(e), "error-conexion")
    else AvisoError("Error", friendlyError(e), "alert-message")

internal suspend fun conAviso(onError: (Throwable) -> Unit, accion: suspend () -> Unit) {
    try {
        accion()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onError(e)
    }
}
