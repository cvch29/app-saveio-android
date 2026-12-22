package com.savefinancial.saveio.feature.importar

import com.savefinancial.saveio.core.datetime.Fechas
import com.savefinancial.saveio.core.money.LectorMontos
import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import java.text.Normalizer
import java.time.LocalDate

data class FilaImportada(val numero: Int, val movimiento: Movimiento)

data class ErrorFila(val numero: Int, val motivo: String)

data class PlanImportacion(val nuevas: List<FilaImportada>, val duplicadas: List<FilaImportada>, val errores: List<ErrorFila>) {
    val total: Int get() = nuevas.size + duplicadas.size + errores.size
}

sealed interface Lectura {
    data class Plan(val plan: PlanImportacion) : Lectura
    data class Invalido(val motivo: String) : Lectura
}

object Importador {
    const val MAXIMO_FILAS = 5_000
    const val DESCRIPCION_POR_DEFECTO = "Importado"
    private val DIACRITICOS = Regex("\\p{Mn}+")

    private enum class Columna(vararg val nombres: String) {
        FECHA("fecha", "date", "fecha de operacion", "fecha operacion", "dia"),
        DESCRIPCION("descripcion", "concepto", "detalle", "description", "glosa", "comercio"),
        MONTO("monto", "importe", "amount", "valor", "total"),
        CARGO("cargo", "debito", "egreso", "salida"),
        ABONO("abono", "credito", "deposito", "entrada"),
        TIPO("tipo", "type", "movimiento"),
        CATEGORIA("categoria", "category", "rubro"),
    }

    private val GASTO = setOf("gasto", "egreso", "cargo", "debito", "expense", "salida", "compra")
    private val INGRESO = setOf("ingreso", "abono", "credito", "income", "deposito", "entrada")

    fun normalizar(t: String): String = DIACRITICOS.replace(Normalizer.normalize(t.lowercase().trim(), Normalizer.Form.NFD), "").replace(Regex("\\s+"), " ")

    fun leer(texto: String, existentes: List<Movimiento>, hoy: LocalDate, categoriaPorDefecto: String = "Otros"): Lectura {
        val filas = LectorCsv.leer(texto)
        if (filas.isEmpty()) return Lectura.Invalido("El archivo está vacío.")
        val columnas = mapearColumnas(filas.first())
        if (Columna.FECHA !in columnas) return Lectura.Invalido("Falta la columna de fecha.")
        if (Columna.MONTO !in columnas && Columna.CARGO !in columnas && Columna.ABONO !in columnas) return Lectura.Invalido("Falta la columna de monto.")
        if (filas.size - 1 > MAXIMO_FILAS) return Lectura.Invalido("El archivo tiene más de $MAXIMO_FILAS filas. Divídelo en partes.")

        val vistos = existentes.map(::clave).toMutableSet()
        val nuevas = mutableListOf<FilaImportada>()
        val duplicadas = mutableListOf<FilaImportada>()
        val errores = mutableListOf<ErrorFila>()
        filas.drop(1).forEachIndexed { i, fila ->
            val numero = i + 2
            when (val r = convertir(fila, columnas, numero, hoy, categoriaPorDefecto)) {
                is ErrorFila -> errores += r
                is FilaImportada -> if (vistos.add(clave(r.movimiento))) nuevas += r else duplicadas += r
            }
        }
        return Lectura.Plan(PlanImportacion(nuevas, duplicadas, errores))
    }

    private fun mapearColumnas(encabezado: List<String>): Map<Columna, Int> {
        val mapa = mutableMapOf<Columna, Int>()
        encabezado.forEachIndexed { i, nombre ->
            val n = normalizar(nombre)
            Columna.entries.firstOrNull { col -> col !in mapa && n in col.nombres }?.let { mapa[it] = i }
        }
        return mapa
    }

    private fun convertir(fila: List<String>, cols: Map<Columna, Int>, numero: Int, hoy: LocalDate, categoriaPorDefecto: String): Any {
        fun valor(c: Columna) = cols[c]?.let { fila.getOrNull(it) }?.trim().orEmpty()
        val fecha = Fechas.fechaLocal(valor(Columna.FECHA)) ?: return ErrorFila(numero, "Fecha no válida: '${valor(Columna.FECHA)}'")
        if (fecha.isAfter(hoy.plusDays(1))) return ErrorFila(numero, "La fecha $fecha está en el futuro")
        val (monto, tipoPorSigno) = monto(valor(Columna.MONTO), valor(Columna.CARGO), valor(Columna.ABONO))
            ?: return ErrorFila(numero, "Monto no válido")
        if (monto <= 0.0) return ErrorFila(numero, "El monto debe ser mayor que cero")
        val tipoTexto = normalizar(valor(Columna.TIPO))
        val tipo = when {
            tipoTexto in GASTO -> TipoMovimiento.GASTO
            tipoTexto in INGRESO -> TipoMovimiento.INGRESO
            tipoTexto.isNotEmpty() -> return ErrorFila(numero, "Tipo desconocido: '${valor(Columna.TIPO)}'")
            else -> tipoPorSigno
        }
        val descripcion = valor(Columna.DESCRIPCION).replace(Regex("\\s+"), " ").take(120).ifEmpty { DESCRIPCION_POR_DEFECTO }
        val categoria = valor(Columna.CATEGORIA).ifEmpty { categoriaPorDefecto }
        return FilaImportada(numero, Movimiento("csv-$numero", tipo, descripcion, categoria, monto, fecha))
    }

    private fun monto(monto: String, cargo: String, abono: String): Pair<Double, TipoMovimiento>? {
        if (monto.isNotEmpty()) {
            val d = LectorMontos.leer(monto) ?: return null
            return d.abs().decimal.toDouble() to TipoMovimiento.GASTO
        }
        val c = cargo.takeIf { it.isNotEmpty() }?.let { LectorMontos.leer(it) ?: return null }
        val a = abono.takeIf { it.isNotEmpty() }?.let { LectorMontos.leer(it) ?: return null }
        return when {
            c != null && !c.esCero -> c.abs().decimal.toDouble() to TipoMovimiento.GASTO
            a != null && !a.esCero -> a.abs().decimal.toDouble() to TipoMovimiento.INGRESO
            c != null || a != null -> 0.0 to TipoMovimiento.GASTO
            else -> null
        }
    }

    private fun clave(m: Movimiento) = "${m.tipo}|${m.fecha}|${"%.2f".format(java.util.Locale.US, m.monto)}|${normalizar(m.descripcion)}"
}
