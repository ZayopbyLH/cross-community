package com.zayop.crosscommunity;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A theme of the shared theme map.
 *
 * @param id     lower-case path separated by dots, from the domain to the angle ({@code sport.football.clubs.orange-fc});
 *               it never changes, even when the label does
 * @param labels one label per language code
 */
public record Theme(String id, Map<String, String> labels) {
    private static final Pattern ID = Pattern.compile("[a-z0-9_-]+(\\.[a-z0-9_-]+){0,3}");

    public Theme {
        Objects.requireNonNull(id, "id");
        if (!ID.matcher(id).matches())
            throw new IllegalArgumentException("theme id must be 1 to 4 lower-case segments separated by dots: " + id);
        labels = Map.copyOf(Objects.requireNonNull(labels, "labels"));
    }

    /** Level of the theme: 1 domain, 2 discipline, 3 subject, 4 angle. */
    public int depth() {
        return depthOf(id);
    }

    /** The label in {@code language}, else in English, else the identifier. */
    public String label(String language) {
        String l = labels.get(language);
        if (l == null) l = labels.get("en");
        return l == null ? id : l;
    }

    static int depthOf(String themeId) {
        int d = 1;
        for (int i = 0; i < themeId.length(); i++) if (themeId.charAt(i) == '.') d++;
        return d;
    }
}
