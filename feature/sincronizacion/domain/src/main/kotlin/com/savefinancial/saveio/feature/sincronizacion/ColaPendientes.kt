package com.savefinancial.saveio.feature.sincronizacion

import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.ErrorApp
import com.savefinancial.saveio.core.common.ListaPersistente
import com.savefinancial.saveio.core.common.Reloj
import com.savefinancial.saveio.core.common.resultadoDeSuspendible
import com.savefinancial.saveio.core.network.PoliticaReintento
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.util.UUID

enum class TipoOperacion { GASTO, INGRESO }

@Serializable
data class OperacionPendiente(
    val id: String,
    val tipo: TipoOperacion,
    val carteraId: String,
    val descripcion: String,
    val monto: Double,
    val categoria: String?,
    val fecha: String?,
    val creadaMs: Long,
    val intentos: Int = 0,
    val proximoIntentoMs: Long = 0,
    val ultimoError: String? = null,
    val fallida: Boolean = false,
)

data class ResumenSincronizacion(val enviadas: Int, val pendientes: Int, val fallidas: Int, val sinConexion: Boolean)

class ColaPendientes(
    private val almacen: AlmacenClaveValor,
    private val reloj: Reloj,
    private val politica: PoliticaReintento = PoliticaReintento(maxIntentos = 8, esperaBaseMs = 30_000, esperaMaximaMs = 3_600_000, jitter = 0.0),
    private val nuevoId: () -> String = { UUID.randomUUID().toString() },
) {
    private val lista = ListaPersistente(almacen, "cola_pendientes", OperacionPendiente.serializer())
    private val mutex = Mutex()

    fun todas(): List<OperacionPendiente> = lista.leer().sortedBy { it.creadaMs }
    fun pendientes(): List<OperacionPendiente> = todas().filterNot { it.fallida }
    fun fallidas(): List<OperacionPendiente> = todas().filter { it.fallida }

    fun encolar(tipo: TipoOperacion, carteraId: String, descripcion: String, monto: Double, categoria: String?, fecha: String?): OperacionPendiente {
        val op = OperacionPendiente(nuevoId(), tipo, carteraId, descripcion, monto, categoria, fecha, reloj.ahora().toEpochMilli())
        lista.actualizar { it + op }
        return op
    }

    fun descartar(id: String) {
        lista.actualizar { l -> l.filterNot { it.id == id } }
    }

    fun reintentarAhora(id: String) {
        lista.actualizar { l -> l.map { if (it.id == id) it.copy(intentos = 0, proximoIntentoMs = 0, fallida = false) else it } }
    }

    suspend fun procesar(enviar: suspend (OperacionPendiente) -> Unit): ResumenSincronizacion = mutex.withLock {
        var enviadas = 0
        var sinConexion = false
        if ((almacen.numero(PAUSA) ?: 0) > reloj.ahora().toEpochMilli()) {
            return@withLock ResumenSincronizacion(0, pendientes().size, fallidas().size, true)
        }
        for (op in pendientes()) {
            val ahora = reloj.ahora().toEpochMilli()
            if (op.proximoIntentoMs > ahora) continue
            val error = resultadoDeSuspendible { enviar(op) }.errorOrNull()
            if (error == null) {
                enviadas++
                descartar(op.id)
                continue
            }
            val intentos = op.intentos + 1
            val actualizada = op.copy(
                intentos = intentos,
                ultimoError = error.mensaje,
                fallida = !error.esReintentable || intentos >= politica.maxIntentos,
                proximoIntentoMs = ahora + politica.espera(intentos),
            )
            lista.actualizar { l -> l.map { if (it.id == op.id) actualizada else it } }
            if (error is ErrorApp.SinConexion) {
                sinConexion = true
                almacen.guardarNumero(PAUSA, actualizada.proximoIntentoMs)
                break
            }
        }
        if (!sinConexion) almacen.borrar(PAUSA)
        ResumenSincronizacion(enviadas, pendientes().size, fallidas().size, sinConexion)
    }

    fun reanudar() = almacen.borrar(PAUSA)

    private companion object {
        const val PAUSA = "cola_pendientes.pausa_hasta"
    }
}
