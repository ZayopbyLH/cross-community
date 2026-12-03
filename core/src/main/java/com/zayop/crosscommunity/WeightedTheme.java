package com.zayop.crosscommunity;

import java.util.Objects;

/**
 * A theme of the shared theme map, with its weight for this community.
 *
 * @param themeId theme identifier, for example {@code sport.football}
 * @param weight  1 for the main theme, 0.5 for a secondary one (any value in (0, 1])
 */
public record WeightedTheme(String themeId, double weight) {
    public WeightedTheme {
        Objects.requireNonNull(themeId, "themeId");
        if (!(weight > 0 && weight <= 1)) throw new IllegalArgumentException("weight must be in (0, 1]: " + weight);
    }

    /** A main theme (weight 1). */
    public static WeightedTheme main(String themeId) {
        return new WeightedTheme(themeId, 1.0);
    }

    /** A secondary theme (weight 0.5). */
    public static WeightedTheme secondary(String themeId) {
        return new WeightedTheme(themeId, 0.5);
    }
}
