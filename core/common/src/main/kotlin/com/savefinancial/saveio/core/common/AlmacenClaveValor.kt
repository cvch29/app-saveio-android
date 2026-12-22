package com.savefinancial.saveio.core.common

interface AlmacenClaveValor {
    fun texto(clave: String): String?
    fun guardarTexto(clave: String, valor: String)
    fun numero(clave: String): Long?
    fun guardarNumero(clave: String, valor: Long)
    fun borrar(clave: String)
    fun claves(): Set<String>

    fun booleano(clave: String, porDefecto: Boolean = false): Boolean = texto(clave)?.toBooleanStrictOrNull() ?: porDefecto
    fun guardarBooleano(clave: String, valor: Boolean) = guardarTexto(clave, valor.toString())
}

class AlmacenEnMemoria(inicial: Map<String, Any> = emptyMap()) : AlmacenClaveValor {
    private val datos = LinkedHashMap<String, Any>(inicial)

    @Synchronized override fun texto(clave: String): String? = datos[clave] as? String
    @Synchronized override fun guardarTexto(clave: String, valor: String) { datos[clave] = valor }
    @Synchronized override fun numero(clave: String): Long? = datos[clave] as? Long
    @Synchronized override fun guardarNumero(clave: String, valor: Long) { datos[clave] = valor }
    @Synchronized override fun borrar(clave: String) { datos.remove(clave) }
    @Synchronized override fun claves(): Set<String> = datos.keys.toSet()
}

class AlmacenConPrefijo(private val base: AlmacenClaveValor, prefijo: String) : AlmacenClaveValor {
    private val p = "$prefijo."

    override fun texto(clave: String) = base.texto(p + clave)
    override fun guardarTexto(clave: String, valor: String) = base.guardarTexto(p + clave, valor)
    override fun numero(clave: String) = base.numero(p + clave)
    override fun guardarNumero(clave: String, valor: Long) = base.guardarNumero(p + clave, valor)
    override fun borrar(clave: String) = base.borrar(p + clave)
    override fun claves(): Set<String> = base.claves().filter { it.startsWith(p) }.map { it.removePrefix(p) }.toSet()
}
