package com.savefinancial.saveio.feature.vencimientos

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.ListaPersistente
import com.savefinancial.saveio.core.common.Reloj
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.common.flatMap
import com.savefinancial.saveio.core.common.map
import com.savefinancial.saveio.core.validation.Validaciones
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class Frecuencia(val etiqueta: String) { UNICO("Una vez"), MENSUAL("Cada mes"), ANUAL("Cada año") }

enum class Estado(val etiqueta: String) { VENCIDO("Vencido"), PROXIMO("Vence pronto"), PENDIENTE("Pendiente"), PAGADO("Pagado") }

@Serializable
data class Vencimiento(
    val id: String,
    val nombre: String,
    val monto: Double,
    val frecuencia: Frecuencia,
    val fechaInicial: String,
    val ultimoPagado: String? = null,
) {
    val inicio: LocalDate get() = LocalDate.parse(fechaInicial)
    private val pagado: LocalDate? get() = ultimoPagado?.let(LocalDate::parse)

    fun fechaDelCiclo(n: Long): LocalDate = when (frecuencia) {
        Frecuencia.UNICO -> inicio
        Frecuencia.MENSUAL -> YearMonth.from(inicio).plusMonths(n).let { it.atDay(minOf(inicio.dayOfMonth, it.lengthOfMonth())) }
        Frecuencia.ANUAL -> YearMonth.from(inicio).plusYears(n).let { it.atDay(minOf(inicio.dayOfMonth, it.lengthOfMonth())) }
    }

    fun proximaFecha(): LocalDate? {
        val ultimo = pagado ?: return inicio
        if (frecuencia == Frecuencia.UNICO) return null
        val paso = if (frecuencia == Frecuencia.MENSUAL) ChronoUnit.MONTHS else ChronoUnit.YEARS
        var n = paso.between(YearMonth.from(inicio), YearMonth.from(ultimo)).coerceAtLeast(0)
        while (!fechaDelCiclo(n).isAfter(ultimo)) n++
        return fechaDelCiclo(n)
    }
}

data class EstadoVencimiento(val vencimiento: Vencimiento, val fecha: LocalDate?, val estado: Estado, val diasRestantes: Long?)

object Evaluador {
    fun evaluar(v: Vencimiento, hoy: LocalDate, diasAviso: Int): EstadoVencimiento {
        val fecha = v.proximaFecha() ?: return EstadoVencimiento(v, null, Estado.PAGADO, null)
        val dias = ChronoUnit.DAYS.between(hoy, fecha)
        val estado = when {
            dias < 0 -> Estado.VENCIDO
            dias <= diasAviso -> Estado.PROXIMO
            else -> Estado.PENDIENTE
        }
        return EstadoVencimiento(v, fecha, estado, dias)
    }
}

class RepositorioVencimientos(
    almacen: AlmacenClaveValor,
    private val reloj: Reloj,
    private val nuevoId: () -> String = { UUID.randomUUID().toString() },
) {
    private val lista = ListaPersistente(almacen, "vencimientos", Vencimiento.serializer())

    fun todos(): List<Vencimiento> = lista.leer()

    fun estados(diasAviso: Int): List<EstadoVencimiento> {
        val hoy = reloj.hoy()
        return todos().map { Evaluador.evaluar(it, hoy, diasAviso) }
            .sortedWith(compareBy<EstadoVencimiento> { it.estado.ordinal }.thenBy { it.fecha ?: LocalDate.MAX })
    }

    fun porAtender(diasAviso: Int): List<EstadoVencimiento> = estados(diasAviso).filter { it.estado == Estado.VENCIDO || it.estado == Estado.PROXIMO }

    fun agregar(nombre: String, monto: Double?, frecuencia: Frecuencia, fecha: LocalDate): Resultado<Vencimiento> =
        Validaciones.nombre(nombre).flatMap { n ->
            Validaciones.monto(monto).map { m -> Vencimiento(nuevoId(), n, m, frecuencia, fecha.toString()) }
        }.also { r -> r.valorOrNull()?.let { v -> lista.actualizar { it + v } } }

    fun marcarPagado(id: String): Resultado<Vencimiento> {
        val actual = todos().find { it.id == id } ?: return Resultado.Fallo(ErrorApp.NoEncontrado("el pago"))
        val fecha = actual.proximaFecha() ?: return Resultado.Exito(actual)
        val pagado = actual.copy(ultimoPagado = fecha.toString())
        lista.actualizar { l -> l.map { if (it.id == id) pagado else it } }
        return Resultado.Exito(pagado)
    }

    fun eliminar(id: String) {
        lista.actualizar { l -> l.filterNot { it.id == id } }
    }
}
