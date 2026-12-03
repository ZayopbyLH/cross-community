package com.zayop.crosscommunity;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Public, adjustable settings of the score and of the hard rules. A platform can make the rules stricter,
 * never looser than the limits written here. Every suggestion names the settings it used.
 */
public final class Settings {
    /** Highest intensity a platform may ever allow. */
    public static final int INTENSITY_LIMIT = 3;
    /** Largest size gap a platform may ever allow, in buckets. */
    public static final int SIZE_GAP_LIMIT = 3;
    /** Shortest cooldown a platform may set, in days. */
    public static final int COOLDOWN_MIN_DAYS = 14;

    private static final Settings DEFAULTS = new Builder().name("default").build();

    private final String name;
    private final double weightProximity, weightContrast, weightBalance, weightNovelty;
    private final Map<TensionType, Double> contrast;
    private final int maxIntensity, maxCuratedTopicIntensity, maxSizeGap, cooldownDays, noveltyHorizonDays, topicWindowDays;
    private final boolean requireSharedLanguage;
    private final double noSharedLanguageFactor;
    private final Topic.Level minTopicLevel;

    private Settings(Builder b) {
        name = b.name;
        weightProximity = b.weightProximity;
        weightContrast = b.weightContrast;
        weightBalance = b.weightBalance;
        weightNovelty = b.weightNovelty;
        contrast = Map.copyOf(b.contrast);
        maxIntensity = b.maxIntensity;
        maxCuratedTopicIntensity = b.maxCuratedTopicIntensity;
        maxSizeGap = b.maxSizeGap;
        cooldownDays = b.cooldownDays;
        noveltyHorizonDays = b.noveltyHorizonDays;
        topicWindowDays = b.topicWindowDays;
        requireSharedLanguage = b.requireSharedLanguage;
        noSharedLanguageFactor = b.noSharedLanguageFactor;
        minTopicLevel = b.minTopicLevel;
    }

