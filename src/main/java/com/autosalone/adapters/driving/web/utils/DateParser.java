package com.autosalone.adapters.driving.web.utils;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class DateParser {

    private DateParser() {
    }

    public static LocalDate parseDate(String dateString) {
        if (dateString == null || dateString.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateString.trim()); // formato YYYY-MM-DD
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format, must be YYYY-MM-DD");
        }
    }
}