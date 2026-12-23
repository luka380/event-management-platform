package com.example.eventplatform.model.entity;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Tags are stored in lower case, so that "Java" and "java" are the same tag. */
public final class Tags {
    private Tags() {
    }

    public static String normalize(String tag) {
        return tag.strip().toLowerCase(Locale.ROOT);
    }

    public static Set<String> normalize(Collection<String> tags) {
        return tags.stream().map(Tags::normalize).collect(Collectors.toSet());
    }
}
