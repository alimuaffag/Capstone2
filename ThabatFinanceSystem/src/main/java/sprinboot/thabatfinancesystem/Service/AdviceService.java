package sprinboot.thabatfinancesystem.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sprinboot.thabatfinancesystem.Model.User;

// === NEW MODEL imports (عدّل المسارات حسب مشروعك) ===
import sprinboot.thabatfinancesystem.Model.ExpenseBudget;
import sprinboot.thabatfinancesystem.Model.SavingBudget;
import sprinboot.thabatfinancesystem.Model.ExpenseTransaction;
import sprinboot.thabatfinancesystem.Model.SavingTransaction;

// === LEGACY (إن كنت ما زلت تستخدمها في أماكن أخرى) ===
// import sprinboot.thabatfinancesystem.Model.Budget;
// import sprinboot.thabatfinancesystem.Model.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdviceService {

    // Services — عدّل التواقيع/الأسماء حسب عندك
    private final UserService userService;

    // NEW MODEL services
    private final ExpenseTransactionService expenseTransactionService;
    private final SavingTransactionService savingTransactionService;
    private final ExpenseBudgetService expenseBudgetService;
    private final SavingBudgetService savingBudgetService;

    private final OpenAiService openAiService;

    // Inject a Clock for testability & to force Asia/Riyadh zone
    private final Clock clock = Clock.system(ZoneId.of("Asia/Riyadh"));

    // ---------------------- Public APIs ----------------------

    /**
     * Generates concise, Saudi-focused advice text for THIS month & goals.
     * Works with the NEW model (separate expense/saving budgets & transactions).
     */
    public String getSimpleAdviceText(Integer userId) {
        final User user = userService.getUserById(userId);

        // Dates (Asia/Riyadh)
        LocalDate today = LocalDate.now(clock);
        YearMonth ym = YearMonth.from(today);
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();

        // Pull NEW model transactions
        List<ExpenseTransaction> allExpenseTx = safe(expenseTransactionService.getTransactionsByUserId(userId));
        List<SavingTransaction> allSavingTx  = safe(savingTransactionService.getTransactionsByUserId(userId));

        // Filter THIS month
        List<ExpenseTransaction> monthExpenseTx = allExpenseTx.stream()
                .filter(t -> t.getCreatedDate() != null
                        && !t.getCreatedDate().isBefore(monthStart)
                        && !t.getCreatedDate().isAfter(monthEnd))
                .toList();

        List<SavingTransaction> monthSavingTx = allSavingTx.stream()
                .filter(t -> t.getCreatedDate() != null
                        && !t.getCreatedDate().isBefore(monthStart)
                        && !t.getCreatedDate().isAfter(monthEnd))
                .toList();

        // Last 10 combined (for context table) — نعرض أحدث 10 من (مصروف + ادخار)
        List<TxView> last10 = mergeAndSortLimit(allExpenseTx, allSavingTx, 10);

        // Hydrate budgets for the transactions we'll show
        Map<String, String> budgetNameByKey = hydrateBudgetNamesFor(last10);

        // Totals THIS month
        BigDecimal expenses = monthExpenseTx.stream()
                .map(ExpenseTransaction::getAmount)
                .map(AdviceService::nzBD)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Deposits (income) — قابلة للتعديل حسب موديلك
        BigDecimal deposits = computeMonthlyDeposits(userId, monthStart, monthEnd);

        BigDecimal net = deposits.subtract(expenses);

        // Avg daily spend within elapsed days of this month
        int elapsedDays = Math.max(1, today.getDayOfMonth());
        BigDecimal avgDailySpend = expenses
                .divide(new BigDecimal(elapsedDays), 2, RoundingMode.HALF_UP);

        // Top expense BUDGET (this month)
        Map<Integer, BigDecimal> expenseByBudget = monthExpenseTx.stream()
                .collect(Collectors.groupingBy(
                        ExpenseTransaction::getBudgetId,
                        Collectors.mapping(
                                ExpenseTransaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, AdviceService::nzBD, BigDecimal::add)
                        )
                ));

        String topExpenseBudgetName = expenseByBudget.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> budgetNameByKey.getOrDefault(key("expense", e.getKey()), "Budget#" + e.getKey()))
                .orElse("(none)");

        // Primary goal (prefer saving budget with largest remaining gap)
        String primaryGoal = derivePrimaryGoalFromSavingBudgets(userId, expenses);

        // Budget progress (for budgets that appear in last10)
        String budgetProgressText = buildBudgetProgressTextFromNewModel(userId, ym, monthExpenseTx, last10);

        // Render last10 lines (date | budgetName | amount | kind)
        String txLines = last10.isEmpty() ? "(no transactions)" :
                last10.stream()
                        .map(t -> String.format("%s | %s | %s | %s",
                                fmtDate(t.date()),
                                budgetNameByKey.getOrDefault(t.budgetKey(), t.budgetKey()),
                                sar(t.amount()),
                                t.kind().label))
                        .collect(Collectors.joining("\n"));

        // -------- Prompt (Saudi-focused, goal-first) --------
        String prompt = """
                You are a results-driven personal finance coach for a user in Saudi Arabia.
                Your TOP priority: help the user hit their goal quickly, using ONLY the data below.
                Be bold, practical, and specific. Keep bullets short. Amounts in SAR. No emojis.

                RULES FOR LOGIC
                - Tie every action to the Primary Goal.
                - Use the provided context (remaining days, available amount, suggested daily cap).
                - Do not suggest category limits that exceed what’s realistically available this month.
                - Include a short “why” after each tip (one clause).
                - Keep totals plausible vs deposits, expenses, and balance.

                USER INFO
                - Name: %s
                - Current Balance: %s SAR
                - Primary Goal: %s

                THIS MONTH SNAPSHOT
                - Total Deposits: %s SAR
                - Total Expenses: %s SAR
                - Net Flow: %s SAR
                - Average Daily Spend: %s SAR/day
                - Top Expense Category: %s

                BUDGET PROGRESS & CONTEXT
                %s

                RECENT TRANSACTIONS (date | budget | amount | type)
                %s

                Output format (exactly these sections):
                1) Verdict — one line stating if the monthly trend helps or harms the goal (and why).
                2) Actions (3 bullets): concrete trims THIS month with SAR caps + short “why”.
                3) Budget Tweaks (2 bullets): budgets by name with firm SAR limits.
                4) Next Month Target (1 bullet): exact SAR + steps (tie to goal).
                5) Red Flag (1 bullet): the biggest blocker if not fixed now.
                """.formatted(
                nullSafe(user.getName()),
                sar(nzBD(user.getBalance())),
                primaryGoal,
                sar(deposits),
                sar(expenses),
                sar(net),
                sar(avgDailySpend),
                topExpenseBudgetName,
                budgetProgressText,
                txLines
        );

        return openAiService.generate(prompt);
    }

    /**
     * Next-month forecast card (JSON pretty string).
     * Uses ONLY expense transactions to predict spending.
     */
    public String getNextMonthForecastCard(Integer userId) {
        // Pull expenses only
        List<ExpenseTransaction> expenses = safe(expenseTransactionService.getTransactionsByUserId(userId))
                .stream().filter(t -> t.getCreatedDate() != null).toList();

        LocalDate now = LocalDate.now(clock);
        YearMonth m1 = YearMonth.from(now).minusMonths(1); // last month
        YearMonth m2 = m1.minusMonths(1);
        YearMonth m3 = m2.minusMonths(1);                  // <-- bug fix (كان m1.minusMonths(1))

        BigDecimal e1 = monthSum(expenses, m1);
        BigDecimal e2 = monthSum(expenses, m2);
        BigDecimal e3 = monthSum(expenses, m3);

        // Weighted Moving Average (60/30/10)
        BigDecimal predictedTotal = wma(e1, e2, e3, 0.6, 0.3, 0.1).setScale(0, RoundingMode.HALF_UP);

        // Rising category (compare m1 vs avg(m2,m3))
        Map<Integer, BigDecimal> byBudgetM1 = monthlyByBudget(expenses, m1);
        Map<Integer, BigDecimal> byBudgetM2 = monthlyByBudget(expenses, m2);
        Map<Integer, BigDecimal> byBudgetM3 = monthlyByBudget(expenses, m3);

        String risingBudget = "None";
        BigDecimal bestDelta = BigDecimal.ZERO;

        for (var entry : byBudgetM1.entrySet()) {
            Integer bid = entry.getKey();
            BigDecimal v1 = entry.getValue();
            BigDecimal baseline = avg(byBudgetM2.getOrDefault(bid, BigDecimal.ZERO),
                    byBudgetM3.getOrDefault(bid, BigDecimal.ZERO));
            BigDecimal delta = v1.subtract(baseline);
            if (delta.compareTo(bestDelta) > 0) {
                bestDelta = delta;
                var b = safeGetExpenseBudget(bid);
                risingBudget = budgetName(b, bid);
            }
        }

        // Over-budget risk (per expense budget)
        ObjectMapper om = new ObjectMapper();
        ArrayNode risks = om.createArrayNode();

        Set<Integer> allBudgetIds = new HashSet<>();
        allBudgetIds.addAll(byBudgetM1.keySet());
        allBudgetIds.addAll(byBudgetM2.keySet());
        allBudgetIds.addAll(byBudgetM3.keySet());

        for (Integer bid : allBudgetIds) {
            BigDecimal b1 = byBudgetM1.getOrDefault(bid, BigDecimal.ZERO);
            BigDecimal b2 = byBudgetM2.getOrDefault(bid, BigDecimal.ZERO);
            BigDecimal b3 = byBudgetM3.getOrDefault(bid, BigDecimal.ZERO);

            BigDecimal predictedBudget = wma(b1, b2, b3, 0.6, 0.3, 0.1);

            ExpenseBudget b = safeGetExpenseBudget(bid);
            if (b != null) {
                BigDecimal target = nzBD(b.getTotalLimit());
                if (target.compareTo(BigDecimal.ZERO) > 0 && predictedBudget.compareTo(target) > 0) {
                    ObjectNode r = om.createObjectNode();
                    r.put("budgetName", budgetName(b, bid));
                    r.put("predicted", sar(predictedBudget.setScale(0, RoundingMode.HALF_UP)));
                    r.put("target", sar(target.setScale(0, RoundingMode.HALF_UP)));
                    BigDecimal pct = predictedBudget
                            .divide(target, 3, RoundingMode.HALF_UP)
                            .multiply(new BigDecimal("100"));
                    r.put("pct", pct.setScale(1, RoundingMode.HALF_UP).toPlainString());
                    risks.add(r);
                }
            }
        }
        boolean likelyOverBudget = risks.size() > 0;

        // Simple caps (daily/weekly) for next month
        YearMonth nextMonth = YearMonth.from(now).plusMonths(1);
        int days = nextMonth.lengthOfMonth();
        BigDecimal dailyCap = days > 0
                ? predictedTotal.divide(new BigDecimal(days), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal weeklyCap = predictedTotal
                .divide(new BigDecimal("4"), 0, RoundingMode.HALF_UP);

        // Build readable card
        ObjectNode root = om.createObjectNode();
        root.put("title", "Next Month Spending Forecast");
        root.put("summary", "Expected spending: " + sar(predictedTotal) + " SAR.");
        root.put("focus", "Watch the '" + risingBudget + "' category — likely to rise.");

        if (likelyOverBudget) {
            var r0 = risks.get(0);
            String riskLine = String.format(
                    "May exceed '%s' budget: limit %s, forecast %s (%s%%).",
                    r0.get("budgetName").asText(),
                    r0.get("target").asText(),
                    r0.get("predicted").asText(),
                    r0.get("pct").asText()
            );
            root.put("risk", riskLine);
        } else {
            root.put("risk", "No clear signs of budget overrun.");
        }

        ObjectNode caps = om.createObjectNode();
        caps.put("daily", dailyCap.toPlainString());
        caps.put("weekly", weeklyCap.toPlainString());
        root.set("suggestedCaps", caps);

        ArrayNode actions = om.createArrayNode();
        if (!"None".equalsIgnoreCase(risingBudget)) {
            actions.add(String.format("Trim '%s' this month; set a firm weekly cap.", risingBudget));
        } else {
            actions.add("Hold variable spending to your weekly cap.");
        }
        actions.add(String.format("Weekly cap (all categories): %s SAR.", sar(weeklyCap)));
        actions.add(likelyOverBudget
                ? "Review fixed bills and cut optional add-ons to avoid overruns."
                : "Stay the course and channel any surplus into savings.");
        root.set("actions", actions);

        ObjectNode meta = om.createObjectNode();
        meta.put("note", "WMA 60/30/10 from the last 3 months — expenses only.");
        meta.put("lastMonth", sar(e1.setScale(0, RoundingMode.HALF_UP)));
        meta.put("prevMonth", sar(e2.setScale(0, RoundingMode.HALF_UP)));
        meta.put("prev2Month", sar(e3.setScale(0, RoundingMode.HALF_UP)));
        root.set("meta", meta);

        try {
            return om.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        } catch (Exception e) {
            return "{\"error\":\"failed to serialize forecast\"}";
        }
    }

    // ---------------------- NEW MODEL Helpers ----------------------

    private Map<String, String> hydrateBudgetNamesFor(List<TxView> txs) {
        Map<String, String> map = new HashMap<>();
        for (TxView t : txs) {
            if (t.budgetId() == null) continue;
            String key = t.budgetKey();
            if (map.containsKey(key)) continue;

            if ("expense".equals(t.kind().bucket)) {
                ExpenseBudget b = safeGetExpenseBudget(t.budgetId());
                map.put(key, budgetName(b, t.budgetId()));
            } else if ("saving".equals(t.kind().bucket)) {
                SavingBudget b = safeGetSavingBudget(t.budgetId());
                map.put(key, budgetName(b, t.budgetId()));
            }
        }
        return map;
    }

    private String buildBudgetProgressTextFromNewModel(
            Integer userId,
            YearMonth ym,
            List<ExpenseTransaction> monthExpenseTx,
            List<TxView> last10
    ) {
        Set<String> seenBudgetKeys = last10.stream()
                .map(TxView::budgetKey)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<String> lines = new ArrayList<>();

        // Expense side
        for (String key : seenBudgetKeys) {
            if (!key.startsWith("expense:")) continue;
            Integer bid = Integer.parseInt(key.split(":")[1]);
            ExpenseBudget b = safeGetExpenseBudget(bid);
            if (b == null) continue;

            BigDecimal target = nzBD(b.getTotalLimit());
            BigDecimal spentMonth = monthExpenseTx.stream()
                    .filter(t -> Objects.equals(t.getBudgetId(), bid))
                    .map(ExpenseTransaction::getAmount)
                    .map(AdviceService::nzBD)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal pct = pct(spentMonth, target);
            lines.add(String.format("Expense '%s': %s%% of limit used this month (%s / %s), notify at %s%%",
                    budgetName(b, bid),
                    fmt1(pct),
                    sar(spentMonth),
                    sar(target),
                    fmt1(normalizePctBD(b.getPercentegeToNotify()))
            ));
        }

        // Saving side
        // نعرض تقدم الميزانيات الادخارية (current vs target)
        List<SavingBudget> savingBudgets = safe(savingBudgetService.getSavingBudgetByUserId(userId));
        for (SavingBudget b : savingBudgets) {
            Integer bid = b.getId();
            BigDecimal target = nzBD(b.getTargetAmount());
            BigDecimal current = nzBD(b.getSavedAmount());
            BigDecimal pct = pct(current, target);
            lines.add(String.format("Saving '%s': %s%% of target (%s / %s), notify at %s%%",
                    budgetName(b, bid),
                    fmt1(pct),
                    sar(current),
                    sar(target),
                    fmt1(normalizePctBD(b.getPercentegeToNotify()))
            ));
        }

        return lines.isEmpty() ? "(no budgets referenced in recent activity)" : String.join("\n", lines);
    }

    private BigDecimal computeMonthlyDeposits(Integer userId, LocalDate start, LocalDate end) {
        // 1) لو عندك دخل منفصل:
//        if (incomeTransactionServiceOptional.isPresent()) {
//            List<IncomeTransaction> incomes = safe(
//                    incomeTransactionServiceOptional.get().getTransactionsByUserId(userId)
//            );
//            return incomes.stream()
//                    .filter(t -> t.getCreatedDate() != null
//                            && !t.getCreatedDate().isBefore(start)
//                            && !t.getCreatedDate().isAfter(end))
//                    .map(IncomeTransaction::getAmount)
//                    .map(AdviceService::nzBD)
//                    .reduce(BigDecimal.ZERO, BigDecimal::add);
//        }

        // 2) بدون دخل منفصل: تعتبر 0 مؤقتاً (بدّلها لو عندك مصدر آخر)
        return BigDecimal.ZERO;
    }

    private static List<TxView> mergeAndSortLimit(
            List<ExpenseTransaction> expenseTx,
            List<SavingTransaction> savingTx,
            int limit
    ) {
        List<TxView> merged = new ArrayList<>();
        for (ExpenseTransaction t : expenseTx) {
            if (t.getCreatedDate() == null) continue;
            merged.add(new TxView(
                    t.getCreatedDate(),
                    nzBD(t.getAmount()),
                    new Kind("expense", "expense"),
                    t.getBudgetId() == null ? null : "expense:" + t.getBudgetId(),
                    t.getBudgetId()
            ));
        }
        for (SavingTransaction t : savingTx) {
            if (t.getCreatedDate() == null) continue;
            merged.add(new TxView(
                    t.getCreatedDate(),
                    nzBD(t.getAmount()),
                    new Kind("saving", "saving"),
                    t.getBudgetId() == null ? null : "saving:" + t.getBudgetId(),
                    t.getBudgetId()
            ));
        }

        merged.sort(Comparator.comparing(TxView::date).reversed());
        return merged.stream().limit(limit).toList();
    }

    // ---------------------- Forecast helpers ----------------------

    private BigDecimal monthSum(List<ExpenseTransaction> expenses, YearMonth ym) {
        return expenses.stream()
                .filter(t -> t.getCreatedDate() != null && YearMonth.from(t.getCreatedDate()).equals(ym))
                .map(ExpenseTransaction::getAmount)
                .map(AdviceService::nzBD)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<Integer, BigDecimal> monthlyByBudget(List<ExpenseTransaction> expenses, YearMonth ym) {
        return expenses.stream()
                .filter(t -> t.getCreatedDate() != null && YearMonth.from(t.getCreatedDate()).equals(ym))
                .collect(Collectors.groupingBy(
                        ExpenseTransaction::getBudgetId,
                        Collectors.mapping(
                                ExpenseTransaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, AdviceService::nzBD, BigDecimal::add)
                        )
                ));
    }

    // ---------------------- Safe getters ----------------------

    private ExpenseBudget safeGetExpenseBudget(Integer bid) {
        try { return expenseBudgetService.getExpenseBudgetById(bid); }
        catch (Exception e) { return null; }
    }

    private SavingBudget safeGetSavingBudget(Integer bid) {
        try { return savingBudgetService.getSavingBudgetById(bid); }
        catch (Exception e) { return null; }
    }

    // ---------------------- Formatting & math ----------------------

    private static BigDecimal nzBD(Double d) {
        return d == null ? BigDecimal.ZERO : BigDecimal.valueOf(d);
    }
    private static BigDecimal nzBD(BigDecimal d) {
        return d == null ? BigDecimal.ZERO : d;
    }

    private static BigDecimal normalizePctBD(Double p) {
        if (p == null) return BigDecimal.ZERO;
        BigDecimal bd = BigDecimal.valueOf(p);
        // Accept 0..1 or 0..100 -> return 0..100
        return bd.compareTo(BigDecimal.ONE) <= 0 ? bd.multiply(BigDecimal.valueOf(100)) : bd;
    }

    private static BigDecimal pct(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return part.multiply(BigDecimal.valueOf(100))
                .divide(whole, 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal avg(BigDecimal a, BigDecimal b) {
        return a.add(b).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal wma(BigDecimal a, BigDecimal b, BigDecimal c, double w1, double w2, double w3) {
        return a.multiply(BigDecimal.valueOf(w1))
                .add(b.multiply(BigDecimal.valueOf(w2)))
                .add(c.multiply(BigDecimal.valueOf(w3)));
    }

    private static String sar(BigDecimal bd) {
        // Keep as plain number (no currency symbol) + thousands sep
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(2);
        nf.setMinimumFractionDigits(bd.scale() > 0 ? Math.min(2, bd.scale()) : 0);
        return nf.format(bd);
    }

    private static String fmt1(BigDecimal bd) {
        return bd.setScale(1, RoundingMode.HALF_UP).toPlainString();
    }

    private static String fmtDate(LocalDate d) {
        return d == null ? "" : d.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String nullSafe(String s) { return (s == null || s.isBlank()) ? "User" : s; }

    private static String budgetName(ExpenseBudget b, Integer idFallback) {
        if (b == null || b.getTitle() == null || b.getTitle().isBlank()) return "Budget#" + idFallback;
        return b.getTitle();
    }
    private static String budgetName(SavingBudget b, Integer idFallback) {
        if (b == null || b.getGoalName() == null || b.getGoalName().isBlank()) return "Budget#" + idFallback;
        return b.getGoalName();
    }

    private static String key(String bucket, Integer id) { return bucket + ":" + id; }

    // ---------------------- Goal derivation (NEW model) ----------------------

    private String derivePrimaryGoalFromSavingBudgets(Integer userId, BigDecimal monthExpenses) {
        List<SavingBudget> savings = safe(savingBudgetService.getSavingBudgetByUserId(userId));
        Optional<SavingBudget> best = savings.stream()
                .max(Comparator.comparing(b -> gap(nzBD(b.getTargetAmount()), nzBD(b.getSavedAmount()))));

        if (best.isPresent()) {
            SavingBudget b = best.get();
            BigDecimal gap = gap(nzBD(b.getTargetAmount()), nzBD(b.getSavedAmount())).max(BigDecimal.ZERO);
            return "Reach saving target '" + budgetName(b, b.getId()) + "' (gap: " + sar(gap.setScale(0, RoundingMode.HALF_UP)) + " SAR)";
        }

        // Fallback: emergency fund ≈ 1x current monthly expenses (rounded)
        BigDecimal emergencyTarget = monthExpenses.setScale(0, RoundingMode.HALF_UP).max(new BigDecimal("1000"));
        return "Build emergency fund ≈ " + sar(emergencyTarget) + " SAR (≈ one month of expenses)";
    }

    private static BigDecimal gap(BigDecimal target, BigDecimal current) {
        return target.subtract(current);
    }

    // ---------------------- Small value object ----------------------

    private record Kind(String bucket, String label) {} // bucket: "expense" | "saving"

    private record TxView(
            LocalDate date,
            BigDecimal amount,
            Kind kind,
            String budgetKey, // e.g., "expense:12" or "saving:3"
            Integer budgetId
    ) {}

}
