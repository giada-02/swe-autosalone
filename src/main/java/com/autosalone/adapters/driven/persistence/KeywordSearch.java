package com.autosalone.adapters.driven.persistence;

import java.util.Arrays;
import java.util.stream.Collectors;

final class KeywordSearch {

    private KeywordSearch() {
    }

    static String pattern(String keyword) {
        if (keyword == null || keyword.isBlank())
            return null;

        String escaped = keyword.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return "%" + escaped + "%";
    }

    static String matchesAnyField(String parameter, String... fields) {
        return Arrays.stream(fields)
                .map((field) -> "LOWER(" + field + ") LIKE LOWER(:" + parameter + ") ESCAPE '\\'")
                .collect(Collectors.joining(" OR ", "(", ")"));
    }
}