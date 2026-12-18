package es.lasalle.showstream

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

class ShowStreamTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun existe(tag: String) =
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun entrar() {
        compose.waitUntil(15000) { existe("email") || existe("lista") }
        if (existe("lista")) {
            compose.onNodeWithText("Cerrar sesión").performClick()
            compose.waitUntil(10000) { existe("email") }
        }
        val argumentos = InstrumentationRegistry.getArguments()
        compose.onNodeWithTag("email").performTextReplacement("admin@lasalle.es")
        compose.onNodeWithTag("clave").performTextReplacement(
            requireNotNull(argumentos.getString("testPassword")) { "Falta TEST_PASSWORD en local.properties" }
        )
        compose.onNodeWithTag("entrar").performScrollTo().performClick()
        compose.waitUntil(30000) { existe("lista") }
    }

    @Test
    fun loginValidoAbreLista() {
        entrar()
        compose.onNodeWithTag("lista").assertIsDisplayed()
    }

    @Test
    fun pulsarSerieAbreDetalle() {
        entrar()
        compose.waitUntil(45000) { existe("serie0") }
        compose.onNodeWithTag("serie0").performClick()
        compose.waitUntil(5000) { existe("detalle") }
        compose.onNodeWithTag("detalle").assertIsDisplayed()
        compose.onNodeWithText("Volver a la lista").assertIsDisplayed()
    }
}
