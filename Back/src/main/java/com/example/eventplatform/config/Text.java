package com.example.eventplatform.config;

/** PostgreSQL cannot store every text Java can hold. */
public final class Text {
    public static final String RULE = "contains characters that cannot be stored";

    private Text() {
    }

    /** False for a NUL character, and for half of a character that is written as two. */
    public static boolean isStorable(String text) {
        return text.codePoints().noneMatch(c -> c == 0 || c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE);
    }
}
