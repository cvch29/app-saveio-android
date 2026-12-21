package com.savefinancial.saveio

import com.savefinancial.saveio.data.Categoria
import com.savefinancial.saveio.ui.components.CAT_GASTO
import com.savefinancial.saveio.ui.components.catStyle
import com.savefinancial.saveio.ui.components.categorySuffix
import com.savefinancial.saveio.ui.components.customCategorias
import com.savefinancial.saveio.ui.components.detectGastoCat
import com.savefinancial.saveio.ui.components.gastoFilters
import com.savefinancial.saveio.ui.components.ingresoCat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoriesTest {
    @After fun limpiar() { customCategorias = emptyList() }

    @Test fun sufijo_entre_parentesis() {
        assertEquals("Comida", categorySuffix("Almuerzo (Comida)"))
        assertEquals("QA Mascota", categorySuffix("Vet (QA Mascota)  "))
        assertNull(categorySuffix("Sin categoría"))
    }

    @Test fun palabras_clave_de_la_app_original() {
        assertEquals("Comida", detectGastoCat("Restaurante del centro"))
        assertEquals("Transporte", detectGastoCat("Uber al aeropuerto"))
        assertEquals("Transporte", detectGastoCat("pasaje bus"))
        assertEquals("Servicios", detectGastoCat("Recibo de luz"))
        assertEquals("Salud", detectGastoCat("Seguro de salud"))
        assertEquals("Ocio", detectGastoCat("Cine (Ocio)"))
        assertEquals("Otro", detectGastoCat("Varios"))
        assertEquals("Otro", detectGastoCat(null))
    }

    @Test fun sufijo_predeterminado_sin_importar_mayusculas() {
        assertEquals("Transporte", detectGastoCat("Taxi (transporte)"))
    }

    @Test fun categoria_personalizada_por_sufijo_y_estilo() {
        customCategorias = listOf(Categoria("1", "QA Mascota", "home-outline", "#F97316"))
        assertEquals("QA Mascota", detectGastoCat("Veterinario (qa mascota)"))
        assertEquals("home-outline", catStyle("QA Mascota").icon)
        assertEquals(CAT_GASTO.getValue("Otro"), catStyle("Inexistente"))
    }

    @Test fun filtros_incluyen_personalizadas_sin_duplicar() {
        customCategorias = listOf(Categoria("1", "QA Mascota"), Categoria("2", "comida"))
        val f = gastoFilters()
        assertEquals(listOf("Comida", "Transporte", "Servicios", "Salud", "Ocio", "Otro", "QA Mascota"), f)
    }

    @Test fun ingreso_categoria_desconocida_es_otro() {
        assertEquals("Sueldo", ingresoCat("SUELDO").nombre)
        assertEquals("Otro", ingresoCat("bono").nombre)
        assertEquals("Otro", ingresoCat(null).nombre)
    }
}
