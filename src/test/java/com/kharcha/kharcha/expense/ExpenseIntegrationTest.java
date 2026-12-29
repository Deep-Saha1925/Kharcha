package com.kharcha.kharcha.expense;

import com.kharcha.kharcha.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExpenseIntegrationTest extends IntegrationTestBase {

    @Test
    void createReadUpdateDeleteLifecycle() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        long food = categoryId(a, "Food & Dining");

        long id = createExpense(a, expenseJson(45000, food, "Cafe", "2026-12-10T10:00:00Z"));

        mvc.perform(withAuth(get("/api/v1/expenses/" + id), a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(45000))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.categorizationStatus").value("NOT_NEEDED"));

        mvc.perform(withAuth(putJson("/api/v1/expenses/" + id,
                        expenseJson(50000, food, "Cafe", "2026-12-10T10:00:00Z")), a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(50000));

        mvc.perform(withAuth(delete("/api/v1/expenses/" + id), a)).andExpect(status().isNoContent());
        mvc.perform(withAuth(get("/api/v1/expenses/" + id), a)).andExpect(status().isNotFound());
    }

    @Test
    void invalidExpensesAreRejected() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        List<String> bad = List.of(
                "{}",                                                    // amount missing
                "{\"amountMinor\":0}",                                   // not positive
                "{\"amountMinor\":-5}",
                "{\"amountMinor\":100,\"currency\":\"inr\"}",            // must be uppercase
                "{\"amountMinor\":100,\"categoryId\":999999}");          // no such category
        for (String json : bad) {
            mvc.perform(withAuth(postJson("/api/v1/expenses", json), a))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void usersCannotSeeOrTouchEachOthersExpenses() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        Session b = signUpAndLogin("b@example.com");
        long id = createExpense(a, expenseJson(45000, null, null, "2026-12-10T10:00:00Z"));

        // 404 rather than 403, so ids can't be probed
        mvc.perform(withAuth(get("/api/v1/expenses/" + id), b)).andExpect(status().isNotFound());
        mvc.perform(withAuth(putJson("/api/v1/expenses/" + id,
                expenseJson(1, null, null, "2026-12-10T10:00:00Z")), b)).andExpect(status().isNotFound());
        mvc.perform(withAuth(delete("/api/v1/expenses/" + id), b)).andExpect(status().isNotFound());
        mvc.perform(withAuth(get("/api/v1/expenses"), b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // and A's expense is untouched
        mvc.perform(withAuth(get("/api/v1/expenses/" + id), a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(45000));
    }

    @Test
    void customCategoriesArePrivateToTheirOwner() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        Session b = signUpAndLogin("b@example.com");

        String body = "{\"name\":\"Pets\"}";
        mvc.perform(withAuth(postJson("/api/v1/categories", body), a)).andExpect(status().isCreated());
        mvc.perform(withAuth(postJson("/api/v1/categories", "{\"name\":\"pets\"}"), a))
                .andExpect(status().isConflict());                      // same name, any case
        mvc.perform(withAuth(postJson("/api/v1/categories", "{\"name\":\"Groceries\"}"), a))
                .andExpect(status().isConflict());                      // clashes with a default

        mvc.perform(withAuth(get("/api/v1/categories"), b))
                .andExpect(jsonPath("$[?(@.name=='Pets')]").isEmpty());

        long pets = categoryId(a, "Pets");
        mvc.perform(withAuth(postJson("/api/v1/expenses",
                        expenseJson(100, pets, null, "2026-12-10T10:00:00Z")), b))
                .andExpect(status().isBadRequest());                    // B can't use A's category
    }

    @Test
    void listIsPaginatedFilteredNewestFirstAndUpperBoundIsExclusive() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        createExpense(a, expenseJson(100, null, null, "2026-12-01T12:00:00Z"));
        createExpense(a, expenseJson(200, null, null, "2026-12-15T12:00:00Z"));
        createExpense(a, expenseJson(300, null, null, "2027-01-01T00:00:00Z"));   // exactly on the boundary

        mvc.perform(withAuth(get("/api/v1/expenses").param("size", "1"), a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.items[0].amountMinor").value(300));        // newest first

        mvc.perform(withAuth(get("/api/v1/expenses")
                        .param("from", "2026-12-01T00:00:00Z")
                        .param("to", "2027-01-01T00:00:00Z"), a))
                .andExpect(jsonPath("$.totalElements").value(2));                  // 'to' is exclusive

        mvc.perform(withAuth(get("/api/v1/expenses")
                        .param("from", "2027-01-01T00:00:00Z")
                        .param("to", "2026-12-01T00:00:00Z"), a))
                .andExpect(status().isBadRequest());                               // from after to
    }

    @Test
    void uncategorizedExpenseIsSortedInTheBackground() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        long food = categoryId(a, "Food & Dining");

        long id = createExpense(a, expenseJson(35000, null, "Swiggy", "2026-12-10T10:00:00Z"));

        // The API answers immediately; the categorization happens after the transaction commits.
        mvc.perform(withAuth(get("/api/v1/expenses/" + id), a))
                .andExpect(status().isOk());

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                mvc.perform(withAuth(get("/api/v1/expenses/" + id), a))
                        .andExpect(jsonPath("$.categorizationStatus").value("DONE"))
                        .andExpect(jsonPath("$.categoryId").value(food)));
    }

    @Test
    void anExplicitCategoryIsNeverOverwritten() throws Exception {
        Session a = signUpAndLogin("a@example.com");
        long transport = categoryId(a, "Transport");

        long id = createExpense(a, expenseJson(35000, transport, "Swiggy", "2026-12-10T10:00:00Z"));

        Thread.sleep(500);   // give the worker a chance to (wrongly) act
        mvc.perform(withAuth(get("/api/v1/expenses/" + id), a))
                .andExpect(jsonPath("$.categoryId").value(transport))
                .andExpect(jsonPath("$.categorizationStatus").value("NOT_NEEDED"));
    }
}
