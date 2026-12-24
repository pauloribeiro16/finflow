---- MODULE FinancialLedgerConservation ----
(*
 * Formal TLA+ model of Finflow's Accounting & Wealth Conservation Invariants.
 *
 * Code covered:
 *   - app/src/main/kotlin/com/financas/app/domain/usecase/MonthlyAnalyticsCalculator.kt
 *   - app/src/main/kotlin/com/financas/app/domain/usecase/NetExpenseCalculator.kt
 *   - app/src/main/kotlin/com/financas/app/domain/usecase/InvestmentPortfolioCalculator.kt
 *   - app/src/main/kotlin/com/financas/app/domain/usecase/InvestmentTransferRules.kt
 *)

EXTENDS Integers

CONSTANTS MAX_STEPS

VARIABLES
    steps,
    regularIncome,   \* Total regular INCOME (non-refund)
    catAGross,       \* Gross EXPENSE in Category A
    catARefund,      \* Linked refund attached to Category A
    catBGross,       \* Gross EXPENSE in Category B
    cashTransferred, \* Cash moved into investment portfolio
    portfolioValue,  \* Current valuation of investment portfolio
    marketGain       \* Unrealized market gain/loss on portfolio

vars == <<steps, regularIncome, catAGross, catARefund, catBGross, cashTransferred, portfolioValue, marketGain>>

Max(a, b) == IF a >= b THEN a ELSE b

CatAEffective == Max(0, catAGross - catARefund)
CatBEffective == catBGross
EffectiveExpense == CatAEffective + CatBEffective
NetSavings == regularIncome - EffectiveExpense
CashBalance == NetSavings - cashTransferred
NetWorth == CashBalance + portfolioValue

Init ==
    /\ steps = 0
    /\ regularIncome = 0
    /\ catAGross = 0
    /\ catARefund = 0
    /\ catBGross = 0
    /\ cashTransferred = 0
    /\ portfolioValue = 0
    /\ marketGain = 0

AddIncome ==
    /\ steps < MAX_STEPS
    /\ regularIncome' = regularIncome + 10
    /\ steps' = steps + 1
    /\ UNCHANGED <<catAGross, catARefund, catBGross, cashTransferred, portfolioValue, marketGain>>

AddExpenseCatA ==
    /\ steps < MAX_STEPS
    /\ catAGross' = catAGross + 4
    /\ steps' = steps + 1
    /\ UNCHANGED <<regularIncome, catARefund, catBGross, cashTransferred, portfolioValue, marketGain>>

AddExpenseCatB ==
    /\ steps < MAX_STEPS
    /\ catBGross' = catBGross + 3
    /\ steps' = steps + 1
    /\ UNCHANGED <<regularIncome, catAGross, catARefund, cashTransferred, portfolioValue, marketGain>>

(* Linked refund on Category A — even if refund exceeds gross, effective expense clamps to 0 *)
AddLinkedRefundCatA ==
    /\ steps < MAX_STEPS
    /\ catAGross > 0
    /\ catARefund' = catARefund + 3
    /\ steps' = steps + 1
    /\ UNCHANGED <<regularIncome, catAGross, catBGross, cashTransferred, portfolioValue, marketGain>>

(* Transfer cash into investment portfolio: cash decreases, portfolio increases by same amount *)
TransferToInvestment ==
    /\ steps < MAX_STEPS
    /\ CashBalance >= 5
    /\ cashTransferred' = cashTransferred + 5
    /\ portfolioValue' = portfolioValue + 5
    /\ steps' = steps + 1
    /\ UNCHANGED <<regularIncome, catAGross, catARefund, catBGross, marketGain>>

(* Market valuation change updates portfolioValue and marketGain equally *)
MarketValuationChange ==
    /\ steps < MAX_STEPS
    /\ portfolioValue > 0
    /\ \E delta \in {-2, 2} :
        /\ portfolioValue + delta >= 0
        /\ portfolioValue' = portfolioValue + delta
        /\ marketGain' = marketGain + delta
    /\ steps' = steps + 1
    /\ UNCHANGED <<regularIncome, catAGross, catARefund, catBGross, cashTransferred>>

Done ==
    /\ steps = MAX_STEPS
    /\ UNCHANGED vars

Next ==
    \/ AddIncome
    \/ AddExpenseCatA
    \/ AddExpenseCatB
    \/ AddLinkedRefundCatA
    \/ TransferToInvestment
    \/ MarketValuationChange
    \/ Done

Spec == Init /\ [][Next]_vars

(* --- Accounting & Wealth Conservation Invariants --- *)

SavingsConservation ==
    NetSavings = regularIncome - EffectiveExpense

EffectiveExpenseNonNegative ==
    EffectiveExpense >= 0 /\ CatAEffective >= 0 /\ CatBEffective >= 0

CategoryPartitionMatchesTotal ==
    CatAEffective + CatBEffective = EffectiveExpense

PortfolioProfitConservation ==
    portfolioValue - cashTransferred = marketGain

WealthConservation ==
    NetWorth = NetSavings + marketGain

====
