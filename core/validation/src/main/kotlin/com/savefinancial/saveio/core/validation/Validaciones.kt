package com.savefinancial.saveio.core.validation

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Resultado

enum class Fortaleza { DEBIL, MEDIA, FUERTE }

data class EvaluacionPassword(val fortaleza: Fortaleza, val sugerencias: List<String>)

object Validaciones {
    const val MONTO_MAXIMO = 10_000_000.0
    private val EMAIL = Regex("""^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$""")
    private val CONTROL = Regex("""\p{Cntrl}""")
    private val COMUNES = setOf("password", "contraseña", "12345678", "123456789", "qwerty123", "saveio123", "11111111")

    fun email(valor: String): Resultado<String> {
        val e = valor.trim().lowercase()
        return when {
            e.isEmpty() -> fallo("email", "Ingresa tu correo electrónico.")
            e.length > 254 || ".." in e || !EMAIL.matches(e) -> fallo("email", "El correo electrónico no es válido.")
            else -> Resultado.Exito(e)
        }
    }

    fun monto(valor: Double?): Resultado<Double> = when {
        valor == null || valor.isNaN() -> fallo("monto", "Ingresa un monto.")
        valor <= 0 -> fallo("monto", "El monto debe ser mayor que cero.")
        valor > MONTO_MAXIMO -> fallo("monto", "El monto es demasiado alto.")
        Math.round(valor * 100) / 100.0 != valor -> fallo("monto", "Usa como máximo dos decimales.")
        else -> Resultado.Exito(valor)
    }

    fun nombre(valor: String, campo: String = "nombre", maximo: Int = 40): Resultado<String> {
        val n = valor.trim().replace(Regex("\\s+"), " ")
        return when {
            n.isEmpty() -> fallo(campo, "Ingresa un nombre.")
            n.length > maximo -> fallo(campo, "Usa como máximo $maximo caracteres.")
            CONTROL.containsMatchIn(n) -> fallo(campo, "El nombre tiene caracteres no permitidos.")
            else -> Resultado.Exito(n)
        }
    }

    fun diaDelMes(valor: Int, maximo: Int = 31): Resultado<Int> =
        if (valor in 1..maximo) Resultado.Exito(valor) else fallo("dia", "Elige un día entre 1 y $maximo.")

    fun password(valor: String): EvaluacionPassword {
        val sugerencias = buildList {
            if (valor.length < 8) add("Usa al menos 8 caracteres.")
            if (!valor.any { it.isUpperCase() } || !valor.any { it.isLowerCase() }) add("Combina mayúsculas y minúsculas.")
            if (!valor.any { it.isDigit() }) add("Agrega un número.")
            if (valor.all { it.isLetterOrDigit() }) add("Agrega un símbolo.")
            if (valor.lowercase() in COMUNES) add("Evita contraseñas comunes.")
        }
        val fortaleza = when {
            valor.length < 6 || valor.lowercase() in COMUNES || sugerencias.size >= 3 -> Fortaleza.DEBIL
            sugerencias.isEmpty() && valor.length >= 10 -> Fortaleza.FUERTE
            else -> Fortaleza.MEDIA
        }
        return EvaluacionPassword(fortaleza, sugerencias)
    }

    private fun fallo(campo: String, detalle: String) = Resultado.Fallo(ErrorApp.Validacion(campo, detalle))
}
