package com.zayop.crosscommunity.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.zayop.crosscommunity.Taxonomy;
import com.zayop.crosscommunity.Theme;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a theme map in JSON:
 * <pre>{"version": "2026.12.0", "themes": [{"id": "sport.football", "labels": {"fr": "Football", "en": "Football"}}]}</pre>
 */
public final class Taxonomies {
    static final String BUNDLED = "/com/zayop/crosscommunity/data/taxonomy.json";
    private static volatile Taxonomy bundled;

    private Taxonomies() {
    }

    /** The theme map bundled with this version of the library (CC BY-SA 4.0). */
    public static Taxonomy bundled() {
        Taxonomy t = bundled;
        if (t == null) {
            InputStream in = Taxonomies.class.getResourceAsStream(BUNDLED);
            if (in == null) throw new IllegalStateException("bundled theme map missing: " + BUNDLED);
            bundled = t = read(in);
        }
        return t;
    }

    public static Taxonomy read(Path file) {
        try {
            return read(Files.newInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads a theme map; the stream is closed. */
    public static Taxonomy read(InputStream in) {
        JsonNode root = Json.read(in, "theme map");
        String version = Json.text(root, "version", "theme map");
        JsonNode themes = root.get("themes");
        if (themes == null || !themes.isArray()) throw new IllegalArgumentException("theme map: \"themes\" must be a list");
        List<Theme> out = new ArrayList<>();
        int i = 0;
        for (JsonNode t : themes) {
            String where = "theme map, themes[" + i++ + "]";
            out.add(new Theme(Json.text(t, "id", where), Json.labels(t.get("labels"))));
        }
        return Taxonomy.of(version, out);
    }
}
