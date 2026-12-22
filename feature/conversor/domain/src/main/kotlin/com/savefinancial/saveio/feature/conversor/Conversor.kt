package com.savefinancial.saveio.feature.conversor

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Reloj
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.money.Dinero
import com.savefinancial.saveio.core.money.Moneda
import java.math.BigDecimal
import java.math.MathContext
import java.time.Duration
import java.time.Instant

data class TasasDeCambio(val base: Moneda, val tasas: Map<Moneda, BigDecimal>, val actualizado: Instant?) {
    fun tasa(moneda: Moneda): BigDecimal? = if (moneda == base) BigDecimal.ONE else tasas[moneda]

    fun convertir(monto: Dinero, destino: Moneda): Resultado<Dinero> {
        if (monto.moneda == destino) return Resultado.Exito(monto)
        val origen = tasa(monto.moneda) ?: return falta(monto.moneda)
        val fin = tasa(destino) ?: return falta(destino)
        return Resultado.Exito(Dinero.de(monto.decimal.multiply(origen).divide(fin, MathContext.DECIMAL64), destino))
    }

    fun total(montos: List<Dinero>, destino: Moneda): Resultado<Dinero> {
        var acumulado = Dinero.cero(destino)
        for (m in montos) {
            when (val r = convertir(m, destino)) {
                is Resultado.Exito -> acumulado += r.valor
                is Resultado.Fallo -> return r
            }
        }
        return Resultado.Exito(acumulado)
    }

    fun desactualizado(ahora: Instant, maximo: Duration = Duration.ofDays(7)): Boolean =
        actualizado == null || Duration.between(actualizado, ahora) > maximo

    private fun falta(m: Moneda) = Resultado.Fallo(ErrorApp.Validacion("tasa", "Configura el tipo de cambio de ${m.codigo}."))
}

class RepositorioTasas(private val almacen: AlmacenClaveValor, private val reloj: Reloj, private val base: Moneda = Moneda.PEN) {
    fun leer(): TasasDeCambio {
        val tasas = Moneda.entries.filter { it != base }.mapNotNull { m ->
            almacen.texto(CLAVE + m.codigo)?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }?.let { m to it }
        }.toMap()
        return TasasDeCambio(base, tasas, almacen.numero(ACTUALIZADO)?.let(Instant::ofEpochMilli))
    }

    fun guardar(moneda: Moneda, texto: String): Resultado<TasasDeCambio> {
        if (moneda == base) return invalido("La moneda base siempre vale 1.")
        val valor = texto.trim().replace(',', '.').toBigDecimalOrNull()
        when {
            valor == null || valor.signum() <= 0 -> return invalido("Ingresa un tipo de cambio mayor que cero.")
            valor > MAXIMO -> return invalido("El tipo de cambio es demasiado alto.")
            valor.stripTrailingZeros().scale() > 4 -> return invalido("Usa como máximo 4 decimales.")
        }
        almacen.guardarTexto(CLAVE + moneda.codigo, valor.stripTrailingZeros().toPlainString())
        almacen.guardarNumero(ACTUALIZADO, reloj.ahora().toEpochMilli())
        return Resultado.Exito(leer())
    }

    private fun invalido(d: String) = Resultado.Fallo(ErrorApp.Validacion("tasa", d))

    private companion object {
        const val CLAVE = "tasa."
        const val ACTUALIZADO = "tasa.actualizado"
        val MAXIMO = BigDecimal(10_000)
    }
}
