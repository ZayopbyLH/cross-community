package com.zayop.crosscommunity;

/** Why a pair is ruled out before any score. */
public enum RejectionCode {
    /** The two sides are the same community. */
    SAME_COMMUNITY,
    /** A community names a theme that is not in the theme map. */
    UNKNOWN_THEME,
    /** One of the two is in an encounter or excluded by the platform's moderation. */
    NOT_AVAILABLE,
    /** The platform excluded this pair. */
    EXCLUDED_PAIR,
    /** No link in the tension graph and no shared current topic (medium or high). */
    NO_LINK,
    /** There is a link or a shared topic, but its intensity is above what the settings allow. */
    INTENSITY_TOO_HIGH,
    /** The size buckets are too far apart. */
    SIZE_GAP,
    /** No common language, and the platform requires one. */
    NO_SHARED_LANGUAGE,
    /** The two communities met too recently. */
    COOLDOWN
}
