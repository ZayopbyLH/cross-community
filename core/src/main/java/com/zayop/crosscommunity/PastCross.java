package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A past encounter of a community with another one.
 *
 * @param otherId the other community's identifier
 * @param date    the day the encounter started
 */
public record PastCross(String otherId, LocalDate date) {
    public PastCross {
        Objects.requireNonNull(otherId, "otherId");
        Objects.requireNonNull(date, "date");
    }
}
