package com.autosalone.utils;

public class Utils {

    private Utils() {
    }

    public static String sanitizeLikeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank())
            return null;

        return keyword.trim().replace("%", "\\%").replace("_", "\\_");
    }
}