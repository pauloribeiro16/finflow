package com.financas.app.domain

import com.financas.app.data.entity.BudgetEntity
import com.financas.app.data.entity.CategoryEntity
import com.financas.app.data.entity.GoalEntity
import com.financas.app.data.entity.InvestmentAssetEntity
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.seed.DefaultSeed
import com.financas.app.domain.usecase.BudgetProgressCalculator
import com.financas.app.domain.usecase.BudgetStatus
import com.financas.app.domain.usecase.CalendarAggregator
import com.financas.app.domain.usecase.ComparisonCalculator
import com.financas.app.domain.usecase.GoalProgressCalculator
import com.financas.app.domain.usecase.InvestmentPortfolioCalculator
import com.financas.app.domain.usecase.MonthProjectionCalculator
import com.financas.app.domain.usecase.MonthlyAnalyticsCalculator
import com.financas.app.domain.usecase.TrendCalculator
import com.financas.app.ui.components.CalculatorNumpadEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.random.Random

class FinancialFormulasFormalTest {

    private val defaultCategories = DefaultSeed.getDefaultCategories()
    private val expenseCatIds = defaultCategories.filter { it.type == "EXPENSE" && it.parentId != null }.map { it.id }
    private val contexts = listOf("CASA", "COMERCIO", "SAUDE", "VIAGENS")
    private val methods = listOf("CARD", "MBWAY", "TRANSFER", "CASH")

    @Test
    fun monthlyAnalytics_sharesPartition100PercentAndConservationHolds() {
        val rng = Random(2026)
        val calc = MonthlyAnalyticsCalculator()

        repeat(80) { trial ->
            val txs = mutableListOf<TransactionEntity>()
            var id = 1L
            repeat(rng.nextInt(1, 25)) {
                val isIncome = rng.nextInt(4) == 0
                txs.add(
                    TransactionEntity(
                        id = id++,
                        type = if (isIncome) "INCOME" else "EXPENSE",
                        amountCents = rng.nextLong(1L, 300_000L),
                        yearMonth = 202611,
                        epochDay = LocalDate.of(2026, 11, rng.nextInt(1, 31)).toEpochDay(),
                        categoryId = if (isIncome) "inc_base_salary" else expenseCatIds[rng.nextInt(expenseCatIds.size)],
                        contextTag = contexts[rng.nextInt(contexts.size)],
                        merchant = "M${rng.nextInt(1, 8)}",
                        paymentMethod = methods[rng.nextInt(methods.size)],
                        isFixed = rng.nextBoolean()
                    )
                )
            }

            val summary = calc.calculateMonthlySummary(202611, txs, defaultCategories)
            assertEquals(summary.totalIncomeCents - summary.totalExpenseCents, summary.netSavingsCents)
            assertEquals(summary.totalExpenseCents, summary.fixedExpenseCents + summary.variableExpenseCents)
            assertEquals(summary.totalIncomeCents, summary.baseIncomeCents + summary.extraIncomeCents)

            if (summary.totalExpenseCents > 0L) {
                assertEquals(
                    "Trial $trial: category shares sum must equal totalExpenseCents",
                    summary.totalExpenseCents,
                    summary.categoryShares.sumOf { it.amountCents }
                )
                assertEquals(
                    "Trial $trial: category expense percentages must sum to 100%",
                    100.0,
                    summary.categoryShares.sumOf { it.percentageOfExpense },
                    1e-6
                )
                assertEquals(
                    "Trial $trial: context shares sum must equal totalExpenseCents",
                    summary.totalExpenseCents,
                    summary.contextShares.sumOf { it.amountCents }
                )
                assertEquals(
                    "Trial $trial: context expense percentages must sum to 100%",
                    100.0,
                    summary.contextShares.sumOf { it.percentageOfExpense },
                    1e-6
                )
                assertEquals(
                    "Trial $trial: method shares sum must equal totalExpenseCents",
                    summary.totalExpenseCents,
                    summary.methodShares.sumOf { it.amountCents }
                )
                assertEquals(
                    "Trial $trial: method expense percentages must sum to 100%",
                    100.0,
                    summary.methodShares.sumOf { it.percentageOfExpense },
                    1e-6
                )
            }

            if (summary.totalIncomeCents > 0L) {
                assertEquals(
                    "Trial $trial: savingsRate + expenseIncomeRatio must equal 100%",
                    100.0,
                    summary.savingsRatePercent + summary.expenseIncomeRatioPercent,
                    1e-6
                )
                assertEquals(
                    "Trial $trial: fixedRatio + variableRatio must equal expenseIncomeRatio",
                    summary.expenseIncomeRatioPercent,
                    summary.fixedExpenseIncomeRatioPercent + summary.variableExpenseIncomeRatioPercent,
                    1e-6
                )
            } else {
                assertEquals(0.0, summary.savingsRatePercent, 0.0)
                assertEquals(0.0, summary.expenseIncomeRatioPercent, 0.0)
            }
        }
    }

