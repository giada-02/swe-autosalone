package com.autosalone.domain.utils;

public class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalizeText(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}