package com.savefinancial.saveio.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface Reloj {
    fun ahora(): Instant
    fun zona(): ZoneId
    fun hoy(): LocalDate = ahora().atZone(zona()).toLocalDate()
}

object RelojSistema : Reloj {
    override fun ahora(): Instant = Instant.now()
    override fun zona(): ZoneId = ZoneId.systemDefault()
}
