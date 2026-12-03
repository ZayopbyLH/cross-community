package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModelTest {

    @Test
    void sizeBuckets() {
        assertEquals(SizeBucket.XS, SizeBucket.of(0));
        assertEquals(SizeBucket.XS, SizeBucket.of(49));
        assertEquals(SizeBucket.S, SizeBucket.of(50));
        assertEquals(SizeBucket.M, SizeBucket.of(999));
        assertEquals(SizeBucket.L, SizeBucket.of(1_000));
        assertEquals(SizeBucket.XL, SizeBucket.of(24_999));
        assertEquals(SizeBucket.XXL, SizeBucket.of(25_000));
        assertEquals(2, SizeBucket.M.gap(SizeBucket.XL));
        assertThrows(IllegalArgumentException.class, () -> SizeBucket.of(-1));
    }

    @Test
    void aCommunityHasOneToThreeThemesAndIsoLanguages() {
        assertThrows(IllegalArgumentException.class, () -> new Community("x", List.of(), SizeBucket.L, Set.of(), Status.available(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Community("x", List.of(WeightedTheme.main("a"),
                WeightedTheme.main("b"), WeightedTheme.main("c"), WeightedTheme.main("d")), SizeBucket.L, Set.of(), Status.available(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Community("x", List.of(WeightedTheme.main("a"),
                WeightedTheme.secondary("a")), SizeBucket.L, Set.of(), Status.available(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> community("x", "sport", SizeBucket.L, "FR"));
        assertThrows(IllegalArgumentException.class, () -> new WeightedTheme("sport", 0));
        assertThrows(IllegalArgumentException.class, () -> new WeightedTheme("sport", 1.5));
    }

    @Test
    void statusRules() {
        assertThrows(NullPointerException.class, () -> new Status(Status.State.IN_CROSS, null));
        assertThrows(IllegalArgumentException.class, () -> new Status(Status.State.AVAILABLE, TODAY));
    }

    @Test
    void theThemeMapNeedsParentsAndValidIds() {
        assertThrows(IllegalArgumentException.class,
                () -> Taxonomy.of("v", List.of(new Theme("sport.football", Map.of()))));
        assertThrows(IllegalArgumentException.class, () -> new Theme("Sport", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Theme("a.b.c.d.e", Map.of()));
        assertEquals("sport.football", Taxonomy.commonAncestor("sport.football.clubs", "sport.football.fans"));
        assertNull(Taxonomy.commonAncestor("sport", "food"));
        assertEquals("sport", Taxonomy.commonAncestor("sport", "sport.football"));
        assertEquals(List.of("a.b.c", "a.b", "a"), Taxonomy.ancestorsOrSelf("a.b.c"));
    }

    @Test
    void theTensionGraphIsChecked() {
        assertThrows(IllegalArgumentException.class, () -> TensionGraph.of("v", List.of(
                new Tension("sport", "sport.football", TensionType.RIVALRY, 1, Map.of()))));
        assertThrows(IllegalArgumentException.class, () -> TensionGraph.of("v", List.of(
                new Tension("sport", "food", TensionType.RIVALRY, 1, Map.of()),
                new Tension("food", "sport", TensionType.DEBATE, 2, Map.of()))));
        TensionGraph unknown = TensionGraph.of("v", List.of(new Tension("sport", "music", TensionType.RIVALRY, 1, Map.of())));
        assertThrows(IllegalArgumentException.class,
                () -> CrossCommunity.builder().taxonomy(TAXONOMY).tensions(unknown).build());
        assertThrows(IllegalArgumentException.class, () -> new Tension("a", "b", TensionType.DEBATE, 4, Map.of()));
    }

    @Test
    void topicsAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> Topic.hashtag(" ", Topic.Level.HIGH));
        assertThrows(IllegalArgumentException.class, () -> new Topic("#x", Topic.Level.HIGH, null, null, false, 0));
        assertThrows(IllegalArgumentException.class, () -> withTopics(orange(),
                Topic.hashtag("#x", Topic.Level.HIGH), Topic.hashtag("#x", Topic.Level.LOW)));
    }

    @Test
    void anEngineWithoutGraphOnlyUsesTopics() {
        CrossCommunity engine = CrossCommunity.builder().taxonomy(TAXONOMY).build();
        assertEquals(List.of(RejectionCode.NO_LINK),
                engine.evaluate(orange(), azur(), ExcludedPairs.none(), TODAY).rejections());
        assertEquals("default", engine.settings().name());
    }
}
