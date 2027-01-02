package com.autosalone.adapters.driven.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class KeywordSearchTest {

    @Test
    public void pattern_NullKeyword_ReturnsNull() {
        String pattern = KeywordSearch.pattern(null);
        assertNull(pattern);
    }

    @Test
    public void pattern_BlankKeyword_ReturnsNull() {
        String pattern = KeywordSearch.pattern("  ");
        assertNull(pattern);
    }

    @Test
    public void pattern_PlainKeyword_Success() {
        String pattern = KeywordSearch.pattern(" test ");
        assertEquals("%test%", pattern);
    }

    @Test
    public void pattern_SpecialCharacters_Success() {
        String pattern = KeywordSearch.pattern(" t\\e_st%% ");
        assertEquals("%t\\\\e\\_st\\%\\%%", pattern);
    }

    @Test
    public void matchesAnyField_SingleField_Success() {
        String jpqlString = KeywordSearch.matchesAnyField("keyword", "field");
        assertEquals("(LOWER(field) LIKE LOWER(:keyword) ESCAPE '\\')", jpqlString);
    }

    @Test
    public void matchesAnyField_MultipleFields_Success() {
        String jpqlString = KeywordSearch.matchesAnyField("keyword", "field1", "field2");
        assertEquals(
                "(LOWER(field1) LIKE LOWER(:keyword) ESCAPE '\\' OR LOWER(field2) LIKE LOWER(:keyword) ESCAPE '\\')",
                jpqlString);
    }
}