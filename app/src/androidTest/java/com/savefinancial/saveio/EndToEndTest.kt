package com.savefinancial.saveio

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.savefinancial.saveio.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Recorrido completo contra el backend real. Requiere credenciales de una cuenta de prueba:
 *   ./gradlew connectedDebugAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.qaEmail=... \
 *     -Pandroid.testInstrumentationRunnerArguments.qaPassword=...
 * Crea una cartera temporal "QA E2E" y la elimina al final.
 */
@RunWith(AndroidJUnit4::class)
class EndToEndTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val args = InstrumentationRegistry.getArguments()

    @Test fun recorrido_completo() {
        val email = args.getString("qaEmail"); val pass = args.getString("qaPassword")
        assumeTrue("Sin credenciales de prueba", !email.isNullOrBlank() && !pass.isNullOrBlank())

        val scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.ensureLoggedOut()

        // Login
        rule.onNodeWithTag("loginEmail").performTextInput(email!!)
        rule.onNodeWithTag("loginPassword").performTextInput(pass!!)
        rule.tapText("Iniciar sesión")
        rule.waitText("Perfil", 20_000)
        // Restos de corridas anteriores que no llegaron a borrar su cartera
        runBlocking {
            val uid = supabase.auth.currentUserOrNull()?.id
            if (uid != null) supabase.from("carteras").select { filter { eq("owner_id", uid); eq("nombre", "QA E2E") } }
                .decodeList<com.savefinancial.saveio.data.Cartera>().forEach { runCatching { com.savefinancial.saveio.data.Repo.deleteById("carteras", it.id) } }
        }

        // Crear cartera
        rule.tapText("Nueva cartera")
        rule.onNodeWithTag("nombreCartera").performTextInput("QA E2E")
        rule.tapText("Crear cartera")
        // La hoja se cierra y la cartera nueva queda seleccionada
        rule.waitUntil(20_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nombreCartera")).fetchSemanticsNodes().isEmpty() }
        rule.waitText("QA E2E", 20_000)
        rule.waitText("+S/ 0.00", 20_000)

        // Nuevo gasto con categoría
        rule.tapText("Gasto")
        rule.typeAmount("25.50")
        rule.onNodeWithTag("descripcion").performTextInput("QA E2E almuerzo")
        rule.activate("Comida")   // por su acción: el teclado abierto mueve la pantalla
        rule.activate("Desliza para agregar gasto")
        rule.waitGoneTag("descripcion")
        rule.waitText("QA E2E almuerzo (Comida)", 20_000)

        // Nuevo ingreso
        rule.tapText("Inicio")
        rule.tapText("Ingreso")
        rule.typeAmount("100")
        rule.onNodeWithTag("descripcion").performTextInput("QA E2E pago")
        rule.activate("Desliza para registrar ingreso")
        rule.waitGoneTag("descripcion")
        rule.waitText("QA E2E pago", 20_000)

        // Balance del mes: 100 - 25.50
        rule.tapText("Inicio")
        rule.waitText("Perfil")
        rule.waitText("+S/ 74.50", 20_000)

        // Presupuesto: 25.50 de 30 = 85 % → advertencia
        rule.tapText("Define un presupuesto mensual")
        rule.onNodeWithTag("presupuestoInput").performTextInput("30")
        rule.tapText("Guardar presupuesto")
        rule.waitText("Cuidado: te quedan S/ 4.50")

        // Informe
        rule.tapText("Informe")
        rule.waitText("Balance neto · Este mes")
        rule.waitText("+S/ 74.50", 20_000)

        // Eliminar cartera (doble confirmación)
        rule.tapText("Carteras")
        rule.waitText("Eliminar").performScrollTo().performClick()
        // Salvaguarda: solo se confirma si la hoja nombra la cartera de prueba
        rule.waitText("¿Eliminar \"QA E2E\"?", 8_000)
        rule.tapText("Continuar")
        rule.onNodeWithTag("confirmarEliminar").performTextInput("eliminar")
        rule.tapText("Eliminar definitivamente")
        rule.waitGone("QA E2E", 20_000)

        // Cerrar sesión
        rule.tapText("Perfil")
        rule.waitText("Cerrar sesión").performScrollTo()
        rule.tapText("Cerrar sesión")
        rule.tapText("Salir")
        rule.waitText("Iniciar sesión", 20_000)
        scenario.close()
    }
}
