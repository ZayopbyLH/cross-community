package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Whether a community can take part in a new encounter.
 *
 * @param state AVAILABLE, IN_CROSS (until {@code until}, inclusive) or EXCLUDED by the platform's moderation
 * @param until last day of the current encounter; only for IN_CROSS
 */
public record Status(State state, LocalDate until) {
    public enum State { AVAILABLE, IN_CROSS, EXCLUDED }

    public Status {
        Objects.requireNonNull(state, "state");
        if (state == State.IN_CROSS) Objects.requireNonNull(until, "until is required for IN_CROSS");
        else if (until != null) throw new IllegalArgumentException("until is only for IN_CROSS");
    }

    public static Status available() {
        return new Status(State.AVAILABLE, null);
    }

    public static Status inCrossUntil(LocalDate until) {
        return new Status(State.IN_CROSS, until);
    }

    public static Status excluded() {
        return new Status(State.EXCLUDED, null);
    }

    /** True when the community is free on {@code day}: available, or its encounter ended before that day. */
    public boolean isAvailableOn(LocalDate day) {
        return switch (state) {
            case AVAILABLE -> true;
            case IN_CROSS -> until.isBefore(day);
            case EXCLUDED -> false;
        };
    }
}
