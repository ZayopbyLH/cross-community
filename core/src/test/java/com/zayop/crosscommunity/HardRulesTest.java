package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Each hard rule, one by one, and the limits a platform can never go beyond. */
class HardRulesTest {

    private static List<RejectionCode> rejections(CrossCommunity engine, Community a, Community b) {
        return engine.evaluate(a, b, ExcludedPairs.none(), TODAY).rejections();
    }

    @Test
    void sameCommunity() {
        assertEquals(List.of(RejectionCode.SAME_COMMUNITY), rejections(engine(), orange(), orange()));
    }

    @Test
    void unknownTheme() {
        Community ghost = community("c-ghost", "sport.football.clubs.ghost-fc", SizeBucket.L, "fr");
        assertEquals(List.of(RejectionCode.UNKNOWN_THEME), rejections(engine(), orange(), ghost));
    }

    @Test
    void bothMustBeAvailable() {
        assertEquals(List.of(RejectionCode.NOT_AVAILABLE),
                rejections(engine(), orange(), withStatus(azur(), Status.inCrossUntil(TODAY))));
        assertEquals(List.of(RejectionCode.NOT_AVAILABLE),
                rejections(engine(), withStatus(orange(), Status.excluded()), azur()));
        // An encounter that ended yesterday frees the community.
        assertTrue(engine().evaluate(orange(), withStatus(azur(), Status.inCrossUntil(TODAY.minusDays(1))),
                ExcludedPairs.none(), TODAY).eligible());
    }

    @Test
    void excludedPairInAnyOrder() {
        ExcludedPairs excluded = ExcludedPairs.of(List.of(List.of("c-azur", "c-orange")));
        assertEquals(List.of(RejectionCode.EXCLUDED_PAIR),
                engine().evaluate(orange(), azur(), excluded, TODAY).rejections());
    }

    @Test
    void noLinkAndNoSharedTopic() {
        Community food = community("c-food", "food.gastronomy", SizeBucket.L, "fr");
        assertEquals(List.of(RejectionCode.NO_LINK), rejections(engine(), orange(), food));
        // Same discipline without a link: still nothing to talk about.
        Community vert = community("c-vert", "sport.football.clubs.vert-fc", SizeBucket.L, "fr");
        assertEquals(List.of(RejectionCode.NO_LINK), rejections(engine(), orange(), vert));
    }

