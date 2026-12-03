package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A topic currently discussed in a community, already summarised by the platform.
 *
 * <p>The platform detects topics in its own public content (hashtags, or keywords of an event agenda kept by its
 * team) and only sends a summary per group, after thresholds that make it impossible to trace a person: no author,
 * no count, no content.
 *
 * @param key       topic key shared across communities, for example {@code #derby} or {@code agenda:2026-12-06-derby}
 * @param level     how strongly the community discusses it
 * @param event     event type, or {@code null} for a plain hashtag
 * @param date      event day, or {@code null}
 * @param curated   true when the topic comes from the agenda kept by the platform's team
 * @param intensity how much tact the encounter needs, 1 (friendly) to 3 (deep conflict)
 */
public record Topic(String key, Level level, EventType event, LocalDate date, boolean curated, int intensity) {

    /** How strongly a community discusses a topic. */
    public enum Level { LOW, MEDIUM, HIGH }

    /** Kind of event; it gives the angle contrast of the encounter. */
    public enum EventType {
        /** A match: the two groups are rivals. */
        MATCH(TensionType.RIVALRY),
        /** An election: the two groups debate. */
        ELECTION(TensionType.DEBATE),
        /** The release of a work: two ways to enjoy it. */
        RELEASE(TensionType.COMPLEMENT),
        /** Any other event. */
        OTHER(TensionType.COMPLEMENT);

        private final TensionType tension;

        EventType(TensionType tension) {
            this.tension = tension;
        }

        /** The tension type this event stands for. */
        public TensionType tension() {
            return tension;
        }
    }

    public Topic {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) throw new IllegalArgumentException("key must not be blank");
        Objects.requireNonNull(level, "level");
        if (intensity < 1 || intensity > 3) throw new IllegalArgumentException("intensity must be 1 to 3: " + intensity);
    }

    /** A hashtag seen in the community (not curated, intensity 1). */
    public static Topic hashtag(String key, Level level) {
        return new Topic(key, level, null, null, false, 1);
    }

    /** An event of the agenda kept by the platform's team. */
    public static Topic event(String key, Level level, EventType event, LocalDate date, int intensity) {
        return new Topic(key, level, Objects.requireNonNull(event, "event"), date, true, intensity);
    }

    /** The tension type of this topic: the event's, or a complement for a plain hashtag. */
    public TensionType tensionType() {
        return event == null ? TensionType.COMPLEMENT : event.tension();
    }
}
