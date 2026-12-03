package com.zayop.crosscommunity;

import java.util.List;
import java.util.Objects;

/**
 * A suggested encounter, with its score and its reasons.
 *
 * @param a               first community (for {@code suggestFor}: the community asked about; for {@code pairAll}:
 *                        the smaller identifier)
 * @param b               second community
 * @param score           between 0 and 1, rounded to 4 decimals
 * @param themeA          theme of {@code a} used for the score
 * @param themeB          theme of {@code b} used for the score
 * @param components      the parts of the score
 * @param reasons         why, as codes the platform translates
 * @param window          suggested days, for an encounter around an event; {@code null} otherwise
 * @param taxonomyVersion version of the theme map used
 * @param tensionsVersion version of the tension graph used
 * @param settings        name of the settings used ({@code default} or the platform's own)
 */
public record Suggestion(String a, String b, double score, String themeA, String themeB, Components components,
                         List<Reason> reasons, DateWindow window, String taxonomyVersion, String tensionsVersion,
                         String settings) {
    public Suggestion {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        reasons = List.copyOf(reasons);
    }

    /** Whether one of the reasons has this code. */
    public boolean has(Reason.Code code) {
        return reasons.stream().anyMatch(r -> r.code() == code);
    }

    /** The same suggestion seen from the other side. */
    public Suggestion swapped() {
        return new Suggestion(b, a, score, themeB, themeA, components, reasons.stream().map(Suggestion::swap).toList(),
                window, taxonomyVersion, tensionsVersion, settings);
    }

    private static Reason swap(Reason r) {
        return switch (r.code()) {
            case SIZE_BALANCE, THEME_WEIGHT -> Reason.of(r.code(), "a", r.details().get("b"), "b", r.details().get("a"));
            case SHARED_TOPIC -> {
                var m = new java.util.LinkedHashMap<>(r.details());
                m.put("levelA", r.details().get("levelB"));
                m.put("levelB", r.details().get("levelA"));
                yield new Reason(r.code(), m);
            }
            default -> r;
        };
    }
}
