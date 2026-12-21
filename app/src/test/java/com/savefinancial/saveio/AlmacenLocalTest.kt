package com.savefinancial.saveio

import android.content.Context
import com.savefinancial.saveio.domain.BudgetStore
import com.savefinancial.saveio.domain.CategoryBudgetStore
import com.savefinancial.saveio.domain.Recurrente
import com.savefinancial.saveio.domain.RecurrentesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlmacenLocalTest {
    private val ctx = contextoConPrefs()
    private val eps = 1e-6
    private fun recurrente(id: String, monto: Double = 45.0) =
        Recurrente(id, "c1", "Netflix", monto, "Ocio", 10, proxima = "2026-12-10")

    @Test fun presupuesto_por_cartera_se_guarda_y_con_cero_se_borra() {
        assertEquals(0.0, BudgetStore.get(ctx, "c1"), eps)
        BudgetStore.set(ctx, "c1", 500.0)
        BudgetStore.set(ctx, "c2", 80.0)
        assertEquals(500.0, BudgetStore.get(ctx, "c1"), eps)
        BudgetStore.set(ctx, "c1", 0.0)
        assertEquals(0.0, BudgetStore.get(ctx, "c1"), eps)
        assertEquals(80.0, BudgetStore.get(ctx, "c2"), eps)
    }

    @Test fun limites_por_categoria_no_se_mezclan_entre_carteras() {
        CategoryBudgetStore.set(ctx, "c1", "Comida", 300.0)
        CategoryBudgetStore.set(ctx, "c1", "Ocio", 50.0)
        CategoryBudgetStore.set(ctx, "c2", "Comida", 10.0)
        assertEquals(mapOf("comida" to 300.0, "ocio" to 50.0), CategoryBudgetStore.all(ctx, "c1"))
        CategoryBudgetStore.set(ctx, "c1", "OCIO", 0.0)
        assertEquals(mapOf("comida" to 300.0), CategoryBudgetStore.all(ctx, "c1"))
        assertEquals(mapOf("comida" to 10.0), CategoryBudgetStore.all(ctx, "c2"))
    }

    @Test fun recurrentes_agrega_reemplaza_por_id_y_elimina() {
        assertTrue(RecurrentesStore.all(ctx).isEmpty())
        RecurrentesStore.upsert(ctx, recurrente("1"))
        RecurrentesStore.upsert(ctx, recurrente("2"))
        RecurrentesStore.upsert(ctx, recurrente("1", 60.0))
        assertEquals(listOf(recurrente("2"), recurrente("1", 60.0)), RecurrentesStore.all(ctx))
        RecurrentesStore.remove(ctx, "2")
        assertEquals(listOf("1"), RecurrentesStore.all(ctx).map { it.id })
    }

    @Test fun recurrentes_con_datos_corruptos_devuelve_lista_vacia() {
        ctx.getSharedPreferences("saveio_recurrentes", Context.MODE_PRIVATE).edit().putString("items", "{roto").apply()
        assertTrue(RecurrentesStore.all(ctx).isEmpty())
    }

    @Test fun mantener_sesion_activo_por_defecto() {
        assertTrue(SessionPrefs.keep(ctx))
        SessionPrefs.setKeep(ctx, false)
        assertFalse(SessionPrefs.keep(ctx))
    }
}
