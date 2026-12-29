package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.ai.dto.ExpenseDraft;
import com.kharcha.kharcha.category.Category;
import com.kharcha.kharcha.common.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleBasedExpenseParserTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final RuleBasedExpenseParser parser = new RuleBasedExpenseParser(new KeywordCategorizer());
    private final List<Category> options = List.of(
            cat(1, "Food & Dining"), cat(2, "Transport"), cat(3, "Entertainment"), cat(4, "Other"));

    private static Category cat(long id, String name) {
        Category c = new Category(null, name);
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    private ExpenseDraft parse(String text) {
        return parser.parse(text, TODAY, ZONE, options);
    }

    @ParameterizedTest(name = "\"{0}\" -> {1} {2}")
    @CsvSource(delimiter = '|', value = {
            "spent 450 on cab to airport yesterday | 45000  | INR",
            "Rs 1,250 swiggy                       | 125000 | INR",
            "netflix 649 2 days ago                | 64900  | INR",   // the 2 is a date, not the amount
            "2k petrol                             | 200000 | INR",
            "$12 spotify                           | 1200   | USD",
            "paid 99.50 for coffee                 | 9950   | INR",
    })
    void readsAmountAndCurrency(String text, long expectedMinor, String expectedCurrency) {
        ExpenseDraft d = parse(text);
        assertThat(d.amountMinor()).isEqualTo(expectedMinor);
        assertThat(d.currency()).isEqualTo(expectedCurrency);
        assertThat(d.parsedBy()).isEqualTo("RULES");
    }

    @Test
    void picksMerchantNoteCategoryAndYesterdayAtNoonLocalTime() {
        ExpenseDraft d = parse("spent 450 on cab to airport yesterday");

        assertThat(d.merchant()).isNull();
        assertThat(d.description()).isEqualTo("Cab airport");
        assertThat(d.categoryId()).isEqualTo(2L);   // Transport
        assertThat(d.spentAt()).isEqualTo(
                LocalDate.of(2026, 12, 9).atTime(12, 0).atZone(ZONE).toInstant());
    }

    @Test
    void aSingleWordIsTreatedAsTheMerchant() {
        ExpenseDraft d = parse("swiggy 350");

        assertThat(d.merchant()).isEqualTo("Swiggy");
        assertThat(d.categoryId()).isEqualTo(1L);   // Food & Dining
    }

    @Test
    void weekdayMeansTheMostRecentPastOne() {
        // 2026-12-10 is a Thursday, so "monday" is 2026-12-07
        ExpenseDraft d = parse("$12 spotify on monday");

        assertThat(d.spentAt()).isEqualTo(
                LocalDate.of(2026, 12, 7).atTime(12, 0).atZone(ZONE).toInstant());
    }

    @Test
    void warnsWhenThereIsNothingToCategorizeWith() {
        ExpenseDraft d = parse("450");

        assertThat(d.merchant()).isNull();
        assertThat(d.description()).isNull();
        assertThat(d.warnings()).isNotEmpty();
    }

    @Test
    void refusesTextWithoutAnAmount() {
        assertThatThrownBy(() -> parse("lunch with the team"))
                .isInstanceOf(BadRequestException.class);
    }
}
