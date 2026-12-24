package com.financas.app.uitest

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
 * Navegação principal: os 5 pontos da barra inferior, o hub "Património",
 * o ecrã "Conta" (aberto pelo avatar) e a abertura da folha de edição a
 * partir de uma linha de movimento.
 */
@RunWith(AndroidJUnit4::class)
class NavigationUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<FinflowActivity>()

    @Test
    fun bottomBarReachesEveryPrimaryTab() {
        composeRule.waitForAppReady()

        // 1. Início
        composeRule.onNodeWithContentDescription("Início").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Gasto este mês").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O ecrã Início deve mostrar o título 'Início'",
            composeRule.onAllNodesWithText("Início").fetchSemanticsNodes().isNotEmpty()
        )

        // 2. Movimentos
        composeRule.onNodeWithContentDescription("Movimentos").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Pesquisar descrição, comerciante...")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O ecrã Movimentos deve mostrar o título 'Movimentos'",
            composeRule.onAllNodesWithText("Movimentos").fetchSemanticsNodes().isNotEmpty()
        )

        // 3. Análise
        composeRule.onNodeWithContentDescription("Análise").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Viagens").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "A barra inferior deve continuar a mostrar 'Análise'",
            composeRule.onAllNodesWithText("Análise").fetchSemanticsNodes().isNotEmpty()
        )

        // 4. Património
        composeRule.onNodeWithContentDescription("Património").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Vale hoje").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O separador Património deve continuar visível",
            composeRule.onAllNodesWithContentDescription("Património").fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun centerFabOpensNewTransactionSheet() {
        composeRule.waitForAppReady()

        composeRule.onNodeWithContentDescription("Novo movimento").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Escolher categoria").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O FAB central deve abrir a folha 'Nova Despesa'",
            composeRule.onAllNodesWithText("Escolher categoria").fetchSemanticsNodes().isNotEmpty()
        )

        composeRule.onNodeWithContentDescription("Fechar").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Escolher categoria").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun wealthHubExposesInvestmentsGoalsAndBudgets() {
        composeRule.waitForAppReady()
        composeRule.onNodeWithContentDescription("Património").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Vale hoje").fetchSemanticsNodes().isNotEmpty()
        }

        // Investimentos (separador por omissão)
        assertTrue(
            "O hub deve mostrar o título 'Investimentos'",
            composeRule.onAllNodesWithText("Investimentos").fetchSemanticsNodes().isNotEmpty()
        )

        // Metas
        composeRule.onNodeWithText("Metas").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Nova").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O hub deve mostrar o título 'Metas'",
            composeRule.onAllNodesWithText("Metas").fetchSemanticsNodes().isNotEmpty()
        )

        // Orçamentos
        composeRule.onNodeWithText("Orçamentos").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Por categoria").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "O hub deve mostrar o título 'Orçamentos'",
            composeRule.onAllNodesWithText("Orçamentos").fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun accountScreenOpensFromAvatarWithThreeTabs() {
        composeRule.waitForAppReady()
        composeRule.openAccountScreen()

        assertTrue(
            "O ecrã Conta deve mostrar o separador 'Segurança'",
            composeRule.onAllNodesWithText("Segurança").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "O ecrã Conta deve mostrar o separador 'Cópias de segurança'",
            composeRule.onAllNodesWithText("Cópias de segurança").fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "O ecrã Conta deve mostrar o separador 'Versão & Sistema'",
            composeRule.onAllNodesWithText("Versão e sistema").fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun tappingTransactionRowOpensEditSheet() {
        composeRule.waitForAppReady()

        // Determinamos o movimento mais recente do mês corrente (a lista do
        // Início está ordenada por epochDay DESC, id DESC).
        val merchant = mostRecentMerchantOfCurrentMonth()

        // O Início mostra apenas 5 movimentos: expandimos a lista para poder
        // tocar num movimento determinístico.
        val showMore = composeRule.onAllNodes(hasText("Ver todos", substring = true))
        if (showMore.fetchSemanticsNodes().isNotEmpty()) {
            showMore.onFirst().performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        composeRule.onAllNodesWithText(merchant).onFirst().performScrollTo().performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Guardar alterações").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "Tocar numa linha de movimento deve abrir a folha 'Editar Despesa'",
            composeRule.onAllNodesWithText("Guardar alterações").fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithText("Guardar alterações").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Fechar").performClick()
        composeRule.waitUntil {
            composeRule.onAllNodesWithText("Guardar alterações").fetchSemanticsNodes().isEmpty()
        }
    }
}
