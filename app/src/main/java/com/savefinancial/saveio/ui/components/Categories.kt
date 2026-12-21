package com.savefinancial.saveio.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.savefinancial.saveio.data.Categoria
import com.savefinancial.saveio.ui.theme.C
import com.savefinancial.saveio.ui.theme.hexColor

data class CatStyle(val name: String, val icon: String, val color: Color, val bg: Color)

/** Categorías personalizadas del usuario (tabla categorias); las carga AppViewModel. */
var customCategorias by mutableStateOf<List<Categoria>>(emptyList())

val CAT_GASTO: Map<String, CatStyle> = linkedMapOf(
    "Comida" to CatStyle("Comida", "restaurant-outline", C.azul, C.azulBg),
    "Transporte" to CatStyle("Transporte", "car-outline", C.marino, C.marinoBg),
    "Servicios" to CatStyle("Servicios", "flash-outline", C.cian, C.cianBg),
    "Salud" to CatStyle("Salud", "medkit-outline", C.indigo, C.indigoBg),
    "Ocio" to CatStyle("Ocio", "game-controller-outline", C.celeste, C.celesteBg),
    "Otro" to CatStyle("Otro", "receipt-outline", C.pizarra, C.pizarraBg),
)

private val SUFFIX = Regex("""\(([^()]+)\)\s*$""")

/** Nombre de categoría guardado al final de la descripción: "Almuerzo (Comida)" → "Comida". */
fun categorySuffix(desc: String?): String? = SUFFIX.find(desc.orEmpty())?.groupValues?.get(1)?.trim()

/**
 * Categoría de un gasto. Prioridad:
 * 1) sufijo "(Nombre)" que coincide con una categoría personalizada o predeterminada,
 * 2) palabras clave en la descripción (comportamiento de la app original).
 */
fun detectGastoCat(desc: String?): String {
    categorySuffix(desc)?.let { suf ->
        customCategorias.firstOrNull { it.nombre.equals(suf, ignoreCase = true) }?.let { return it.nombre }
        CAT_GASTO.keys.firstOrNull { it.equals(suf, ignoreCase = true) }?.let { return it }
    }
    val d = desc.orEmpty().lowercase()
    return when {
        "comida" in d || "restaur" in d -> "Comida"
        "taxi" in d || "uber" in d || "bus" in d || "(transporte)" in d -> "Transporte"
        "luz" in d || "internet" in d || "(servicios)" in d -> "Servicios"
        "salud" in d -> "Salud"
        "(ocio)" in d -> "Ocio"
        else -> "Otro"
    }
}

/** Estilo (ícono/color) de una categoría por nombre. */
fun catStyle(name: String): CatStyle {
    CAT_GASTO[name]?.let { return it }
    customCategorias.firstOrNull { it.nombre.equals(name, ignoreCase = true) }?.let {
        val col = hexColor(it.color)
        return CatStyle(it.nombre, it.icono, col, col.copy(alpha = 0.13f))
    }
    return CAT_GASTO.getValue("Otro")
}

fun gastoStyle(desc: String?): CatStyle = catStyle(detectGastoCat(desc))

/** Filtros de la pantalla Gastos: predeterminadas + personalizadas (sin duplicados). */
fun gastoFilters(): List<String> =
    (CAT_GASTO.keys + customCategorias.map { it.nombre }).distinctBy { it.lowercase() }

data class CatIngreso(val id: String, val nombre: String, val icon: String, val color: Color, val bg: Color)

val CATS_INGRESO = listOf(
    CatIngreso("sueldo", "Sueldo", "briefcase-outline", C.azul, C.azulBg),
    CatIngreso("freelance", "Freelance", "laptop-outline", C.cian, C.cianBg),
    CatIngreso("negocio", "Negocio", "storefront-outline", C.marino, C.marinoBg),
    CatIngreso("inversion", "Inversión", "trending-up-outline", C.indigo, C.indigoBg),
    CatIngreso("regalo", "Regalo", "gift-outline", C.celeste, C.celesteBg),
    CatIngreso("otro", "Otro", "cash-outline", C.pizarra, C.pizarraBg),
)

fun ingresoCat(id: String?): CatIngreso =
    CATS_INGRESO.firstOrNull { it.id == id.orEmpty().lowercase() } ?: CATS_INGRESO.last()

/** Categorías de gasto por defecto (nuevo-gasto.tsx) cuando el usuario no tiene propias. */
data class CatGastoOption(val id: String, val nombre: String, val icono: String, val color: Color, val bg: Color, val isDefault: Boolean)

val CATS_GASTO_DEFAULT = listOf(
    CatGastoOption("comida", "Comida", "restaurant-outline", C.azul, C.azulBg, true),
    CatGastoOption("transport", "Transporte", "car-outline", C.marino, C.marinoBg, true),
    CatGastoOption("servicios", "Servicios", "flash-outline", C.cian, C.cianBg, true),
    CatGastoOption("salud", "Salud", "medkit-outline", C.indigo, C.indigoBg, true),
    CatGastoOption("ocio", "Ocio", "game-controller-outline", C.celeste, C.celesteBg, true),
    CatGastoOption("otro", "Otro", "receipt-outline", C.pizarra, C.pizarraBg, true),
)
