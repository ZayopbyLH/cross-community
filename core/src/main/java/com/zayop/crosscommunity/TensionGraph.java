package com.zayop.crosscommunity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The tension graph: which themes look at the same subject differently. Without a link between two themes
 * (or a shared current topic), no encounter is suggested.
 */
public final class TensionGraph {
    private final String version;
    private final List<Tension> tensions;
    private final Map<String, Tension> byPair;

    private TensionGraph(String version, List<Tension> tensions, Map<String, Tension> byPair) {
        this.version = version;
        this.tensions = tensions;
        this.byPair = byPair;
    }

    /**
     * Builds a graph from its links.
     *
     * @throws IllegalArgumentException for two links between the same themes, or a link from a theme to its own
     *                                  ancestor
     */
    public static TensionGraph of(String version, Collection<Tension> tensions) {
        Objects.requireNonNull(version, "version");
        Map<String, Tension> map = new HashMap<>();
        for (Tension t : tensions) {
            if (isAncestorOrSelf(t.a(), t.b()) || isAncestorOrSelf(t.b(), t.a()))
                throw new IllegalArgumentException("a link cannot join a theme and its own ancestor: " + t.a() + " / " + t.b());
            if (map.put(key(t.a(), t.b()), t) != null)
                throw new IllegalArgumentException("two links between " + t.a() + " and " + t.b());
        }
        return new TensionGraph(version, Collections.unmodifiableList(new ArrayList<>(tensions)), map);
    }

    /** An empty graph: only shared topics can bring communities together. */
    public static TensionGraph empty(String version) {
        return of(version, List.of());
    }

    public String version() {
        return version;
    }

    public List<Tension> tensions() {
        return tensions;
    }

    /** Throws when a link names a theme that is not in {@code taxonomy}. */
    public void checkAgainst(Taxonomy taxonomy) {
        for (Tension t : tensions)
            for (String id : List.of(t.a(), t.b()))
                if (!taxonomy.contains(id))
                    throw new IllegalArgumentException("tension " + t.a() + " / " + t.b() + ": unknown theme " + id);
    }

    /**
     * The most specific link that applies to two themes: a link between {@code x} (or one of its ancestors) and
     * {@code y} (or one of its ancestors). The deepest pair of ends wins.
     */
    public Optional<Tension> find(String x, String y) {
        Tension best = null;
        int bestDepth = -1, bestMin = -1;
        for (String ax : Taxonomy.ancestorsOrSelf(x)) {
            for (String by : Taxonomy.ancestorsOrSelf(y)) {
                Tension t = byPair.get(key(ax, by));
                if (t == null) continue;
                int da = Taxonomy.depth(ax), db = Taxonomy.depth(by);
                int depth = da + db, min = Math.min(da, db);
                if (depth > bestDepth || (depth == bestDepth && min > bestMin)) {
                    best = t;
                    bestDepth = depth;
                    bestMin = min;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    private static boolean isAncestorOrSelf(String ancestor, String theme) {
        return theme.equals(ancestor) || theme.startsWith(ancestor + ".");
    }

    private static String key(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }
}
