package com.zayop.crosscommunity;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pairs the platform excludes for its own reasons (same owner, known conflict…), without saying which:
 * the library only receives the two identifiers.
 */
public final class ExcludedPairs {
    private static final ExcludedPairs NONE = new ExcludedPairs(Set.of());
    private final Set<String> keys;

    private ExcludedPairs(Set<String> keys) {
        this.keys = keys;
    }

    public static ExcludedPairs none() {
        return NONE;
    }

    /** Pairs given as lists of two identifiers, in any order. */
    public static ExcludedPairs of(Collection<List<String>> pairs) {
        Set<String> keys = new HashSet<>();
        for (List<String> p : pairs) {
            if (p.size() != 2) throw new IllegalArgumentException("an excluded pair has two identifiers: " + p);
            keys.add(key(p.get(0), p.get(1)));
        }
        return new ExcludedPairs(Set.copyOf(keys));
    }

    public boolean contains(String a, String b) {
        return keys.contains(key(a, b));
    }

    public int size() {
        return keys.size();
    }

    private static String key(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "\u0000" + b : b + "\u0000" + a;
    }
}
