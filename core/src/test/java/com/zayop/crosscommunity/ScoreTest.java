package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The three examples of the specification, to the hundredth, and the parts of the score. */
class ScoreTest {

    @Test
    void orangeAndAzurRivalryNeverCrossed() {
        Suggestion s = engine().evaluate(orange(), azur(), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.94, s.score(), 0.005);
        assertEquals(new Components(1.0, 0.8, 1.0, 1.0, 1.0, 1.0), s.components());
        assertEquals(List.of(
                new Reason(Reason.Code.SAME_SUBJECT, Map.of("theme", "sport.football.clubs")),
                new Reason(Reason.Code.TENSION, Map.of("type", "RIVALRY", "intensity", 1,
                        "a", "sport.football.clubs.orange-fc", "b", "sport.football.clubs.azur-fc")),
                new Reason(Reason.Code.SIZE_BALANCE, Map.of("a", "L", "b", "L")),
                new Reason(Reason.Code.NEVER_CROSSED, Map.of()),
                new Reason(Reason.Code.SHARED_LANGUAGE, Map.of("languages", List.of("fr")))), s.reasons());
        assertEquals("test.1", s.taxonomyVersion());
        assertEquals("default", s.settings());
        assertNull(s.window());
    }

    @Test
    void cyclistsAndDriversDebateTwoBucketsApart() {
        Suggestion s = engine().evaluate(velotaf(), drivers(), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.87, s.score(), 0.005);
        assertEquals(1.0, s.components().contrast());
        assertEquals(1.0 / 3, s.components().balance(), 1e-9);
    }

    @Test
    void sfReadersAndFilmLoversComplementCrossed90DaysAgo() {
        Community readers = withHistory(sfReaders(), new PastCross("c-sf-films", TODAY.minusDays(90)));
        Suggestion s = engine().evaluate(readers, sfFilms(), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.77, s.score(), 0.005);
        assertEquals(0.5, s.components().novelty());
        assertTrue(s.has(Reason.Code.LAST_CROSSED));
        assertEquals(List.of("en"), s.reasons().getLast().details().get("languages"));
    }

    @Test
    void historyOnEitherSideCounts() {
        Community films = withHistory(sfFilms(), new PastCross("c-sf-readers", TODAY.minusDays(90)));
        assertEquals(0.77, engine().evaluate(sfReaders(), films, ExcludedPairs.none(), TODAY).suggestion().score(), 0.005);
    }

    @Test
    void proximityFollowsTheClosestCommonAncestor() {
        // football ↔ basketball: same domain only (P = 1/3); clubs ↔ basketball is the most specific link.
        Community club = orange();
        Community basket = community("c-basket", "sport.basketball", SizeBucket.L, "fr");
        Suggestion s = engine().evaluate(club, basket, ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(1.0 / 3, s.components().proximity(), 1e-9);
        assertEquals("CONTRAST", s.reasons().get(1).details().get("type"));
        assertEquals("sport.football.clubs", s.reasons().get(1).details().get("a"));
        assertEquals(Reason.Code.SAME_DOMAIN, s.reasons().getFirst().code());

        // A discipline-level theme uses the general link.
        Community football = community("c-foot", "sport.football", SizeBucket.L, "fr");
        Suggestion g = engine().evaluate(football, basket, ExcludedPairs.none(), TODAY).suggestion();
        assertEquals("RIVALRY", g.reasons().get(1).details().get("type"));
    }

    @Test
    void noCommonLanguageLowersTheScoreWithoutExcluding() {
        Community fr = orange();
        Community en = community("c-azur-en", "sport.football.clubs.azur-fc", SizeBucket.L, "en");
        Suggestion s = engine().evaluate(fr, en, ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.94 * 0.9, s.score(), 1e-4);
        assertTrue(s.has(Reason.Code.NO_SHARED_LANGUAGE));
    }

    @Test
    void aSecondaryThemeCountsForHalf() {
        Community mixed = new Community("c-mixed", List.of(WeightedTheme.main("food.gastronomy"),
                WeightedTheme.secondary("sport.football.clubs.azur-fc")), SizeBucket.L, Set.of("fr"), Status.available(), List.of());
        Suggestion s = engine().evaluate(orange(), mixed, ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.94 * 0.5, s.score(), 1e-4);
        assertEquals("sport.football.clubs.azur-fc", s.themeB());
        assertTrue(s.has(Reason.Code.THEME_WEIGHT));
    }

    @Test
    void theBestPairOfThemesWins() {
        Community mixed = new Community("c-mixed", List.of(WeightedTheme.secondary("food.nutrition"),
                WeightedTheme.main("sport.football.clubs.azur-fc")), SizeBucket.L, Set.of("fr"), Status.available(), List.of());
        Suggestion s = engine().evaluate(orange(), mixed, ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.94, s.score(), 0.005);
    }

    @Test
    void customWeightsAreUsedAndNamed() {
        Settings custom = Settings.defaults().toBuilder().weights(0.25, 0.25, 0.25, 0.25).name("zayop-2026").build();
        Suggestion s = engine(custom).evaluate(orange(), azur(), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.95, s.score(), 1e-9);
        assertEquals("zayop-2026", s.settings());
    }
}
