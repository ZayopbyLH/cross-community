package com.zayop.crosscommunity.data;

import static org.junit.jupiter.api.Assertions.*;

import com.zayop.crosscommunity.CrossCommunity;
import com.zayop.crosscommunity.ExcludedPairs;
import com.zayop.crosscommunity.Settings;
import com.zayop.crosscommunity.Taxonomy;
import com.zayop.crosscommunity.Tension;
import com.zayop.crosscommunity.TensionGraph;
import com.zayop.crosscommunity.TensionType;
import org.junit.jupiter.api.Test;

/** The data published in /data: readable, consistent, and following the rules of the specification. */
class BundledDataTest {

    @Test
    void theThemeMap() {
        Taxonomy t = Taxonomies.bundled();
        assertEquals("2026.12.0", t.version());
        assertEquals(140, t.themes().size());
        assertEquals(20, t.themes().stream().filter(x -> x.depth() == 1).count());
        assertEquals("Jeux vidéo", t.theme("gaming").orElseThrow().label("fr"));
        assertEquals("Football", t.theme("sport.football").orElseThrow().label("en"));
        t.themes().forEach(x -> {
            assertNotNull(x.labels().get("fr"), x.id());
            assertNotNull(x.labels().get("en"), x.id());
        });
        assertSame(t, Taxonomies.bundled());
    }

    @Test
    void theTensionGraph() {
        TensionGraph g = TensionGraphs.bundled();
        assertEquals("2026.12.0", g.version());
        assertFalse(g.tensions().isEmpty());
        g.checkAgainst(Taxonomies.bundled());
        for (Tension t : g.tensions()) {
            assertNotNull(t.rationale().get("fr"), t.a() + " / " + t.b());
            assertNotNull(t.rationale().get("en"), t.a() + " / " + t.b());
            // Deep conflicts are only debates, and stay off with the default settings.
            if (t.intensity() == 3) assertEquals(TensionType.DEBATE, t.type());
        }
    }

    @Test
    void anEngineCanBeBuiltFromTheBundledData() {
        CrossCommunity engine = CrossCommunity.builder().taxonomy(Taxonomies.bundled())
                .tensions(TensionGraphs.bundled()).settings(Settings.defaults()).build();
        assertEquals("2026.12.0", engine.taxonomy().version());
        var file = CommunityFile.read(BundledDataTest.class.getResourceAsStream("/communities.json"));
        var week = engine.pairAll(file.communities(), file.excludedPairs(), file.asOf());
        assertFalse(week.isEmpty());
        week.forEach(s -> assertEquals("2026.12.0", s.taxonomyVersion()));
        // Two football Verses share the derby: a match, P = 1, with a window.
        var derby = engine.evaluate(file.communities().get(0), file.communities().get(1), ExcludedPairs.none(), file.asOf());
        assertTrue(derby.eligible());
        assertEquals(1.0, derby.suggestion().components().proximity());
        assertNotNull(derby.suggestion().window());
    }
}
