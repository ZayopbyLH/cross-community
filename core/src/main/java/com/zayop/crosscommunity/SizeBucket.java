package com.zayop.crosscommunity;

/**
 * Size of a community, as a bucket of member counts. The platform computes the bucket itself:
 * the exact number of members never has to leave its servers.
 */
public enum SizeBucket {
    /** Fewer than 50 members. */
    XS(0),
    /** 50 to 199 members. */
    S(50),
    /** 200 to 999 members. */
    M(200),
    /** 1,000 to 4,999 members. */
    L(1_000),
    /** 5,000 to 24,999 members. */
    XL(5_000),
    /** 25,000 members and more. */
    XXL(25_000);

    private final long minMembers;

    SizeBucket(long minMembers) {
        this.minMembers = minMembers;
    }

    /** Smallest member count of this bucket. */
    public long minMembers() {
        return minMembers;
    }

    /** The bucket of a member count. */
    public static SizeBucket of(long members) {
        if (members < 0) throw new IllegalArgumentException("members must be >= 0");
        SizeBucket result = XS;
        for (SizeBucket b : values()) if (members >= b.minMembers) result = b;
        return result;
    }

    /** Number of buckets between this one and {@code other} (0 for the same bucket). */
    public int gap(SizeBucket other) {
        return Math.abs(ordinal() - other.ordinal());
    }
}
