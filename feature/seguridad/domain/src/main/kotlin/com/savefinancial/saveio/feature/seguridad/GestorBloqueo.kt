package com.savefinancial.saveio.feature.seguridad

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Reloj
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.security.HashPin
import java.time.Duration
import java.time.Instant

class GestorBloqueo(
    private val almacen: AlmacenClaveValor,
    private val reloj: Reloj,
    private val hasher: HashPin = HashPin(),
) {
    val activo: Boolean get() = almacen.texto(HASH) != null

    fun validarNuevo(pin: String, confirmacion: String): Resultado<Unit> = when {
        !pin.all(Char::isDigit) || pin.length !in 4..6 -> invalido("El PIN debe tener entre 4 y 6 números.")
        esTrivial(pin) -> invalido("Ese PIN es fácil de adivinar. Elige otro.")
        pin != confirmacion -> invalido("Los PIN no coinciden.")
        else -> Resultado.Exito(Unit)
    }

    fun configurar(pin: String, confirmacion: String): Resultado<Unit> {
        val r = validarNuevo(pin, confirmacion)
        if (r is Resultado.Exito) {
            almacen.guardarTexto(HASH, hasher.hash(pin.toCharArray()))
            reiniciarIntentos()
        }
        return r
    }

    fun segundosDeEspera(): Long {
        val hasta = almacen.numero(BLOQUEADO_HASTA)?.let(Instant::ofEpochMilli) ?: return 0
        val restante = Duration.between(reloj.ahora(), hasta)
        return if (restante.isNegative || restante.isZero) 0 else (restante.toMillis() + 999) / 1000
    }

    fun verificar(pin: String): Resultado<Unit> {
        val guardado = almacen.texto(HASH) ?: return Resultado.Exito(Unit)
        segundosDeEspera().takeIf { it > 0 }?.let { return Resultado.Fallo(ErrorApp.Bloqueado(it)) }
        if (hasher.verificar(pin.toCharArray(), guardado)) {
            if (hasher.necesitaActualizar(guardado)) almacen.guardarTexto(HASH, hasher.hash(pin.toCharArray()))
            reiniciarIntentos()
            return Resultado.Exito(Unit)
        }
        val fallos = (almacen.numero(FALLOS) ?: 0) + 1
        almacen.guardarNumero(FALLOS, fallos)
        if (fallos >= INTENTOS_LIBRES) {
            val espera = ESPERA_INICIAL.multipliedBy(1L shl (fallos - INTENTOS_LIBRES).toInt().coerceAtMost(10)).coerceAtMost(ESPERA_MAXIMA)
            almacen.guardarNumero(BLOQUEADO_HASTA, reloj.ahora().plus(espera).toEpochMilli())
            return Resultado.Fallo(ErrorApp.Bloqueado(espera.seconds))
        }
        val quedan = INTENTOS_LIBRES - fallos
        return invalido(if (quedan == 1L) "PIN incorrecto. Te queda 1 intento." else "PIN incorrecto. Te quedan $quedan intentos.")
    }

    fun desactivar(pin: String): Resultado<Unit> {
        val r = verificar(pin)
        if (r is Resultado.Exito) {
            almacen.borrar(HASH)
            reiniciarIntentos()
        }
        return r
    }

    fun olvidar() {
        almacen.borrar(HASH)
        reiniciarIntentos()
    }

    fun debeBloquear(ultimaSalida: Instant?, minutos: Int): Boolean {
        if (!activo) return false
        val salida = ultimaSalida ?: return true
        return Duration.between(salida, reloj.ahora()) >= Duration.ofMinutes(minutos.toLong())
    }

    private fun reiniciarIntentos() {
        almacen.borrar(FALLOS)
        almacen.borrar(BLOQUEADO_HASTA)
    }

    private fun invalido(detalle: String) = Resultado.Fallo(ErrorApp.Validacion("pin", detalle))

    companion object {
        const val INTENTOS_LIBRES = 5L
        val ESPERA_INICIAL: Duration = Duration.ofSeconds(30)
        val ESPERA_MAXIMA: Duration = Duration.ofMinutes(15)
        private const val HASH = "bloqueo.hash"
        private const val FALLOS = "bloqueo.fallos"
        private const val BLOQUEADO_HASTA = "bloqueo.hasta"
        private val COMUNES = setOf("1212", "2580", "6969", "1004", "2000", "4321", "123123", "112233", "121212", "696969")

        fun esTrivial(pin: String): Boolean {
            if (pin in COMUNES || pin.toSet().size == 1) return true
            val pasos = pin.zipWithNext { a, b -> b - a }.toSet()
            return pasos == setOf(1) || pasos == setOf(-1)
        }
    }
}
