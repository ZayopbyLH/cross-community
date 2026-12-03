package com.zayop.crosscommunity;

import java.util.List;
import java.util.Optional;

/**
 * The full answer for one pair: either a suggestion, or every hard rule it breaks.
 *
 * @param a          first community
 * @param b          second community
 * @param suggestion the suggestion, when the pair passes every hard rule
 * @param rejections the hard rules it breaks (empty when eligible)
 */
public record Evaluation(String a, String b, Suggestion suggestion, List<RejectionCode> rejections) {
    public Evaluation {
        rejections = List.copyOf(rejections);
        if ((suggestion == null) == rejections.isEmpty())
            throw new IllegalArgumentException("an evaluation has either a suggestion or rejections");
    }

    public boolean eligible() {
        return suggestion != null;
    }

    public Optional<Suggestion> asOptional() {
        return Optional.ofNullable(suggestion);
    }
}