    @Test
    fun budgetProgress_remainingPercentAndNoDoubleCountingHold() {
        val rng = Random(101)
        val calc = BudgetProgressCalculator()
        val parentIds = defaultCategories.filter { it.type == "EXPENSE" && it.parentId == null }.map { it.id }

        repeat(50) {
            val budgets = parentIds.take(3).mapIndexed { i, pid ->
                BudgetEntity("b_$i", pid, if (i == 0 && rng.nextInt(5) == 0) 0L else rng.nextLong(1_000L, 100_000L), true)
            }
            val txs = List(rng.nextInt(0, 15)) { idx ->
                TransactionEntity(
                    id = idx.toLong() + 1L,
                    type = "EXPENSE",
                    amountCents = rng.nextLong(100L, 50_000L),
                    yearMonth = 202611,
                    epochDay = 20760L,
                    categoryId = expenseCatIds[rng.nextInt(expenseCatIds.size)],
                    contextTag = "CASA",
                    merchant = "M$idx",
                    paymentMethod = "CARD",
                    isFixed = false
                )
            }

            val report = calc.calculate(budgets, txs, defaultCategories)
            assertEquals(budgets.sumOf { it.limitCents }, report.totalLimitCents)
            assertTrue("Covered spend cannot exceed total month spend", report.totalSpentCents <= txs.sumOf { it.amountCents })

            for (item in report.items) {
                assertEquals(item.limitCents - item.spentCents, item.remainingCents)
                assertTrue(item.percentUsed.isFinite() && item.percentUsed >= 0.0)
                if (item.limitCents <= 0L) {
                    assertEquals(0.0, item.percentUsed, 0.0)
                } else {
                    assertEquals((item.spentCents.toDouble() / item.limitCents.toDouble()) * 100.0, item.percentUsed, 1e-6)
                }
                when {
                    item.percentUsed >= 100.0 -> assertEquals(BudgetStatus.EXCEEDED, item.status)
                    item.percentUsed >= 80.0 -> assertEquals(BudgetStatus.WARNING, item.status)
                    else -> assertEquals(BudgetStatus.OK, item.status)
                }
            }
        }
    }

    @Test
    fun goalProgress_zeroTargetAndProjectionInvariantsHold() {
        val calc = GoalProgressCalculator()
        val zeroGoal = GoalEntity("g0", "Zero", 0L, 202601, 202612, false)
        val p0 = calc.calculate(zeroGoal, emptyList(), 202606)
        assertEquals(0.0, p0.percentComplete, 0.0)
        assertNull(p0.projectedMonthsToComplete)
        assertEquals(false, p0.onTrack)

        val rng = Random(202)
        repeat(40) {
            val target = rng.nextLong(10_000L, 500_000L)
            val goal = GoalEntity("g1", "Fundo", target, 202601, 202612, false)
            val txs = (1..6).map { month ->
                TransactionEntity(
                    id = month.toLong(),
                    type = if (rng.nextInt(4) == 0) "EXPENSE" else "INCOME",
                    amountCents = rng.nextLong(5_000L, 80_000L),
                    yearMonth = 202600 + month,
                    epochDay = LocalDate.of(2026, month, 10).toEpochDay(),
                    categoryId = "inc_base_salary",
                    contextTag = "CASA",
                    merchant = "M",
                    paymentMethod = "TRANSFER",
                    isFixed = false
                )
            }
            val progress = calc.calculate(goal, txs, 202606)
            assertTrue(progress.percentComplete.isFinite() && progress.percentComplete >= 0.0)
            if (progress.averageMonthlySavingsCents <= 0L) {
                assertNull(progress.projectedMonthsToComplete)
                assertEquals(false, progress.onTrack)
            } else if (progress.accumulatedSavingsCents >= target) {
                assertEquals(0L, progress.projectedMonthsToComplete)
                assertEquals(true, progress.onTrack)
            }
        }
    }

