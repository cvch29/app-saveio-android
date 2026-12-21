package com.savefinancial.saveio

import com.savefinancial.saveio.domain.Analytics
import com.savefinancial.saveio.domain.BudgetLevel
import com.savefinancial.saveio.domain.Liquidacion
import com.savefinancial.saveio.domain.Mov
import com.savefinancial.saveio.domain.Pago
import com.savefinancial.saveio.domain.Recurrencia
import com.savefinancial.saveio.domain.Recurrente
import com.savefinancial.saveio.domain.Split
import com.savefinancial.saveio.domain.Transferencia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class NuevasFuncionesTest {
    private val eps = 1e-9

    // ── Dividir gastos ──
    @Test fun split_partes_iguales_y_saldos() {
        val s = Split.saldos(listOf("ana", "luis", "eva"), listOf(Pago("ana", 90.0), Pago("luis", 30.0)), emptyList())
        assertEquals(listOf(40.0, 40.0, 40.0), s.map { it.parte })
        assertEquals(listOf(50.0, -10.0, -40.0), s.map { it.saldo })
    }

    @Test fun split_transferencias_minimas() {
        val s = Split.saldos(listOf("ana", "luis", "eva"), listOf(Pago("ana", 90.0), Pago("luis", 30.0)), emptyList())
        assertEquals(listOf(Transferencia("eva", "ana", 40.0), Transferencia("luis", "ana", 10.0)), Split.transferencias(s))
    }

    @Test fun split_liquidacion_salda_la_deuda() {
        val s = Split.saldos(listOf("ana", "luis"), listOf(Pago("ana", 100.0)), listOf(Liquidacion("luis", "ana", 50.0)))
        assertTrue(s.all { kotlin.math.abs(it.saldo) < 0.01 })
        assertTrue(Split.transferencias(s).isEmpty())
    }

    @Test fun split_ignora_pagos_de_no_miembros() {
        val s = Split.saldos(listOf("ana", "luis"), listOf(Pago("ana", 20.0), Pago("exmiembro", 500.0)), emptyList())
        assertEquals(10.0, s[0].saldo, eps); assertEquals(-10.0, s[1].saldo, eps)
    }

    // ── Recurrentes ──
    @Test fun recurrente_primera_fecha() {
        assertEquals(LocalDate.of(2026, 11, 30), Recurrencia.primera(30, LocalDate.of(2026, 11, 27)))
        assertEquals(LocalDate.of(2026, 12, 5), Recurrencia.primera(5, LocalDate.of(2026, 11, 27)))
        assertEquals(LocalDate.of(2026, 11, 27), Recurrencia.primera(27, LocalDate.of(2026, 11, 27)))
    }

    @Test fun recurrente_dia_31_en_mes_corto_usa_ultimo_dia() {
        assertEquals(LocalDate.of(2027, 2, 28), Recurrencia.fechaEn(YearMonth.of(2027, 2), 31))
    }

    @Test fun recurrente_vencidas_y_siguiente() {
        val r = Recurrente("1", "c", "Alquiler", 800.0, "Hogar", 31, proxima = "2026-09-30")
        val (fechas, sig) = Recurrencia.vencidas(r, LocalDate.of(2026, 11, 27))
        assertEquals(listOf(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 31)), fechas)
        assertEquals(LocalDate.of(2026, 11, 30), sig)
    }

    @Test fun recurrente_sin_vencidas() {
        val r = Recurrente("1", "c", "Netflix", 45.0, "Otros", 10, proxima = "2026-12-10")
        assertTrue(Recurrencia.vencidas(r, LocalDate.of(2026, 11, 27)).first.isEmpty())
    }

    // ── Presupuesto por categoría ──
    @Test fun presupuesto_por_categoria() {
        val hoy = LocalDate.of(2026, 11, 22)
        val movs = listOf(Mov(85.0, hoy, false, "Comida"), Mov(20.0, hoy, false, "Transporte"), Mov(500.0, hoy, true, "Sueldo"))
        val r = Analytics.categoryBudgets(movs, mapOf("comida" to 100.0, "transporte" to 100.0, "ocio" to 50.0))
        assertEquals(listOf("comida", "transporte", "ocio"), r.map { it.first })
        assertEquals(BudgetLevel.WARNING, r[0].second.level)
        assertEquals(0.0, r[2].second.spent, eps)
    }
}
