package com.kharcha.kharcha.ai;

import com.kharcha.kharcha.category.Category;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class KeywordCategorizer {

    // LinkedHashMap: rules are checked in this order, so results are deterministic.
    private static final Map<String, Set<String>> RULES = new LinkedHashMap<>();
    static {
        RULES.put("Groceries", Set.of("bigbasket", "blinkit", "zepto", "instamart", "dmart",
                "grocery", "groceries", "supermarket", "vegetables"));
        RULES.put("Food & Dining", Set.of("swiggy", "zomato", "restaurant", "cafe", "coffee", "pizza",
                "burger", "dominos", "mcdonalds", "starbucks", "kfc", "dinner", "lunch", "breakfast"));
        RULES.put("Transport", Set.of("uber", "ola", "rapido", "metro", "petrol", "diesel", "fuel",
                "cab", "taxi", "parking", "toll"));
        RULES.put("Travel", Set.of("irctc", "flight", "indigo", "makemytrip", "goibibo", "hotel",
                "airbnb", "airline"));
        RULES.put("Shopping", Set.of("amazon", "flipkart", "myntra", "ajio", "nykaa", "shoes", "clothes"));
        RULES.put("Bills & Utilities", Set.of("electricity", "recharge", "airtel", "jio", "broadband",
                "wifi", "bill", "gas", "water"));
        RULES.put("Entertainment", Set.of("netflix", "spotify", "hotstar", "bookmyshow", "movie",
                "concert", "game"));
        RULES.put("Health", Set.of("pharmacy", "apollo", "medplus", "pharmeasy", "1mg", "hospital",
                "clinic", "doctor", "medicine", "dentist"));
    }

    public Optional<Category> categorize(String merchant, String description, List<Category> options) {
        String text = ((merchant == null ? "" : merchant) + " " + (description == null ? "" : description))
                .toLowerCase();
        Set<String> tokens = new HashSet<>(Arrays.asList(text.split("[^a-z0-9]+")));
        for (Map.Entry<String, Set<String>> rule : RULES.entrySet()) {
            if (Collections.disjoint(tokens, rule.getValue())) continue;
            Optional<Category> match = options.stream()
                    .filter(c -> c.getName().equalsIgnoreCase(rule.getKey())).findFirst();
            if (match.isPresent()) return match;
        }
        return Optional.empty();
    }
}