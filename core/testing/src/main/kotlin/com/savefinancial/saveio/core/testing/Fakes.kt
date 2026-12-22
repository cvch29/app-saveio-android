package com.savefinancial.saveio.core.testing

import com.savefinancial.saveio.core.common.Reloj
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class RelojFijo(private var instante: Instant, private val zona: ZoneId = ZoneOffset.UTC) : Reloj {
    override fun ahora(): Instant = instante
    override fun zona(): ZoneId = zona

    fun avanzar(duracion: Duration) { instante = instante.plus(duracion) }

    companion object {
        fun en(fecha: LocalDate, hora: Int = 12, zona: ZoneId = ZoneOffset.UTC) =
            RelojFijo(fecha.atTime(hora, 0).atZone(zona).toInstant(), zona)
    }
}

class EsperaRegistrada {
    val esperas = mutableListOf<Long>()
    val dormir: suspend (Long) -> Unit = { esperas += it }
}