    @Test
    void intensityAtMostTwoByDefaultThreeAtMost() {
        Community left = community("c-left", "politics.parties.left", SizeBucket.L, "fr");
        Community right = community("c-right", "politics.parties.right", SizeBucket.L, "fr");
        assertEquals(List.of(RejectionCode.INTENSITY_TOO_HIGH), rejections(engine(), left, right));
        Settings bold = Settings.defaults().toBuilder().maxIntensity(3).build();
        assertTrue(engine(bold).evaluate(left, right, ExcludedPairs.none(), TODAY).eligible());
        Settings gentle = Settings.defaults().toBuilder().maxIntensity(1).build();
        assertEquals(List.of(RejectionCode.INTENSITY_TOO_HIGH), rejections(engine(gentle), velotaf(), drivers()));
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().maxIntensity(4).build());
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().maxCuratedTopicIntensity(4).build());
    }

    @Test
    void sizeGapAtMostTwoByDefaultThreeAtMost() {
        // L with S (two buckets apart) is allowed, as M with XL in the specification's example; L with XS is not.
        Community small = community("c-azur-s", "sport.football.clubs.azur-fc", SizeBucket.S, "fr");
        assertTrue(engine().evaluate(orange(), small, ExcludedPairs.none(), TODAY).eligible());
        Community tiny = community("c-azur-xs", "sport.football.clubs.azur-fc", SizeBucket.XS, "fr");
        assertEquals(List.of(RejectionCode.SIZE_GAP), rejections(engine(), orange(), tiny));
    }

    @Test
    void sizeGapBoundaries() {
        Community m = community("c-azur-m", "sport.football.clubs.azur-fc", SizeBucket.M, "fr");
        Community xs = community("c-azur-xs", "sport.football.clubs.azur-fc", SizeBucket.XS, "fr");
        assertTrue(engine().evaluate(orange(), m, ExcludedPairs.none(), TODAY).eligible());
        Settings wide = Settings.defaults().toBuilder().maxSizeGap(3).build();
        assertTrue(engine(wide).evaluate(orange(), xs, ExcludedPairs.none(), TODAY).eligible());
        Settings strict = Settings.defaults().toBuilder().maxSizeGap(0).build();
        assertEquals(List.of(RejectionCode.SIZE_GAP), rejections(engine(strict), orange(), m));
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().maxSizeGap(4).build());
    }

    @Test
    void commonLanguageOnlyWhenThePlatformRequiresIt() {
        Community en = community("c-azur-en", "sport.football.clubs.azur-fc", SizeBucket.L, "en");
        assertTrue(engine().evaluate(orange(), en, ExcludedPairs.none(), TODAY).eligible());
        Settings strict = Settings.defaults().toBuilder().requireSharedLanguage(true).build();
        assertEquals(List.of(RejectionCode.NO_SHARED_LANGUAGE), rejections(engine(strict), orange(), en));
        Community both = community("c-azur-both", "sport.football.clubs.azur-fc", SizeBucket.L, "en", "fr");
        assertTrue(engine(strict).evaluate(orange(), both, ExcludedPairs.none(), TODAY).eligible());
    }

    @Test
    void cooldownSixtyDaysByDefaultFourteenAtLeast() {
        Community recent = withHistory(orange(), new PastCross("c-azur", TODAY.minusDays(59)));
        assertEquals(List.of(RejectionCode.COOLDOWN), rejections(engine(), recent, azur()));
        Community old = withHistory(orange(), new PastCross("c-azur", TODAY.minusDays(60)));
        assertTrue(engine().evaluate(old, azur(), ExcludedPairs.none(), TODAY).eligible());
        // The latest encounter counts, whichever side recorded it.
        Community azurRecent = withHistory(azur(), new PastCross("c-orange", TODAY.minusDays(10)));
        assertEquals(List.of(RejectionCode.COOLDOWN), rejections(engine(), old, azurRecent));
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().cooldownDays(13).build());
    }

    @Test
    void everyBrokenRuleIsListed() {
        Community busy = withHistory(withStatus(community("c-busy", "food.gastronomy", SizeBucket.XS, "en"),
                Status.excluded()), new PastCross("c-orange", TODAY.minusDays(3)));
        Settings strict = Settings.defaults().toBuilder().requireSharedLanguage(true).build();
        assertEquals(List.of(RejectionCode.NOT_AVAILABLE, RejectionCode.NO_LINK, RejectionCode.SIZE_GAP,
                        RejectionCode.NO_SHARED_LANGUAGE, RejectionCode.COOLDOWN),
                engine(strict).evaluate(orange(), busy, ExcludedPairs.none(), TODAY).rejections());
    }

    @Test
    void otherLimits() {
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().weights(0.5, 0.5, 0.5, 0.5).build());
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().minTopicLevel(Topic.Level.LOW).build());
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().contrast(TensionType.DEBATE, 1.5).build());
        assertThrows(IllegalArgumentException.class, () -> Settings.builder().noSharedLanguageFactor(1.2).build());
        assertNotNull(Settings.builder().minTopicLevel(Topic.Level.HIGH).build());
    }

    @Test
    void theInputHasNoRoomForPeople() {
        // The model only carries group-level fields; a reflective check keeps it that way.
        for (var c : List.of(Community.class, Topic.class, PastCross.class, WeightedTheme.class, Status.class))
            for (var field : c.getRecordComponents())
                assertFalse(field.getName().toLowerCase().matches(".*(user|member|author|person|email|name).*"),
                        c.getSimpleName() + "." + field.getName());
        assertEquals(Set.of("id", "themes", "size", "languages", "status", "history", "topics"),
                Set.of(java.util.Arrays.stream(Community.class.getRecordComponents()).map(r -> r.getName()).toArray()));
    }
}
