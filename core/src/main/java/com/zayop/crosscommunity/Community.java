package com.zayop.crosscommunity;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A community, described only by group-level fields. There is deliberately no field for a person:
 * no user identifier, no behaviour, no individual history.
 *
 * @param id        opaque identifier, used by the platform to find the community again
 * @param themes    1 to 3 themes of the theme map
 * @param size      size bucket
 * @param languages ISO 639-1 codes, for example {@code fr}
 * @param status    whether it can take part in a new encounter
 * @param history   past encounters
 * @param topics    topics currently discussed (optional, may be empty)
 */
public record Community(String id, List<WeightedTheme> themes, SizeBucket size, Set<String> languages,
                        Status status, List<PastCross> history, List<Topic> topics) {

    public Community {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
        themes = List.copyOf(Objects.requireNonNull(themes, "themes"));
        if (themes.isEmpty() || themes.size() > 3) throw new IllegalArgumentException("a community has 1 to 3 themes: " + id);
        Set<String> seen = new HashSet<>();
        for (WeightedTheme t : themes)
            if (!seen.add(t.themeId())) throw new IllegalArgumentException("duplicate theme " + t.themeId() + " in " + id);
        Objects.requireNonNull(size, "size");
        languages = Set.copyOf(Objects.requireNonNull(languages, "languages"));
        for (String l : languages)
            if (!l.matches("[a-z]{2}")) throw new IllegalArgumentException("language must be ISO 639-1 (two lower-case letters): " + l);
        Objects.requireNonNull(status, "status");
        history = List.copyOf(Objects.requireNonNull(history, "history"));
        topics = List.copyOf(Objects.requireNonNull(topics, "topics"));
        Set<String> keys = new HashSet<>();
        for (Topic t : topics)
            if (!keys.add(t.key())) throw new IllegalArgumentException("duplicate topic " + t.key() + " in " + id);
    }

    /** A community without current topics. */
    public Community(String id, List<WeightedTheme> themes, SizeBucket size, Set<String> languages,
                     Status status, List<PastCross> history) {
        this(id, themes, size, languages, status, history, List.of());
    }
}
