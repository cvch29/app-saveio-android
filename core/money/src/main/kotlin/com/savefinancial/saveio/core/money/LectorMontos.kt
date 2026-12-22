package com.savefinancial.saveio.core.money

import java.math.BigDecimal

object LectorMontos {
    private val SIMBOLOS = Regex("""(?i)s/\.?|us\$|\$|€|pen|usd|eur""")
    private val VALIDO = Regex("""^[0-9.,]+$""")

    fun leer(texto: String?, moneda: Moneda = Moneda.PEN): Dinero? {
        var t = texto?.trim()?.replace('\u00A0', ' ') ?: return null
        if (t.isEmpty()) return null
        val negativo = t.startsWith("-") || t.endsWith("-") || (t.startsWith("(") && t.endsWith(")"))
        t = t.removePrefix("-").removeSuffix("-").removePrefix("(").removeSuffix(")")
        t = t.replace(SIMBOLOS, "").replace(" ", "").replace("'", "")
        if (t.startsWith("-")) return null
        if (!VALIDO.matches(t)) return null
        val normal = normalizar(t) ?: return null
        val valor = runCatching { BigDecimal(normal) }.getOrNull() ?: return null
        if (valor.scale() > 2 && valor.stripTrailingZeros().scale() > 2) return null
        return Dinero.de(if (negativo) valor.negate() else valor, moneda)
    }

    private fun normalizar(t: String): String? {
        val ultimoPunto = t.lastIndexOf('.')
        val ultimaComa = t.lastIndexOf(',')
        val decimal = when {
            ultimoPunto >= 0 && ultimaComa >= 0 -> if (ultimoPunto > ultimaComa) '.' else ','
            ultimaComa >= 0 -> if (esMiles(t, ',')) null else ','
            ultimoPunto >= 0 -> if (esMiles(t, '.')) null else '.'
            else -> null
        }
        val miles = when (decimal) { '.' -> ','; ',' -> '.'; else -> if (ultimaComa >= 0) ',' else '.' }
        val partes = t.split(miles)
        if (partes.size > 1 && (partes.first().isEmpty() || partes.first().length > 3 || partes.drop(1).any { p -> p.substringBefore(decimal ?: ' ').length != 3 })) return null
        val sinMiles = t.replace(miles.toString(), "")
        if (decimal != null && sinMiles.count { it == decimal } > 1) return null
        return if (decimal == null) sinMiles else sinMiles.replace(decimal, '.')
    }

    private fun esMiles(t: String, sep: Char): Boolean {
        val partes = t.split(sep)
        return partes.size > 2 || (partes.size == 2 && partes[1].length == 3 && partes[0].isNotEmpty() && partes[0] != "0")
    }
}
