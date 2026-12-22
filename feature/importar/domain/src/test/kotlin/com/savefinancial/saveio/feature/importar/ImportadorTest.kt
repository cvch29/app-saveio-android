package com.savefinancial.saveio.feature.importar

import com.savefinancial.saveio.domain.Movimiento
import com.savefinancial.saveio.domain.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ImportadorTest {
    private val hoy = LocalDate.of(2026, 9, 15)

    private fun plan(texto: String, existentes: List<Movimiento> = emptyList()) =
        (Importador.leer(texto, existentes, hoy) as Lectura.Plan).plan

    @Test fun `lee csv con comillas, saltos de linea y separador detectado`() {
        val filas = LectorCsv.leer("\uFEFFa;\"b;c\";\"d \"\"x\"\"\"\r\n1;\"línea\nnueva\";3\n\n;;\n")
        assertEquals(listOf(listOf("a", "b;c", "d \"x\""), listOf("1", "línea\nnueva", "3")), filas)
        assertEquals(';', LectorCsv.detectarSeparador("fecha;monto\n1;2"))
        assertEquals('\t', LectorCsv.detectarSeparador("fecha\tmonto"))
        assertEquals(',', LectorCsv.detectarSeparador("solo"))
        assertEquals(',', LectorCsv.detectarSeparador("\"a;b\",c"))
        assertEquals(listOf(listOf("x", "y")), LectorCsv.leer("x,y"))
    }

    @Test fun `importa el csv que exporta la app`() {
        val csv = """
            Cartera,Tipo,Descripcion,Categoria,Monto,Fecha
            "Casa",Gasto,"Mercado (Comida)","Comida",85.50,"10/9/2026"
            "Casa",Ingreso,"Sueldo","Sueldo",3500.00,"1/9/2026"
        """.trimIndent()
        val p = plan(csv)
        assertEquals(2, p.nuevas.size)
        val gasto = p.nuevas[0].movimiento
        assertEquals(TipoMovimiento.GASTO, gasto.tipo)
        assertEquals(85.5, gasto.monto, 0.0)
        assertEquals(LocalDate.of(2026, 9, 10), gasto.fecha)
        assertEquals("Comida", gasto.categoria)
        assertEquals(TipoMovimiento.INGRESO, p.nuevas[1].movimiento.tipo)
    }

    @Test fun `extracto bancario con cargo y abono`() {
        val csv = "Fecha de operación;Concepto;Cargo;Abono\n02/09/2026;COMPRA TAMBO;\"1.250,40\";\n03/09/2026;ABONO SUELDO;;\"3.000,00\"\n04/09/2026;MANTENIMIENTO;0,00;\n"
        val p = plan(csv)
        assertEquals(listOf(1250.4 to TipoMovimiento.GASTO, 3000.0 to TipoMovimiento.INGRESO), p.nuevas.map { it.movimiento.monto to it.movimiento.tipo })
        assertEquals(listOf(4 to "El monto debe ser mayor que cero"), p.errores.map { it.numero to it.motivo })
        assertEquals("Otros", p.nuevas[0].movimiento.categoria)
    }

    @Test fun `reporta errores por fila y detecta duplicados`() {
        val existente = Movimiento("x", TipoMovimiento.GASTO, "Taxi", "Transporte", 20.0, LocalDate.of(2026, 9, 1))
        val csv = """
            date,description,amount,type
            2026-09-01,taxi ,-20,
            2026-09-02,Cine,30,expense
            2026-09-02,Cine,30,expense
            fecha-mala,X,10,
            2026-09-03,Y,abc,
            2026-12-01,Z,5,
            2026-09-04,W,5,regalo
            2026-09-05,,7.5,income
        """.trimIndent()
        val p = plan(csv, listOf(existente))
        assertEquals(listOf(3, 9), p.nuevas.map { it.numero })
        assertEquals(listOf(2, 4), p.duplicadas.map { it.numero })
        assertEquals(listOf(5, 6, 7, 8), p.errores.map { it.numero })
        assertTrue(p.errores[0].motivo.startsWith("Fecha no válida"))
        assertEquals("Monto no válido", p.errores[1].motivo)
        assertTrue(p.errores[2].motivo.contains("futuro"))
        assertEquals("Tipo desconocido: 'regalo'", p.errores[3].motivo)
        assertEquals(Importador.DESCRIPCION_POR_DEFECTO, p.nuevas[1].movimiento.descripcion)
        assertEquals(8, p.total)
    }

    @Test fun `rechaza archivos sin columnas necesarias`() {
        assertEquals(Lectura.Invalido("El archivo está vacío."), Importador.leer("\n\n", emptyList(), hoy))
        assertEquals(Lectura.Invalido("Falta la columna de fecha."), Importador.leer("monto\n1", emptyList(), hoy))
        assertEquals(Lectura.Invalido("Falta la columna de monto."), Importador.leer("fecha,detalle\n2026-01-01,x", emptyList(), hoy))
        val grande = "fecha,monto\n" + (1..Importador.MAXIMO_FILAS + 1).joinToString("\n") { "2026-01-01,$it" }
        assertTrue((Importador.leer(grande, emptyList(), hoy) as Lectura.Invalido).motivo.contains("5000"))
        assertEquals(listOf(1), plan("fecha,cargo\n2026-01-01,abc").errores.map { it.numero - 1 })
    }
}
