package com.zayop.crosscommunity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Why a pair is suggested, as a code the platform translates, with its details
 * (strings, numbers or lists of strings).
 */
public record Reason(Code code, Map<String, Object> details) {

    public enum Code {
        /** Both themes share a subject (level 3 or deeper). Detail: {@code theme}. */
        SAME_SUBJECT,
        /** Both themes share a discipline (level 2). Detail: {@code theme}. */
        SAME_DISCIPLINE,
        /** Both themes share a domain (level 1). Detail: {@code theme}. */
        SAME_DOMAIN,
        /** A link of the tension graph. Details: {@code type}, {@code intensity}, {@code a}, {@code b}. */
        TENSION,
        /**
         * A current topic discussed in both communities. Details: {@code key}, {@code levelA}, {@code levelB}, and
         * when known {@code event}, {@code date}, {@code windowFrom}, {@code windowTo}, plus {@code type},
         * {@code intensity}, {@code curated}.
         */
        SHARED_TOPIC,
        /** Size buckets. Details: {@code a}, {@code b}. */
        SIZE_BALANCE,
        /** The two communities never met. */
        NEVER_CROSSED,
        /** Last encounter. Details: {@code date}, {@code days}. */
        LAST_CROSSED,
        /** Common languages. Detail: {@code languages}. */
        SHARED_LANGUAGE,
        /** No common language (the score is lowered, the pair is kept). */
        NO_SHARED_LANGUAGE,
        /** A secondary theme was used. Details: {@code a}, {@code b} (weights). */
        THEME_WEIGHT
    }

    public Reason {
        Objects.requireNonNull(code, "code");
        details = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(details, "details")));
    }

    static Reason of(Code code) {
        return new Reason(code, Map.of());
    }

    static Reason of(Code code, Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) if (keyValues[i + 1] != null) m.put((String) keyValues[i], keyValues[i + 1]);
        return new Reason(code, m);
    }
}
