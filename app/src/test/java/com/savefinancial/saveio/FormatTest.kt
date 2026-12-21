package com.savefinancial.saveio

import com.savefinancial.saveio.data.Gasto
import com.savefinancial.saveio.data.Ingreso
import com.savefinancial.saveio.ui.components.friendlyError
import com.savefinancial.saveio.ui.components.isoTimestamp
import com.savefinancial.saveio.ui.components.money
import com.savefinancial.saveio.ui.components.parseDate
import com.savefinancial.saveio.ui.components.signedSoles
import com.savefinancial.saveio.ui.screens.csvEscape
import com.savefinancial.saveio.ui.screens.filas
import com.savefinancial.saveio.ui.screens.toCSV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

class FormatTest {
    @Test fun montos_con_dos_decimales_y_punto() {
        assertEquals("1500.00", money(1500.0))
        assertEquals("0.10", money(0.1))
        assertEquals("+S/ 1438.00", signedSoles(1438.0))
        assertEquals("S/ 62.00", signedSoles(-62.0))
        assertEquals("+S/ 0.00", signedSoles(0.0))
    }

    @Test fun parsea_timestamps_de_postgres() {
        assertNotNull(parseDate("2026-11-22T17:00:00+00:00"))
        assertNotNull(parseDate("2026-05-31T00:58:12.123456+00:00"))
        assertNotNull(parseDate("2026-05-31T00:58:12"))
        assertNull(parseDate("no es fecha"))
        assertNull(parseDate(null))
    }

    @Test fun timestamp_de_otro_dia_conserva_hora_original() {
        val original = "2026-11-21T17:00:00+00:00"
        val nuevo = OffsetDateTime.parse(isoTimestamp(LocalDate.of(2026, 11, 22), original))
        val horaOriginal = OffsetDateTime.parse(original).atZoneSameInstant(ZoneId.systemDefault()).toLocalTime()
        assertEquals(LocalDate.of(2026, 11, 22), nuevo.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate())
        assertEquals(horaOriginal, nuevo.atZoneSameInstant(ZoneId.systemDefault()).toLocalTime())
    }

    @Test fun timestamp_de_dia_pasado_sin_original_usa_mediodia() {
        val t = OffsetDateTime.parse(isoTimestamp(LocalDate.of(2026, 1, 5))).atZoneSameInstant(ZoneId.systemDefault())
        assertEquals(12, t.hour)
    }

    @Test fun errores_legibles() {
        assertEquals("Correo o contraseña incorrectos.", friendlyError(Exception("invalid_credentials")))
        assertEquals("La nueva contraseña debe ser distinta a la actual.", friendlyError(Exception("same_password")))
        assertTrue(friendlyError(IOException("x")).startsWith("No hay conexión"))
        assertEquals("Otra cosa", friendlyError(Exception("Otra cosa\nstack")))
    }

    @Test fun csv_escapa_comillas_y_ordena_por_fecha() {
        assertEquals("\"Dijo \"\"hola\"\"\"", csvEscape("Dijo \"hola\""))
        val rows = filas(
            listOf(Gasto("g1", "c", "Taxi, aeropuerto", 12.0, null, "2026-11-20T10:00:00+00:00")),
            listOf(Ingreso("i1", "c", "Sueldo", 1500.0, "sueldo", "2026-11-22T10:00:00+00:00")),
        )
        assertEquals(listOf("Ingreso", "Gasto"), rows.map { it.tipo })
        val csv = toCSV(rows, "QA Hogar").lines()
        assertEquals("Cartera,Tipo,Descripcion,Categoria,Monto,Fecha", csv[0])
        assertTrue(csv[2].contains("\"Taxi, aeropuerto\""))
        assertTrue(csv[2].contains(",12.00,"))
    }
}
