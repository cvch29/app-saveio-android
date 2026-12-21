package com.savefinancial.saveio

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import io.github.jan.supabase.auth.auth
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction

/** Espera a que exista un nodo con ese texto (o descripción) y lo devuelve. */
fun ComposeTestRule.waitText(text: String, timeoutMs: Long = 15_000, substring: Boolean = false): SemanticsNodeInteraction {
    val matcher = hasText(text, substring = substring) or hasContentDescription(text, substring = substring)
    try {
        waitUntil(timeoutMs) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        // Diagnóstico: textos visibles en todas las ventanas al momento del fallo
        val visibles = onAllNodes(isRoot()).fetchSemanticsNodes().joinToString(" | ") { root ->
            buildList {
                fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
                    n.config.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
                    n.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { add("[$it]") }
                    n.children.forEach(::walk)
                }
                walk(root)
            }.joinToString(", ")
        }
        throw AssertionError("No apareció \"$text\". En pantalla: $visibles", e)
    }
    return onAllNodes(matcher).onLast()
}

fun ComposeTestRule.tapText(text: String, timeoutMs: Long = 15_000) { waitText(text, timeoutMs).performClick(); waitForIdle() }

/** Espera a que termine el splash animado (avanza el reloj de Compose). */
fun ComposeTestRule.waitSplash() = waitUntil(15_000) {
    onAllNodes(androidx.compose.ui.test.hasTestTag("splash")).fetchSemanticsNodes().isEmpty() &&
        onAllNodes(hasText("Iniciar sesión") or hasContentDescription("Perfil")).fetchSemanticsNodes().isNotEmpty()
}

fun ComposeTestRule.waitGone(text: String, timeoutMs: Long = 15_000) =
    waitUntil(timeoutMs) { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

fun ComposeTestRule.waitGoneTag(tag: String, timeoutMs: Long = 20_000) =
    waitUntil(timeoutMs) { onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isEmpty() }

/** Marca un monto con el teclado numérico propio de la app (teclas "key_X"). */
fun ComposeTestRule.typeAmount(value: String) = value.forEach { tapText("key_$it") }

/**
 * Garantiza que la app quede en la pantalla de login. Se ejecuta con la app ya abierta para que
 * el SDK haya terminado de cargar la sesión guardada (si se borra antes, la vuelve a restaurar).
 */
fun ComposeTestRule.ensureLoggedOut() {
    waitSplash()
    val logueado = onAllNodes(hasContentDescription("Perfil")).fetchSemanticsNodes().isNotEmpty()
    if (logueado) {
        kotlinx.coroutines.runBlocking {
            com.savefinancial.saveio.data.supabase.auth.signOut(io.github.jan.supabase.auth.SignOutScope.LOCAL)
        }
    }
    waitText("Iniciar sesión", 20_000)
}

/** Activa un control mediante su acción de accesibilidad (p. ej. "deslizar para guardar"). */
fun ComposeTestRule.activate(text: String, timeoutMs: Long = 15_000) {
    val m = androidx.compose.ui.test.hasContentDescription(text) and androidx.compose.ui.test.hasClickAction()
    waitUntil(timeoutMs) { onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }
    onNode(m).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); waitForIdle()
}
