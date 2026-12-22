package com.savefinancial.saveio.ui.components

/** Traduce los errores de Supabase Auth / red a mensajes comprensibles. */
fun friendlyError(e: Throwable): String {
    val raw = buildString {
        append(e.message.orEmpty())
        (e as? io.github.jan.supabase.auth.exception.AuthRestException)?.let { append(" "); append(it.error) }
    }.lowercase()
    return when {
        "invalid_credentials" in raw || "invalid login" in raw -> "Correo o contraseña incorrectos."
        "email_not_confirmed" in raw || "not confirmed" in raw -> "Confirma tu correo electrónico antes de iniciar sesión. Revisa tu bandeja de entrada."
        "user_already_exists" in raw || "already registered" in raw -> "Ya existe una cuenta con este correo."
        "weak_password" in raw -> "La contraseña es demasiado débil. Usa al menos 6 caracteres."
        "same_password" in raw -> "La nueva contraseña debe ser distinta a la actual."
        "rate_limit" in raw || "too many" in raw -> "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
        "validation_failed" in raw || "invalid format" in raw -> "El correo electrónico no es válido."
        e is java.io.IOException || "unable to resolve host" in raw || "timeout" in raw || "failed to connect" in raw ->
            "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
        else -> e.message?.lineSequence()?.firstOrNull { it.isNotBlank() } ?: "Ocurrió un error"
    }
}
