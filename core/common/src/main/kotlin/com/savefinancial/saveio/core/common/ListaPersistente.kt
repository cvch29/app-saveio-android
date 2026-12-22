package com.savefinancial.saveio.core.common

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class ListaPersistente<T>(
    private val almacen: AlmacenClaveValor,
    private val clave: String,
    serializador: KSerializer<T>,
) {
    private val lista = ListSerializer(serializador)

    @Synchronized fun leer(): List<T> {
        val texto = almacen.texto(clave) ?: return emptyList()
        return try {
            JSON.decodeFromString(lista, texto)
        } catch (_: SerializationException) {
            respaldar(texto)
        } catch (_: IllegalArgumentException) {
            respaldar(texto)
        }
    }

    @Synchronized fun escribir(valores: List<T>) {
        if (valores.isEmpty()) almacen.borrar(clave) else almacen.guardarTexto(clave, JSON.encodeToString(lista, valores))
    }

    @Synchronized fun actualizar(cambio: (List<T>) -> List<T>): List<T> = cambio(leer()).also(::escribir)

    private fun respaldar(texto: String): List<T> {
        almacen.guardarTexto("$clave.respaldo", texto)
        almacen.borrar(clave)
        return emptyList()
    }

    companion object {
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
