package com.autosalone.domain.utils;

public class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }
}