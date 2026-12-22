package com.savefinancial.saveio.feature.importar

object LectorCsv {
    private val CANDIDATOS = listOf(',', ';', '\t', '|')

    fun detectarSeparador(texto: String): Char {
        val primera = texto.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        return CANDIDATOS.maxByOrNull { sep -> contarFueraDeComillas(primera, sep) }?.takeIf { contarFueraDeComillas(primera, it) > 0 } ?: ','
    }

    fun leer(texto: String, separador: Char = detectarSeparador(texto)): List<List<String>> {
        val filas = mutableListOf<List<String>>()
        var fila = mutableListOf<String>()
        val campo = StringBuilder()
        var enComillas = false
        var i = 0
        val t = texto.removePrefix("\uFEFF")
        fun cerrarCampo() { fila += campo.toString().trim(); campo.clear() }
        fun cerrarFila() {
            cerrarCampo()
            if (fila.any { it.isNotEmpty() }) filas += fila
            fila = mutableListOf()
        }
        while (i < t.length) {
            val c = t[i]
            when {
                enComillas && c == '"' && t.getOrNull(i + 1) == '"' -> { campo.append('"'); i++ }
                c == '"' && (enComillas || campo.isBlank()) -> { enComillas = !enComillas; if (enComillas) campo.clear() }
                enComillas -> campo.append(c)
                c == separador -> cerrarCampo()
                c == '\r' && t.getOrNull(i + 1) == '\n' -> { cerrarFila(); i++ }
                c == '\n' || c == '\r' -> cerrarFila()
                else -> campo.append(c)
            }
            i++
        }
        if (campo.isNotEmpty() || fila.isNotEmpty()) cerrarFila()
        return filas
    }

    private fun contarFueraDeComillas(linea: String, sep: Char): Int {
        var dentro = false
        return linea.count { c -> if (c == '"') dentro = !dentro; c == sep && !dentro }
    }
}
