package com.zayop.crosscommunity;

import java.util.Map;
import java.util.Objects;

/**
 * A link of the tension graph: two themes that look at the same subject differently.
 * A link also applies to the sub-themes of its two ends; the most specific link wins.
 *
 * @param a         first theme
 * @param b         second theme
 * @param type      what the link brings together
 * @param intensity how much tact the encounter needs: 1 friendly, 2 debate, 3 deep conflict
 * @param rationale written justification, by language code
 */
public record Tension(String a, String b, TensionType type, int intensity, Map<String, String> rationale) {
    public Tension {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) throw new IllegalArgumentException("a link joins two different themes: " + a);
        Objects.requireNonNull(type, "type");
        if (intensity < 1 || intensity > 3) throw new IllegalArgumentException("intensity must be 1 to 3: " + intensity);
        rationale = Map.copyOf(Objects.requireNonNull(rationale, "rationale"));
    }
}
