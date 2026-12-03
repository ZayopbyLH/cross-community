package com.zayop.crosscommunity.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.zayop.crosscommunity.Tension;
import com.zayop.crosscommunity.TensionGraph;
import com.zayop.crosscommunity.TensionType;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a tension graph in JSON:
 * <pre>{"version": "2026.12.0", "tensions": [{"a": "…", "b": "…", "type": "DEBATE", "intensity": 2,
 *   "rationale": {"fr": "…", "en": "…"}}]}</pre>
 * A {@code rationale} given as plain text is kept under the language code {@code und}.
 */
public final class TensionGraphs {
    static final String BUNDLED = "/com/zayop/crosscommunity/data/tensions.json";
    private static volatile TensionGraph bundled;

    private TensionGraphs() {
    }

    /** The tension graph bundled with this version of the library (CC BY-SA 4.0). */
    public static TensionGraph bundled() {
        TensionGraph g = bundled;
        if (g == null) {
            InputStream in = TensionGraphs.class.getResourceAsStream(BUNDLED);
            if (in == null) throw new IllegalStateException("bundled tension graph missing: " + BUNDLED);
            bundled = g = read(in);
        }
        return g;
    }

    public static TensionGraph read(Path file) {
        try {
            return read(Files.newInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads a tension graph; the stream is closed. */
    public static TensionGraph read(InputStream in) {
        JsonNode root = Json.read(in, "tension graph");
        String version = Json.text(root, "version", "tension graph");
        JsonNode list = root.get("tensions");
        if (list == null || !list.isArray()) throw new IllegalArgumentException("tension graph: \"tensions\" must be a list");
        List<Tension> out = new ArrayList<>();
        int i = 0;
        for (JsonNode t : list) {
            String where = "tension graph, tensions[" + i++ + "]";
            JsonNode intensity = t.get("intensity");
            if (intensity == null || !intensity.isInt()) throw new IllegalArgumentException(where + ": \"intensity\" is required (1 to 3)");
            out.add(new Tension(Json.text(t, "a", where), Json.text(t, "b", where),
                    Json.enumValue(TensionType.class, Json.text(t, "type", where), where), intensity.asInt(),
                    Json.labels(t.get("rationale"))));
        }
        return TensionGraph.of(version, out);
    }
}
