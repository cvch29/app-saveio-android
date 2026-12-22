package com.savefinancial.saveio.core.datetime

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class Periodo(val inicio: LocalDate, val finExclusivo: LocalDate) {
    init {
        require(finExclusivo.isAfter(inicio)) { "El período debe terminar después de empezar" }
    }

    val dias: Int get() = ChronoUnit.DAYS.between(inicio, finExclusivo).toInt()
    val ultimoDia: LocalDate get() = finExclusivo.minusDays(1)

    operator fun contains(fecha: LocalDate) = !fecha.isBefore(inicio) && fecha.isBefore(finExclusivo)

    fun diasTranscurridos(hoy: LocalDate): Int = when {
        hoy.isBefore(inicio) -> 0
        !hoy.isBefore(finExclusivo) -> dias
        else -> ChronoUnit.DAYS.between(inicio, hoy).toInt() + 1
    }

    fun diasRestantes(hoy: LocalDate): Int = dias - diasTranscurridos(hoy)

    fun anterior(): Periodo = desplazar(-1)
    fun siguiente(): Periodo = desplazar(1)

    fun fechas(): Sequence<LocalDate> = generateSequence(inicio) { it.plusDays(1) }.takeWhile { it.isBefore(finExclusivo) }

    private fun desplazar(meses: Long): Periodo {
        val corte = inicio.dayOfMonth
        val nuevoInicio = inicioConCorte(YearMonth.from(inicio).plusMonths(meses), corte)
        return Periodo(nuevoInicio, inicioConCorte(YearMonth.from(nuevoInicio).plusMonths(1), corte))
    }

    companion object {
        fun mes(mes: YearMonth): Periodo = Periodo(mes.atDay(1), mes.plusMonths(1).atDay(1))

        fun semana(fecha: LocalDate, primerDia: DayOfWeek = DayOfWeek.MONDAY): Periodo {
            val inicio = fecha.with(TemporalAdjusters.previousOrSame(primerDia))
            return Periodo(inicio, inicio.plusWeeks(1))
        }

        fun queContiene(fecha: LocalDate, diaCorte: Int = 1): Periodo {
            require(diaCorte in 1..28) { "El día de corte debe estar entre 1 y 28" }
            val mes = YearMonth.from(fecha)
            val inicio = if (fecha.dayOfMonth >= diaCorte) mes.atDay(diaCorte) else mes.minusMonths(1).atDay(diaCorte)
            return Periodo(inicio, inicio.plusMonths(1))
        }

        private fun inicioConCorte(mes: YearMonth, corte: Int) = mes.atDay(minOf(corte, mes.lengthOfMonth()))
    }
}
