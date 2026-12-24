package com.financas.app.uitest

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.financas.app.FinflowActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Hub "Património": criação de uma aplicação de investimento, de uma meta de
 * poupança e de um orçamento por categoria.
 */
@RunWith(AndroidJUnit4::class)
class WealthHubUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<FinflowActivity>()

    @Test
    fun createsInvestmentWithCapitalAndCurrentValue() {
        openWealthHub()
        val assetName = uniqueToken("UIAtivo")

        composeRule.onNodeWithText("Nova aplicação").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Guardar aplicação").fetchSemanticsNodes().isNotEmpty()
        }

        // Ordem de composição dos campos do diálogo:
        // 0 Nome, 1 Entidade, 2 Capital investido, 3 Valor atual, 4 Reforço, 5 Notas
        composeRule.fillTextField("Nome", assetName, fallbackIndex = 0)
        composeRule.fillTextField("Banco ou corretora", "Banco teste", fallbackIndex = 1)
        composeRule.fillTextField("Investido (€)", "1000", fallbackIndex = 2)
        composeRule.fillTextField("Vale hoje (€)", "1250", fallbackIndex = 3)

        composeRule.onNodeWithText("Guardar aplicação").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(assetName).fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(
            "O cartão da aplicação deve mostrar o nome criado",
            composeRule.onAllNodesWithText(assetName).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onAllNodesWithText(assetName).onFirst().performScrollTo().assertIsDisplayed()

        assertTrue(
            "O cartão da aplicação deve mostrar o valor atual 1.250,00 €",
            composeRule.onAllNodesWithText("1.250,00 €").fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onAllNodesWithText("1.250,00 €").onFirst().performScrollTo().assertIsDisplayed()
    }

    @Test
    fun createsSavingsGoal() {
        openWealthHub()
        val goalName = uniqueToken("UIMeta")

        composeRule.onNodeWithText("Metas").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Nova").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Nova").performScrollTo().performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Nova meta").fetchSemanticsNodes().isNotEmpty()
        }

        // Ordem de composição: 0 Nome da meta, 1 Montante alvo
        composeRule.fillTextField("Nome da meta", goalName, fallbackIndex = 0)
        composeRule.fillTextField("Quanto queres juntar (€)", "1500", fallbackIndex = 1)

        composeRule.onNodeWithText("Criar").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(goalName).fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(
            "O cartão da meta deve mostrar o nome criado",
            composeRule.onAllNodesWithText(goalName).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onAllNodesWithText(goalName).onFirst().performScrollTo().assertIsDisplayed()
    }

    @Test
    fun createsCategoryBudget() {
        openWealthHub()
        val categoryName = "Transportes"

        composeRule.onNodeWithText("Orçamentos").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Por categoria").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Novo").performScrollTo().performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Novo orçamento").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(hasText(categoryName) and hasClickAction()).performScrollTo().performClick()
        // Teto mensal (único campo de texto ainda vazio do diálogo)
        composeRule.fillOnlyEmptyTextField("400")

        composeRule.onNodeWithText("Criar").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText(categoryName).fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(
            "A secção 'Por categoria' deve listar a categoria escolhida",
            composeRule.onAllNodesWithText(categoryName).fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onAllNodesWithText(categoryName).onFirst().performScrollTo().assertIsDisplayed()

    }

    private fun openWealthHub() {
        composeRule.waitForAppReady()
        composeRule.onAllNodesWithContentDescription("Património").onFirst().performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Vale hoje").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
