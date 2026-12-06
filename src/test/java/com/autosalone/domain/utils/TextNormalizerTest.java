package com.autosalone.domain.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class TextNormalizerTest {
    @Test
    void normalizeText_Null_ReturnsNull() {
        String text = TextNormalizer.normalize(null);
        assertNull(text);
    }

    @Test
    void normalizeText_Blank_ReturnsNull() {
        String text = TextNormalizer.normalize("  ");
        assertNull(text);
    }

    @Test
    void normalizeText_ReturnsNormalizedText() {
        String text = TextNormalizer.normalize(" text ");
        assertNotNull(text);
        assertEquals("text", text);
    }
}