    /**
     * The default settings: S = 0.35 P + 0.30 C + 0.20 E + 0.15 N; contrast debate 1.0, contrast 0.9, rivalry 0.8,
     * complement 0.7; intensity at most 2 (3 for an event of the team's agenda); size gap at most 2 buckets;
     * no common language required (score × 0.9 without one); 60 days between two encounters of the same pair;
     * novelty over 180 days; topics at medium level or higher; a window of one day around an event.
     */
    public static Settings defaults() {
        return DEFAULTS;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A builder starting from these settings, named {@code custom}. */
    public Builder toBuilder() {
        Builder b = new Builder();
        b.name = "custom";
        b.weightProximity = weightProximity;
        b.weightContrast = weightContrast;
        b.weightBalance = weightBalance;
        b.weightNovelty = weightNovelty;
        b.contrast.putAll(contrast);
        b.maxIntensity = maxIntensity;
        b.maxCuratedTopicIntensity = maxCuratedTopicIntensity;
        b.maxSizeGap = maxSizeGap;
        b.cooldownDays = cooldownDays;
        b.noveltyHorizonDays = noveltyHorizonDays;
        b.topicWindowDays = topicWindowDays;
        b.requireSharedLanguage = requireSharedLanguage;
        b.noSharedLanguageFactor = noSharedLanguageFactor;
        b.minTopicLevel = minTopicLevel;
        return b;
    }

    public String name() { return name; }
    public double weightProximity() { return weightProximity; }
    public double weightContrast() { return weightContrast; }
    public double weightBalance() { return weightBalance; }
    public double weightNovelty() { return weightNovelty; }
    public double contrast(TensionType type) { return contrast.get(type); }
    public int maxIntensity() { return maxIntensity; }
    public int maxCuratedTopicIntensity() { return maxCuratedTopicIntensity; }
    public int maxSizeGap() { return maxSizeGap; }
    public int cooldownDays() { return cooldownDays; }
    public int noveltyHorizonDays() { return noveltyHorizonDays; }
    public int topicWindowDays() { return topicWindowDays; }
    public boolean requireSharedLanguage() { return requireSharedLanguage; }
    public double noSharedLanguageFactor() { return noSharedLanguageFactor; }
    public Topic.Level minTopicLevel() { return minTopicLevel; }

    @Override
    public String toString() {
        return "Settings[" + name + ": S = " + weightProximity + " P + " + weightContrast + " C + " + weightBalance
                + " E + " + weightNovelty + " N, contrast " + contrast + ", maxIntensity " + maxIntensity
                + " (curated topics " + maxCuratedTopicIntensity + "), maxSizeGap " + maxSizeGap
                + ", requireSharedLanguage " + requireSharedLanguage + " (else × " + noSharedLanguageFactor
                + "), cooldown " + cooldownDays + " d, novelty " + noveltyHorizonDays + " d, topics ≥ " + minTopicLevel
                + ", window ±" + topicWindowDays + " d]";
    }

    public static final class Builder {
        private String name = "custom";
        private double weightProximity = 0.35, weightContrast = 0.30, weightBalance = 0.20, weightNovelty = 0.15;
        private final Map<TensionType, Double> contrast = new EnumMap<>(Map.of(
                TensionType.DEBATE, 1.0, TensionType.CONTRAST, 0.9, TensionType.RIVALRY, 0.8, TensionType.COMPLEMENT, 0.7));
        private int maxIntensity = 2, maxCuratedTopicIntensity = 3, maxSizeGap = 2, cooldownDays = 60;
        private int noveltyHorizonDays = 180, topicWindowDays = 1;
        private boolean requireSharedLanguage = false;
        private double noSharedLanguageFactor = 0.9;
        private Topic.Level minTopicLevel = Topic.Level.MEDIUM;

        private Builder() {
        }

        public Builder name(String name) {
            this.name = Objects.requireNonNull(name, "name");
            return this;
        }

        /** Weights of P, C, E and N; they must add up to 1. */
        public Builder weights(double proximity, double contrast, double balance, double novelty) {
            weightProximity = proximity;
            weightContrast = contrast;
            weightBalance = balance;
            weightNovelty = novelty;
            return this;
        }

        /** Contrast value of a link type, between 0 and 1. */
        public Builder contrast(TensionType type, double value) {
            contrast.put(Objects.requireNonNull(type, "type"), value);
            return this;
        }

        /** Highest intensity of a link or of a hashtag topic (1 to 3). */
        public Builder maxIntensity(int value) {
            maxIntensity = value;
            return this;
        }

        /** Highest intensity of an event of the team's agenda (1 to 3); set it to 2 to turn deep conflicts off. */
        public Builder maxCuratedTopicIntensity(int value) {
            maxCuratedTopicIntensity = value;
            return this;
        }

        /** Largest size gap, in buckets (0 to 3). */
        public Builder maxSizeGap(int value) {
            maxSizeGap = value;
            return this;
        }

        /** Shortest time between two encounters of the same pair, in days (14 or more). */
        public Builder cooldownDays(int value) {
            cooldownDays = value;
            return this;
        }

        /** Days after which an encounter counts as entirely new again (1 or more). */
        public Builder noveltyHorizonDays(int value) {
            noveltyHorizonDays = value;
            return this;
        }

        /** Days before and after an event, for the suggested window (0 to 7). */
        public Builder topicWindowDays(int value) {
            topicWindowDays = value;
            return this;
        }

        /** True when the platform has no automatic translation and requires a common language. */
        public Builder requireSharedLanguage(boolean value) {
            requireSharedLanguage = value;
            return this;
        }

        /** Factor applied to the score without a common language (0 to 1). */
        public Builder noSharedLanguageFactor(double value) {
            noSharedLanguageFactor = value;
            return this;
        }

        /** Lowest topic level that counts: MEDIUM (default) or HIGH. */
        public Builder minTopicLevel(Topic.Level value) {
            minTopicLevel = Objects.requireNonNull(value, "minTopicLevel");
            return this;
        }

        /**
         * @throws IllegalArgumentException when a value is outside its limits
         */
        public Settings build() {
            for (double w : new double[]{weightProximity, weightContrast, weightBalance, weightNovelty})
                if (!(w >= 0 && w <= 1)) throw new IllegalArgumentException("weights must be between 0 and 1");
            if (Math.abs(weightProximity + weightContrast + weightBalance + weightNovelty - 1) > 1e-9)
                throw new IllegalArgumentException("weights must add up to 1");
            for (var e : contrast.entrySet())
                if (!(e.getValue() >= 0 && e.getValue() <= 1))
                    throw new IllegalArgumentException("contrast of " + e.getKey() + " must be between 0 and 1");
            if (maxIntensity < 1 || maxIntensity > INTENSITY_LIMIT)
                throw new IllegalArgumentException("maxIntensity must be 1 to " + INTENSITY_LIMIT);
            if (maxCuratedTopicIntensity < 1 || maxCuratedTopicIntensity > INTENSITY_LIMIT)
                throw new IllegalArgumentException("maxCuratedTopicIntensity must be 1 to " + INTENSITY_LIMIT);
            if (maxSizeGap < 0 || maxSizeGap > SIZE_GAP_LIMIT)
                throw new IllegalArgumentException("maxSizeGap must be 0 to " + SIZE_GAP_LIMIT);
            if (cooldownDays < COOLDOWN_MIN_DAYS)
                throw new IllegalArgumentException("cooldownDays must be " + COOLDOWN_MIN_DAYS + " or more");
            if (noveltyHorizonDays < 1) throw new IllegalArgumentException("noveltyHorizonDays must be 1 or more");
            if (topicWindowDays < 0 || topicWindowDays > 7) throw new IllegalArgumentException("topicWindowDays must be 0 to 7");
            if (!(noSharedLanguageFactor >= 0 && noSharedLanguageFactor <= 1))
                throw new IllegalArgumentException("noSharedLanguageFactor must be between 0 and 1");
            if (minTopicLevel == Topic.Level.LOW)
                throw new IllegalArgumentException("minTopicLevel must be MEDIUM or HIGH");
            return new Settings(this);
        }
    }
}
