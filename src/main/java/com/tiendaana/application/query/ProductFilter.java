package com.tiendaana.application.query;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record ProductFilter(List<String> searchTerms, String categorySlug, String excludedSlug) {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public ProductFilter {
        searchTerms = List.copyOf(searchTerms);
        categorySlug = blankToNull(categorySlug);
        excludedSlug = blankToNull(excludedSlug);
    }

    public static ProductFilter of(String search, String categorySlug) {
        return new ProductFilter(toSearchTerms(search), categorySlug, null);
    }

    public static ProductFilter relatedTo(String categorySlug, String excludedSlug) {
        return new ProductFilter(List.of(), categorySlug, excludedSlug);
    }

    static List<String> toSearchTerms(String search) {
        if (search == null) {
            return List.of();
        }
        String normalized = DIACRITICS.matcher(Normalizer.normalize(search, Normalizer.Form.NFD))
                .replaceAll("")
                .toLowerCase(Locale.ROOT)
                .trim();
        return Arrays.stream(WHITESPACE.split(normalized))
                .filter(term -> !term.isEmpty())
                .toList();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
