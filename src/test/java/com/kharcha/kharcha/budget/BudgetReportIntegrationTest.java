package com.kharcha.kharcha.budget;

import com.kharcha.kharcha.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BudgetReportIntegrationTest extends IntegrationTestBase {

    @Test
    void budgetStatusComparesSpendingWithTheLimit() throws Exception {
        Session s = signUpAndLogin("a@example.com");
        long food = categoryId(s, "Food & Dining");
        long transport = categoryId(s, "Transport");

        mvc.perform(withAuth(postJson("/api/v1/budgets",
                "{\"categoryId\":%d,\"limitMinor\":500000}".formatted(food)), s)).andExpect(status().isCreated());
        mvc.perform(withAuth(postJson("/api/v1/budgets",
                "{\"categoryId\":%d,\"limitMinor\":400000}".formatted(food)), s)).andExpect(status().isConflict());
        mvc.perform(withAuth(postJson("/api/v1/budgets", "{\"limitMinor\":2000000}"), s))
                .andExpect(status().isCreated());                                   // overall budget

        createExpense(s, expenseJson(300000, food, null, "2026-12-05T10:00:00Z"));
        createExpense(s, expenseJson(250000, food, null, "2026-12-06T10:00:00Z"));
        createExpense(s, expenseJson(100000, transport, null, "2026-12-07T10:00:00Z"));
        createExpense(s, expenseJson(999999, food, null, "2026-11-20T10:00:00Z"));  // other month: ignored

        mvc.perform(withAuth(get("/api/v1/budgets/status")
                        .param("month", "2026-12").param("zone", "Asia/Kolkata"), s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.categoryId==%d)].spentMinor".formatted(food)).value(550000))
                .andExpect(jsonPath("$[?(@.categoryId==%d)].overBudget".formatted(food)).value(true))
                .andExpect(jsonPath("$[?(@.categoryId==%d)].percentUsed".formatted(food)).value(110))
                .andExpect(jsonPath("$[?(@.categoryId==null)].spentMinor").value(650000))
                .andExpect(jsonPath("$[?(@.categoryId==null)].overBudget").value(false));
    }

    @Test
    void budgetsBelongToTheirOwner() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        Session b = signUpAndLogin("b@example.com");
        mvc.perform(withAuth(postJson("/api/v1/budgets", "{\"limitMinor\":100000}"), a))
                .andExpect(status().isCreated());

        mvc.perform(withAuth(get("/api/v1/budgets"), b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void dayBucketsFollowTheCallersTimezone() throws Exception {
        Session s = signUpAndLogin("a@example.com");
        // 19:00 UTC on Nov 30 is 00:30 on Dec 1 in India.
        createExpense(s, expenseJson(100000, null, null, "2026-11-30T19:00:00Z"));

        mvc.perform(withAuth(get("/api/v1/reports/daily")
                        .param("month", "2026-12").param("zone", "Asia/Kolkata"), s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points.length()").value(31))                 // zero-filled
                .andExpect(jsonPath("$.points[0].label").value("2026-12-01"))
                .andExpect(jsonPath("$.points[0].totalMinor").value(100000));

        mvc.perform(withAuth(get("/api/v1/reports/daily").param("month", "2026-12"), s))
                .andExpect(jsonPath("$.points[0].totalMinor").value(0));            // UTC: still November

        mvc.perform(withAuth(get("/api/v1/reports/daily").param("month", "2026-11"), s))
                .andExpect(jsonPath("$.points[29].label").value("2026-11-30"))
                .andExpect(jsonPath("$.points[29].totalMinor").value(100000));
    }

    @Test
    void summaryTotalsAndSplitsByCategory() throws Exception {
        Session s = signUpAndLogin("a@example.com");
        long food = categoryId(s, "Food & Dining");
        long transport = categoryId(s, "Transport");
        createExpense(s, expenseJson(300000, food, null, "2026-12-05T10:00:00Z"));
        createExpense(s, expenseJson(100000, transport, null, "2026-12-07T10:00:00Z"));

        mvc.perform(withAuth(get("/api/v1/reports/summary").param("month", "2026-12"), s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMinor").value(400000))
                .andExpect(jsonPath("$.previousMonthTotalMinor").value(0))
                .andExpect(jsonPath("$.changePercent").isEmpty())
                .andExpect(jsonPath("$.byCategory[0].categoryName").value("Food & Dining"))
                .andExpect(jsonPath("$.byCategory[0].percentOfTotal").value(75));
    }

    @Test
    void reportsRejectBadParameters() throws Exception {
        Session s = signUpAndLogin("a@example.com");
        mvc.perform(withAuth(get("/api/v1/reports/summary").param("month", "december"), s))
                .andExpect(status().isBadRequest());
        mvc.perform(withAuth(get("/api/v1/reports/summary").param("zone", "+05:30"), s))
                .andExpect(status().isBadRequest());
        mvc.perform(withAuth(get("/api/v1/reports/summary").param("currency", "rupees"), s))
                .andExpect(status().isBadRequest());
    }
}
