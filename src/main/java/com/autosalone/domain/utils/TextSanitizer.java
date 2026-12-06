package com.autosalone.domain.utils;

public class TextSanitizer {

    private TextSanitizer() {
    }

    public static String sanitizeText(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}