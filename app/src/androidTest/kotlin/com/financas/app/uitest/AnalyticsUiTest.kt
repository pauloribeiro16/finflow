package com.financas.app.uitest

import androidx.compose.ui.test.assertIsDisplayed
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

/** Ecrã Análise: separadores Mês, Ano e Viagens, valores em percentagem, comparação e calendário. */
@RunWith(AndroidJUnit4::class)
class AnalyticsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<FinflowActivity>()

    @Test
    fun everyTabRendersItsContent() {
        openAnalytics()
        waitForText("Recebeste")
        composeRule.onNodeWithText("Ano").performClick()
        waitForText("12 meses")
        composeRule.onNodeWithText("Viagens").performClick()
        waitForText("viage", substring = true)
    }

    @Test
    fun euroToggleReplacesMonetaryLabelWithPercentage() {
        openAnalytics()
        composeRule.onAllNodesWithContentDescription("% do que recebo").onFirst().performClick()
        waitForText("% do recebido", substring = true)
    }

    @Test
    fun comparisonBaselineCanBeChanged() {
        openAnalytics()
        composeRule.onNodeWithText("vs mês anterior").performScrollTo().performClick()
        composeRule.onNodeWithText("vs média mensal").performClick()
        waitForText("vs média mensal")
    }

    @Test
    fun calendarDaySelectionShowsMovements() {
        openAnalytics()
        composeRule.onNodeWithText("Dia a dia").performScrollTo()
        composeRule.onAllNodesWithText("15").onFirst().performScrollTo().performClick()
        waitForText("Dia 15", substring = true)
    }

    private fun openAnalytics() {
        composeRule.waitForAppReady()
        composeRule.onAllNodesWithContentDescription("Análise").onFirst().performClick()
        waitForText("Viagens")
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
