export const title = "Finflow — Financial Ledger & Wealth Conservation";

export const state = (v) => {
  if (v.steps === 0) return "Empty Ledger";
  if (v.portfolioValue > 0) return v.marketGain !== 0 ? "Ledger + Invested (Market Moved)" : "Ledger + Invested";
  if (v.catARefund > 0) return "Ledger + Linked Refund";
  return "Ledger Active";
};

export const step = (action) => {
  const map = {
    AddIncome: "add income",
    AddExpenseCatA: "add expense (Cat A)",
    AddExpenseCatB: "add expense (Cat B)",
    AddLinkedRefundCatA: "link refund (Cat A)",
    TransferToInvestment: "transfer cash -> investment",
    MarketValuationChange: "market valuation update",
    Done: null,
  };
  return map[action] ?? action;
};
