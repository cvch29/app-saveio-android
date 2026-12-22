package com.savefinancial.saveio.feature.ajustes

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.Resultado
import com.savefinancial.saveio.core.money.Moneda

data class Preferencias(
    val diaCorte: Int = 1,
    val moneda: Moneda = Moneda.PEN,
    val diasAviso: Int = 3,
    val minutosBloqueo: Int = 1,
) {
    companion object {
        val DIAS_AVISO = listOf(1, 3, 5, 7)
        val MINUTOS_BLOQUEO = listOf(0, 1, 5, 15)
    }
}

class RepositorioPreferencias(private val almacen: AlmacenClaveValor) {
    fun leer(): Preferencias {
        val defecto = Preferencias()
        return Preferencias(
            diaCorte = almacen.numero(CORTE)?.toInt()?.takeIf { it in 1..28 } ?: defecto.diaCorte,
            moneda = Moneda.desdeCodigo(almacen.texto(MONEDA)) ?: defecto.moneda,
            diasAviso = almacen.numero(AVISO)?.toInt()?.takeIf { it in Preferencias.DIAS_AVISO } ?: defecto.diasAviso,
            minutosBloqueo = almacen.numero(BLOQUEO)?.toInt()?.takeIf { it in Preferencias.MINUTOS_BLOQUEO } ?: defecto.minutosBloqueo,
        )
    }

    fun guardar(p: Preferencias): Resultado<Preferencias> {
        when {
            p.diaCorte !in 1..28 -> return invalido("diaCorte", "El día de corte debe estar entre 1 y 28.")
            p.diasAviso !in Preferencias.DIAS_AVISO -> return invalido("diasAviso", "Elige 1, 3, 5 o 7 días de aviso.")
            p.minutosBloqueo !in Preferencias.MINUTOS_BLOQUEO -> return invalido("minutosBloqueo", "Elige un tiempo de bloqueo de la lista.")
        }
        almacen.guardarNumero(CORTE, p.diaCorte.toLong())
        almacen.guardarTexto(MONEDA, p.moneda.codigo)
        almacen.guardarNumero(AVISO, p.diasAviso.toLong())
        almacen.guardarNumero(BLOQUEO, p.minutosBloqueo.toLong())
        return Resultado.Exito(p)
    }

    private fun invalido(campo: String, d: String) = Resultado.Fallo(ErrorApp.Validacion(campo, d))

    private companion object {
        const val CORTE = "ajustes.dia_corte"
        const val MONEDA = "ajustes.moneda"
        const val AVISO = "ajustes.dias_aviso"
        const val BLOQUEO = "ajustes.minutos_bloqueo"
    }
}