    @Test
    fun investmentPortfolio_profitLossAndAllocationSumTo100Percent() {
        val rng = Random(303)
        val calc = InvestmentPortfolioCalculator()
        val types = listOf("ETF", "ACOES", "PPR", "CRIPTO", "OBRIGACOES")

        repeat(50) {
            val assets = List(rng.nextInt(1, 10)) { idx ->
                InvestmentAssetEntity(
                    id = "a_$idx",
                    name = "Asset $idx",
                    type = types[rng.nextInt(types.size)],
                    institution = "XTB",
                    investedCents = rng.nextLong(0L, 500_000L),
                    currentValueCents = rng.nextLong(1L, 700_000L),
                    monthlyContributionCents = rng.nextLong(0L, 50_000L),
                    targetCents = null,
                    notes = "",
                    lastUpdatedEpochDay = 20760L,
                    archived = idx == 0 && rng.nextBoolean()
                )
            }

            val summary = calc.calculate(assets)
            val active = assets.filter { !it.archived }
            assertEquals(active.sumOf { it.investedCents }, summary.totalInvestedCents)
            assertEquals(active.sumOf { it.currentValueCents }, summary.totalCurrentValueCents)
            assertEquals(summary.totalCurrentValueCents - summary.totalInvestedCents, summary.totalProfitLossCents)
            assertTrue(summary.totalProfitLossPercentage.isFinite())

            if (summary.totalCurrentValueCents > 0L && summary.allocations.isNotEmpty()) {
                assertEquals(summary.totalCurrentValueCents, summary.allocations.sumOf { it.totalValueCents })
                assertEquals(100.0, summary.allocations.sumOf { it.percentage }, 1e-6)
            }
        }
    }

    @Test
    fun comparisonTrendCalendarAndProjection_exactPartitionAndFiniteMath() {
        val rng = Random(404)
        val comp = ComparisonCalculator()
        val trend = TrendCalculator()
        val cal = CalendarAggregator()
        val proj = MonthProjectionCalculator()

        val ym = 202402
        val feb = YearMonth.of(2024, 2)
        val monthTxs = List(30) { idx ->
            val isInc = idx % 5 == 0
            TransactionEntity(
                id = idx.toLong() + 1L,
                type = if (isInc) "INCOME" else "EXPENSE",
                amountCents = rng.nextLong(100L, 40_000L),
                yearMonth = ym,
                epochDay = feb.atDay(rng.nextInt(1, feb.lengthOfMonth() + 1)).toEpochDay(),
                categoryId = if (isInc) "inc_base_salary" else expenseCatIds[rng.nextInt(expenseCatIds.size)],
                contextTag = "CASA",
                merchant = "M$idx",
                paymentMethod = "CARD",
                isFixed = false
            )
        }

        val days = cal.aggregate(ym, monthTxs, feb.atDay(15).toEpochDay())
        assertEquals(29, days.size)
        val monthExpenses = monthTxs.filter { it.type == "EXPENSE" }
        assertEquals(monthExpenses.sumOf { it.amountCents }, days.sumOf { it.expenseCents })
        assertEquals(monthExpenses.size, days.sumOf { it.transactionCount })

        val endOfMonthProj = proj.calculate(monthTxs, ym, feb.atDay(29).toEpochDay())
        assertEquals(monthExpenses.sumOf { it.amountCents }, endOfMonthProj.projectedMonthEndExpenseCents)
        assertEquals(
            monthTxs.filter { it.type == "INCOME" }.sumOf { it.amountCents } - endOfMonthProj.projectedMonthEndExpenseCents,
            endOfMonthProj.projectedRemainingCents
        )
        assertTrue(endOfMonthProj.projectedSavingsRatePercent.isFinite())

        val comparison = comp.calculateMonthComparison(monthTxs, emptyList(), defaultCategories)
        assertNull(comparison.expenseDeltaPercent)
        assertNull(comparison.incomeDeltaPercent)
        assertEquals(comparison.currentExpenseCents, comparison.categoryDeltas.sumOf { it.currentCents })

        val series = trend.calculateSavingsRateSeries(2024, monthTxs)
        assertEquals(12, series.size)
        assertTrue(series.all { it.savingsRatePercent.isFinite() })
    }

    @Test
    fun calculatorNumpad_exactCentsAdditionAndMalformedInputSafety() {
        val rng = Random(505)
        repeat(100) {
            val aCents = rng.nextLong(0L, 500_000L)
            val bCents = rng.nextLong(0L, 500_000L)
            val aStr = "${aCents / 100},${"%02d".format(aCents % 100)}"
            val bStr = "${bCents / 100},${"%02d".format(bCents % 100)}"

            val evalAB = CalculatorNumpadEvaluator().apply { setRaw("$aStr+$bStr") }
            val evalBA = CalculatorNumpadEvaluator().apply { setRaw("$bStr+$aStr") }

            assertEquals(aCents + bCents, evalAB.evaluateToCents())
            assertEquals(evalAB.evaluateToCents(), evalBA.evaluateToCents())
        }

        for (malformed in listOf("", "+++", ",,,", "0,00", "+12,50+", "abc12,34def")) {
            val ev = CalculatorNumpadEvaluator().apply { setRaw(malformed) }
            assertTrue(ev.evaluateToCents() >= 0L)
        }
    }
}
