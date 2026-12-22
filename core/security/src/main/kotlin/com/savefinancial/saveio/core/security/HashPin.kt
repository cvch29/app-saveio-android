package com.savefinancial.saveio.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class HashPin(private val iteraciones: Int = 60_000, private val aleatorio: SecureRandom = SecureRandom()) {
    init {
        require(iteraciones >= 10_000) { "Se necesitan al menos 10000 iteraciones" }
    }

    fun hash(secreto: CharArray): String {
        val sal = ByteArray(16).also(aleatorio::nextBytes)
        return formato(iteraciones, sal, derivar(secreto, sal, iteraciones))
    }

    fun verificar(secreto: CharArray, guardado: String): Boolean {
        val partes = guardado.split('$')
        if (partes.size != 4 || partes[0] != ALGORITMO) return false
        val iter = partes[1].toIntOrNull()?.takeIf { it >= 10_000 } ?: return false
        val sal = decodificar(partes[2]) ?: return false
        val esperado = decodificar(partes[3]) ?: return false
        return MessageDigest.isEqual(esperado, derivar(secreto, sal, iter))
    }

    fun necesitaActualizar(guardado: String): Boolean = guardado.split('$').getOrNull(1)?.toIntOrNull() != iteraciones

    private fun derivar(secreto: CharArray, sal: ByteArray, iter: Int): ByteArray {
        val spec = PBEKeySpec(secreto, sal, iter, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun formato(iter: Int, sal: ByteArray, hash: ByteArray) =
        listOf(ALGORITMO, iter.toString(), B64.encodeToString(sal), B64.encodeToString(hash)).joinToString("$")

    private fun decodificar(texto: String): ByteArray? = runCatching { Base64.getDecoder().decode(texto) }.getOrNull()

    private companion object {
        const val ALGORITMO = "pbkdf2-sha256"
        val B64: Base64.Encoder = Base64.getEncoder()
    }
}
