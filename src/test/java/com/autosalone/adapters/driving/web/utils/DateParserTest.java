package com.autosalone.adapters.driving.web.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

public class DateParserTest {

    @Test
    void parseDate_Null_ReturnsNull() {
        LocalDate date = DateParser.parseDate(null);
        assertNull(date);
    }

    @Test
    void parseDate_Blank_ReturnsNull() {
        LocalDate date = DateParser.parseDate("  ");
        assertNull(date);
    }

    @Test
    void parseDate_WrongFormat_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> DateParser.parseDate(" 2026 "));
    }

    @Test
    void parseDate_FormattedToTrim_ReturnsParsedDate() {
        LocalDate date = DateParser.parseDate(" 2026-12-01 ");
        assertNotNull(date);
        assertEquals(LocalDate.of(2026, 12, 1), date);
    }

    @Test
    void parseDate_Formatted_ReturnsParsedDate() {
        LocalDate date = DateParser.parseDate("2026-12-01");
        assertNotNull(date);
        assertEquals(LocalDate.of(2026, 12, 1), date);
    }
}