package com.savefinancial.saveio.core.network

import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Reloj
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.common.resultadoDeSuspendible
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import kotlin.random.Random

data class PoliticaReintento(
    val maxIntentos: Int = 3,
    val esperaBaseMs: Long = 500,
    val esperaMaximaMs: Long = 8_000,
    val jitter: Double = 0.2,
) {
    init {
        require(maxIntentos >= 1) { "maxIntentos debe ser al menos 1" }
        require(esperaBaseMs >= 0 && esperaMaximaMs >= esperaBaseMs) { "Esperas inválidas" }
        require(jitter in 0.0..1.0) { "jitter debe estar entre 0 y 1" }
    }

    fun espera(intento: Int, aleatorio: Random = Random.Default): Long {
        val exponencial = esperaBaseMs * (1L shl (intento - 1).coerceIn(0, 20))
        val tope = exponencial.coerceAtMost(esperaMaximaMs)
        val variacion = (tope * jitter * (aleatorio.nextDouble() * 2 - 1)).toLong()
        return (tope + variacion).coerceIn(0, esperaMaximaMs)
    }
}

suspend fun <T> conReintentos(
    politica: PoliticaReintento = PoliticaReintento(),
    aleatorio: Random = Random.Default,
    dormir: suspend (Long) -> Unit = { delay(it) },
    clasificar: (Throwable) -> ErrorApp = ErrorApp::desde,
    bloque: suspend (intento: Int) -> T,
): Resultado<T> {
    var intento = 1
    while (true) {
        val resultado = resultadoDeSuspendible(clasificar) { bloque(intento) }
        val error = resultado.errorOrNull()
        if (error == null || !error.esReintentable || intento >= politica.maxIntentos) return resultado
        dormir(politica.espera(intento, aleatorio))
        intento++
    }
}

class Disyuntor(
    private val reloj: Reloj,
    private val umbralFallos: Int = 3,
    private val enfriamiento: Duration = Duration.ofSeconds(30),
) {
    enum class Estado { CERRADO, ABIERTO, SEMIABIERTO }

    private var fallos = 0
    private var abiertoDesde: Instant? = null

    @get:Synchronized val estado: Estado get() {
        val desde = abiertoDesde ?: return Estado.CERRADO
        return if (Duration.between(desde, reloj.ahora()) >= enfriamiento) Estado.SEMIABIERTO else Estado.ABIERTO
    }

    @Synchronized fun permite(): Boolean = estado != Estado.ABIERTO

    @Synchronized fun registrarExito() { fallos = 0; abiertoDesde = null }

    @Synchronized fun registrarFallo() {
        fallos++
        if (estado == Estado.SEMIABIERTO || fallos >= umbralFallos) abiertoDesde = reloj.ahora()
    }
}
