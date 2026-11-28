package com.dutydesk.execution.web;

/** Guests see personal and descriptive text masked: the first two characters, then '*' for the rest. */
public final class Masking {

    private static final int VISIBLE_CHARACTERS = 2;

    private Masking() {
    }

    public static String mask(String text) {
        if (text == null) {
            return null;
        }
        if (text.length() < VISIBLE_CHARACTERS) {
            return "***";
        }
        return text.substring(0, VISIBLE_CHARACTERS) + "*".repeat(text.length() - VISIBLE_CHARACTERS);
    }

    public static String maskIf(boolean masked, String text) {
        return masked ? mask(text) : text;
    }
}
