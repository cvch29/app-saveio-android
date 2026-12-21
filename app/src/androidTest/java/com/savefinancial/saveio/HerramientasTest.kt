package com.savefinancial.saveio

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.savefinancial.saveio.data.NuevoGasto
import com.savefinancial.saveio.data.NuevoIngreso
import com.savefinancial.saveio.data.Repo
import com.savefinancial.saveio.data.supabase
import com.savefinancial.saveio.domain.RecurrentesStore
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/**
 * Límites por categoría, gastos recurrentes y dividir gastos contra el backend real.
 * Usa una cartera temporal "QA Herramientas" que se elimina al final.
 * Con el argumento qaShots=1 guarda capturas en files/shots de la app.
 */
@RunWith(AndroidJUnit4::class)
class HerramientasTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val args = InstrumentationRegistry.getArguments()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun shot(name: String) {
        if (args.getString("qaShots") != "1") return
        rule.waitForIdle(); Thread.sleep(600)
        val bmp = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val dir = File(ctx.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun limites_recurrentes_y_dividir() {
        val email = args.getString("qaEmail"); val pass = args.getString("qaPassword")
        assumeTrue("Sin credenciales de prueba", !email.isNullOrBlank() && !pass.isNullOrBlank())

        // Datos: cartera nueva con gastos del mes
        val hoy = LocalDate.now()
        val mes = YearMonth.from(hoy)
        fun iso(d: Int) = mes.atDay(d.coerceAtMost(hoy.dayOfMonth)).toString() + "T15:00:00Z"
        val cartera = runBlocking {
            // Una prueba anterior puede haber dejado un cierre de sesión en curso: se espera a que
            // termine antes de iniciar sesión, para que no borre la sesión nueva.
            supabase.auth.awaitInitialization()
            runCatching { supabase.auth.signOut(io.github.jan.supabase.auth.SignOutScope.LOCAL) }
            kotlinx.coroutines.delay(1500)
            supabase.auth.signInWith(Email) { this.email = email!!; password = pass!! }
            kotlinx.coroutines.delay(500)
            check(supabase.auth.currentSessionOrNull() != null) { "No quedó una sesión activa" }
            val uid = supabase.auth.currentUserOrNull()!!.id
            // Restos de corridas anteriores
            supabase.from("carteras").select { filter { eq("owner_id", uid); eq("nombre", "QA Herramientas") } }
                .decodeList<com.savefinancial.saveio.data.Cartera>().forEach { runCatching { Repo.deleteById("carteras", it.id) } }
            Repo.createCartera("QA Herramientas", uid).also { c ->
                Repo.insertGasto(NuevoGasto("Supermercado (Comida)", 85.0, c.id, null, iso(1)))
                Repo.insertGasto(NuevoGasto("Cine (Ocio)", 64.0, c.id, null, iso(2)))
                Repo.insertIngreso(NuevoIngreso("Sueldo", 3000.0, "sueldo", c.id, iso(1)))
            }
        }
        RecurrentesStore.save(ctx, RecurrentesStore.all(ctx).filter { it.carteraId != cartera.id })

        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            rule.waitSplash()
            rule.tapText("QA Herramientas", 20_000)
            rule.waitText("+S/ 2851.00", 20_000)

            // ── Límites por categoría ──
            rule.waitText("Límites por categoría").performScrollTo()
            rule.activate("Límites por categoría")
            rule.onNodeWithTag("limite_Comida").performTextInput("100")
            rule.onNodeWithTag("limite_Ocio").performTextInput("60")
            shot("01_limites_hoja")
            rule.tapText("Guardar límites")
            rule.waitText("S/ 85 / 100").performScrollTo()
            rule.waitText("S/ 64 / 60")
            shot("02_limites_inicio")

            // ── Recurrentes ──
            rule.activate("Movimientos")
            rule.tapText("Recurrentes")
            rule.waitText("Aún no tienes movimientos recurrentes", substring = true)
            shot("03_recurrentes_vacio")
            rule.tapText("Agregar recurrente")
            rule.onNodeWithTag("recDesc").performTextInput("Alquiler")
            rule.onNodeWithTag("recMonto").performTextInput("1200")
            // Un día que aún no llegó este mes (o el 1 del próximo si hoy es fin de mes)
            val diaFuturo = if (hoy.dayOfMonth < 28) hoy.dayOfMonth + 1 else 1
            rule.onNodeWithTag("recDia").performTextReplacement(diaFuturo.toString())
            rule.tapText("Servicios")
            shot("04_recurrente_hoja")
            rule.tapText("Guardar recurrente")
            rule.waitText("Alquiler")
            rule.waitText("Cada día $diaFuturo", substring = true)

            // Recurrente con cobro hoy: el proceso lo registra en la cartera y agenda el próximo mes
            // (se crea directo: la regla de Compose no detecta una tercera hoja inferior)
            RecurrentesStore.upsert(ctx, com.savefinancial.saveio.domain.Recurrente(
                "qa-netflix", cartera.id, "Netflix", 44.90, "Ocio", hoy.dayOfMonth, proxima = hoy.toString(),
            ))
            val n = runBlocking { com.savefinancial.saveio.ui.RecurrentesRunner.ejecutar(ctx, setOf(cartera.id)) }
            assertTrue("Debe registrar 1 movimiento", n == 1)
            assertTrue(runBlocking { Repo.gastos(cartera.id) }.any { it.descripcion == "Netflix (Ocio)" && it.monto == 44.90 })
            // Una segunda ejecución no duplica
            assertTrue(runBlocking { com.savefinancial.saveio.ui.RecurrentesRunner.ejecutar(ctx, setOf(cartera.id)) } == 0)
            rule.activate("Movimientos")
            rule.tapText("Recurrentes")
            rule.waitText("Netflix")
            shot("05_recurrentes_lista")
            val proxNetflix = RecurrentesStore.all(ctx).first { it.descripcion == "Netflix" }.proxima
            assertTrue("La próxima fecha debe ser el mes siguiente", LocalDate.parse(proxNetflix).isAfter(hoy))

            // ── Dividir gastos ──
            rule.activate("Movimientos")
            rule.tapText("Dividir")
            // Sin la migración se explica cómo activarla; con ella, la cartera es solo del usuario
            rule.waitUntil(20_000) {
                rule.onAllNodes(androidx.compose.ui.test.hasText("DIVIDIR_GASTOS_MIGRATION.sql", substring = true) or
                    androidx.compose.ui.test.hasText("Esta cartera es solo tuya", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            shot("06_dividir")
        } finally {
            scenario.close()
            RecurrentesStore.save(ctx, RecurrentesStore.all(ctx).filter { it.carteraId != cartera.id })
            runBlocking { runCatching { Repo.deleteById("carteras", cartera.id) } }
        }
    }
}
