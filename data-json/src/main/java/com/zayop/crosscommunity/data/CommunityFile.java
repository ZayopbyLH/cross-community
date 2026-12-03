package com.zayop.crosscommunity.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.zayop.crosscommunity.Community;
import com.zayop.crosscommunity.ExcludedPairs;
import com.zayop.crosscommunity.PastCross;
import com.zayop.crosscommunity.SizeBucket;
import com.zayop.crosscommunity.Status;
import com.zayop.crosscommunity.Topic;
import com.zayop.crosscommunity.WeightedTheme;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A file of communities, as a platform exports it:
 * <pre>{
 *   "asOf": "2026-12-03",
 *   "communities": [{
 *     "id": "c-7f3a",
 *     "themes": ["sport.football", {"id": "news.society", "weight": 0.5}],
 *     "size": "L",
 *     "languages": ["fr"],
 *     "status": "AVAILABLE",                       // or {"state": "IN_CROSS", "until": "2026-12-10"}, or "EXCLUDED"
 *     "history": [{"other": "c-91b2", "date": "2026-11-22"}],
 *     "topics": [{"key": "#derby", "level": "HIGH", "event": "MATCH", "date": "2026-12-06", "curated": true, "intensity": 1}]
 *   }],
 *   "excludedPairs": [["c-7f3a", "c-0d11"]]
 * }</pre>
 * Unknown fields are refused: the format has no room for data about people, and must stay that way.
 *
 * @param asOf          the day of the calculation, or {@code null} for today
 * @param communities   the communities
 * @param excludedPairs pairs excluded by the platform
 */
public record CommunityFile(LocalDate asOf, List<Community> communities, ExcludedPairs excludedPairs) {
    private static final Set<String> ROOT = Set.of("asOf", "communities", "excludedPairs");
    private static final Set<String> COMMUNITY = Set.of("id", "themes", "size", "languages", "status", "history", "topics");
    private static final Set<String> TOPIC = Set.of("key", "level", "event", "date", "curated", "intensity");

    public static CommunityFile read(Path file) {
        try {
            return read(Files.newInputStream(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads a file of communities; the stream is closed. */
    public static CommunityFile read(InputStream in) {
        JsonNode root = Json.read(in, "communities");
        onlyFields(root, ROOT, "communities file");
        LocalDate asOf = root.hasNonNull("asOf") ? Json.date(root.get("asOf").asText(), "asOf") : null;
        JsonNode list = root.get("communities");
        if (list == null || !list.isArray()) throw new IllegalArgumentException("\"communities\" must be a list");
        List<Community> communities = new ArrayList<>();
        int i = 0;
        for (JsonNode c : list) communities.add(community(c, "communities[" + i++ + "]"));
        List<List<String>> pairs = new ArrayList<>();
        JsonNode ex = root.get("excludedPairs");
        if (ex != null && !ex.isNull()) {
            if (!ex.isArray()) throw new IllegalArgumentException("\"excludedPairs\" must be a list of [id, id]");
            for (JsonNode p : ex) {
                if (!p.isArray() || p.size() != 2) throw new IllegalArgumentException("excludedPairs: each pair is [id, id]");
                pairs.add(List.of(p.get(0).asText(), p.get(1).asText()));
            }
        }
        return new CommunityFile(asOf, List.copyOf(communities), ExcludedPairs.of(pairs));
    }

    private static Community community(JsonNode c, String where) {
        onlyFields(c, COMMUNITY, where);
        String id = Json.text(c, "id", where);
        where = where + " (" + id + ")";

        List<WeightedTheme> themes = new ArrayList<>();
        JsonNode th = c.get("themes");
        if (th == null || !th.isArray()) throw new IllegalArgumentException(where + ": \"themes\" must be a list");
        for (JsonNode t : th) {
            if (t.isTextual()) themes.add(WeightedTheme.main(t.asText()));
            else themes.add(new WeightedTheme(Json.text(t, "id", where + ", themes"),
                    t.hasNonNull("weight") ? t.get("weight").asDouble() : 1.0));
        }

        SizeBucket size = Json.enumValue(SizeBucket.class, Json.text(c, "size", where), where);

        Set<String> languages = new LinkedHashSet<>();
        JsonNode langs = c.get("languages");
        if (langs != null && !langs.isNull()) for (JsonNode l : langs) languages.add(l.asText());

        Status status = Status.available();
        JsonNode st = c.get("status");
        if (st != null && !st.isNull()) {
            String state = st.isTextual() ? st.asText() : Json.text(st, "state", where + ", status");
            status = switch (Json.enumValue(Status.State.class, state, where + ", status")) {
                case AVAILABLE -> Status.available();
                case EXCLUDED -> Status.excluded();
                case IN_CROSS -> Status.inCrossUntil(Json.date(st.isTextual() ? "" : Json.text(st, "until", where + ", status"),
                        where + ", status"));
            };
        }

        List<PastCross> history = new ArrayList<>();
        JsonNode hi = c.get("history");
        if (hi != null && !hi.isNull())
            for (JsonNode h : hi)
                history.add(new PastCross(Json.text(h, "other", where + ", history"),
                        Json.date(Json.text(h, "date", where + ", history"), where + ", history")));

        List<Topic> topics = new ArrayList<>();
        JsonNode to = c.get("topics");
        if (to != null && !to.isNull())
            for (JsonNode t : to) {
                String w = where + ", topics";
                onlyFields(t, TOPIC, w);
                String event = Json.optText(t, "event");
                String date = Json.optText(t, "date");
                topics.add(new Topic(Json.text(t, "key", w),
                        Json.enumValue(Topic.Level.class, Json.text(t, "level", w), w),
                        event == null ? null : Json.enumValue(Topic.EventType.class, event, w),
                        date == null ? null : Json.date(date, w),
                        t.path("curated").asBoolean(false),
                        t.path("intensity").asInt(1)));
            }
        return new Community(id, themes, size, languages, status, history, topics);
    }

    private static void onlyFields(JsonNode n, Set<String> allowed, String where) {
        if (!n.isObject()) throw new IllegalArgumentException(where + ": a JSON object is expected");
        n.fieldNames().forEachRemaining(f -> {
            if (!allowed.contains(f))
                throw new IllegalArgumentException(where + ": unknown field \"" + f + "\" (allowed: " + allowed + ")");
        });
    }
}
