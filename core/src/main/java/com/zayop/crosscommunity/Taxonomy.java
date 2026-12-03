package com.zayop.crosscommunity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The shared theme map: public, versioned, in four levels (domain, discipline, subject, angle).
 * Every theme's parent must be in the map too.
 */
public final class Taxonomy {
    private final String version;
    private final Map<String, Theme> themes;

    private Taxonomy(String version, Map<String, Theme> themes) {
        this.version = version;
        this.themes = themes;
    }

    /**
     * Builds a map from its themes.
     *
     * @throws IllegalArgumentException for a duplicate theme or a theme whose parent is missing
     */
    public static Taxonomy of(String version, Collection<Theme> themes) {
        Objects.requireNonNull(version, "version");
        Map<String, Theme> map = new TreeMap<>();
        for (Theme t : themes)
            if (map.put(t.id(), t) != null) throw new IllegalArgumentException("duplicate theme " + t.id());
        for (String id : map.keySet()) {
            String parent = parentOf(id);
            if (parent != null && !map.containsKey(parent))
                throw new IllegalArgumentException("theme " + id + " has no parent " + parent + " in the map");
        }
        return new Taxonomy(version, Collections.unmodifiableMap(map));
    }

    /** Version of the map, for example {@code 2026.12.0}. Every suggestion carries it. */
    public String version() {
        return version;
    }

    public boolean contains(String themeId) {
        return themes.containsKey(themeId);
    }

    public Optional<Theme> theme(String themeId) {
        return Optional.ofNullable(themes.get(themeId));
    }

    /** All themes, sorted by identifier. */
    public Collection<Theme> themes() {
        return themes.values();
    }

    /** The theme itself, then its parent, up to its domain. */
    public static List<String> ancestorsOrSelf(String themeId) {
        List<String> out = new ArrayList<>(4);
        for (String t = themeId; t != null; t = parentOf(t)) out.add(t);
        return out;
    }

    /** The closest common ancestor of two themes (possibly one of them), or {@code null} when they share no domain. */
    public static String commonAncestor(String x, String y) {
        String[] a = x.split("\\."), b = y.split("\\.");
        int n = 0;
        while (n < a.length && n < b.length && a[n].equals(b[n])) n++;
        return n == 0 ? null : String.join(".", List.of(a).subList(0, n));
    }

    /** Level of a theme identifier: 1 domain, 2 discipline, 3 subject, 4 angle. */
    public static int depth(String themeId) {
        return Theme.depthOf(themeId);
    }

    static String parentOf(String id) {
        int i = id.lastIndexOf('.');
        return i < 0 ? null : id.substring(0, i);
    }
}
