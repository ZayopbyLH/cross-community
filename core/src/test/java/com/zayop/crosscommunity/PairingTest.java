package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** "Who should this community meet?", "which encounters this week?", and determinism. */
class PairingTest {

    static List<Community> all() {
        return List.of(orange(), azur(), velotaf(), drivers(), sfReaders(), sfFilms(),
                community("c-azur-2", "sport.football.clubs.azur-fc", SizeBucket.M, "fr"),
                community("c-basket", "sport.basketball", SizeBucket.L, "fr"),
                community("c-gastro", "food.gastronomy", SizeBucket.M, "fr"),
                community("c-nutri", "food.nutrition", SizeBucket.M, "fr"));
    }

    @Test
    void suggestForRanksAndCutsAtK() {
        List<Suggestion> best = engine().suggestFor(orange(), all(), 2, ExcludedPairs.none(), TODAY);
        assertEquals(2, best.size());
        assertEquals("c-azur", best.get(0).b());
        assertEquals("c-azur-2", best.get(1).b());
        assertTrue(best.get(0).score() >= best.get(1).score());
        best.forEach(s -> assertEquals("c-orange", s.a()));
        assertEquals(3, engine().suggestFor(orange(), all(), 10, ExcludedPairs.none(), TODAY).size());
    }

    @Test
    void tiesAreBrokenByIdentifiers() {
        Community a1 = community("c-b", "sport.football.clubs.azur-fc", SizeBucket.L, "fr");
        Community a2 = community("c-a", "sport.football.clubs.azur-fc", SizeBucket.L, "fr");
        List<Suggestion> s = engine().suggestFor(orange(), List.of(a1, a2), 5, ExcludedPairs.none(), TODAY);
        assertEquals(s.get(0).score(), s.get(1).score());
        assertEquals(List.of("c-a", "c-b"), s.stream().map(Suggestion::b).toList());
    }

    @Test
    void pairAllUsesEachCommunityOnceAndTakesTheBestFirst() {
        List<Suggestion> week = engine().pairAll(all(), ExcludedPairs.none(), TODAY);
        Set<String> seen = new HashSet<>();
        for (Suggestion s : week) {
            assertTrue(seen.add(s.a()), s.a());
            assertTrue(seen.add(s.b()), s.b());
            assertTrue(s.a().compareTo(s.b()) < 0);
        }
        assertEquals(List.of("c-azur|c-orange", "c-drivers|c-velotaf", "c-sf-films|c-sf-readers",
                        "c-gastro|c-nutri", "c-azur-2|c-basket"),
                week.stream().map(s -> s.a() + "|" + s.b()).toList());
        for (int i = 1; i < week.size(); i++) assertTrue(week.get(i - 1).score() >= week.get(i).score());
    }

    @Test
    void sameInputSameOutputWhateverTheOrder() {
        CrossCommunity engine = engine();
        List<Suggestion> first = engine.pairAll(all(), ExcludedPairs.none(), TODAY);
        for (long seed = 1; seed <= 20; seed++) {
            List<Community> shuffled = new ArrayList<>(all());
            Collections.shuffle(shuffled, new Random(seed));
            assertEquals(first, engine.pairAll(shuffled, ExcludedPairs.none(), TODAY));
            assertEquals(engine.suggestFor(orange(), all(), 5, ExcludedPairs.none(), TODAY),
                    engine.suggestFor(orange(), shuffled, 5, ExcludedPairs.none(), TODAY));
        }
        // A second engine built from the same data gives the same answer.
        assertEquals(first, engine().pairAll(all(), ExcludedPairs.none(), TODAY));
    }

    @Test
    void duplicateIdentifiersAreRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> engine().pairAll(List.of(orange(), orange()), ExcludedPairs.none(), TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> engine().suggestFor(orange(), List.of(azur(), azur()), 5, ExcludedPairs.none(), TODAY));
    }

    @Test
    void theCommunityItselfIsSkipped() {
        assertEquals(1, engine().suggestFor(orange(), List.of(orange(), azur()), 5, ExcludedPairs.none(), TODAY).size());
    }

    @Test
    void todayComesFromTheClock() {
        var clock = java.time.Clock.fixed(TODAY.atStartOfDay(java.time.ZoneOffset.UTC).toInstant(), java.time.ZoneOffset.UTC);
        CrossCommunity engine = CrossCommunity.builder().taxonomy(TAXONOMY).tensions(TENSIONS).clock(clock).build();
        Community recent = withHistory(orange(), new PastCross("c-azur", TODAY.minusDays(59)));
        assertEquals(List.of(RejectionCode.COOLDOWN), engine.evaluate(recent, azur()).rejections());
        assertEquals(engine.pairAll(all(), ExcludedPairs.none()), engine.pairAll(all(), ExcludedPairs.none(), TODAY));
    }

    @Test
    void swappedKeepsTheScoreAndTurnsTheSides() {
        Suggestion s = engine().evaluate(velotaf(), drivers(), ExcludedPairs.none(), TODAY).suggestion();
        Suggestion t = s.swapped();
        assertEquals(s.score(), t.score());
        assertEquals("c-drivers", t.a());
        assertEquals("XL", t.reasons().stream().filter(r -> r.code() == Reason.Code.SIZE_BALANCE).findFirst()
                .orElseThrow().details().get("a"));
    }
}
