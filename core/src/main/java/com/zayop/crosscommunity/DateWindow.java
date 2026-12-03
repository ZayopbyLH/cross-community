package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.util.Objects;

/** Days suggested for an encounter, around an event (both days included). */
public record DateWindow(LocalDate from, LocalDate to) {
    public DateWindow {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (to.isBefore(from)) throw new IllegalArgumentException("window ends before it starts");
    }
}
