package com.zayop.crosscommunity.data;

import static org.junit.jupiter.api.Assertions.*;

import com.zayop.crosscommunity.Settings;
import com.zayop.crosscommunity.SizeBucket;
import com.zayop.crosscommunity.Status;
import com.zayop.crosscommunity.Topic;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class FormatsTest {

    static InputStream json(String s) {
        return new ByteArrayInputStream(s.replace('\'', '"').getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void aCommunityFile() {
        var f = CommunityFile.read(json("""
                {'asOf': '2026-12-03',
                 'communities': [
                   {'id': 'a', 'themes': ['sport.football', {'id': 'news.society', 'weight': 0.5}], 'size': 'L',
                    'languages': ['fr'], 'status': {'state': 'IN_CROSS', 'until': '2026-12-10'},
                    'history': [{'other': 'b', 'date': '2026-11-22'}],
                    'topics': [{'key': '#derby', 'level': 'HIGH', 'event': 'MATCH', 'date': '2026-12-06', 'curated': true}]},
                   {'id': 'b', 'themes': ['sport.basketball'], 'size': 'XS', 'status': 'EXCLUDED'}],
                 'excludedPairs': [['b', 'a']]}"""));
        assertEquals(LocalDate.of(2026, 12, 3), f.asOf());
        var a = f.communities().get(0);
        assertEquals(0.5, a.themes().get(1).weight());
        assertEquals(SizeBucket.L, a.size());
        assertEquals(Status.inCrossUntil(LocalDate.of(2026, 12, 10)), a.status());
        assertEquals(Topic.EventType.MATCH, a.topics().get(0).event());
        assertEquals(1, a.topics().get(0).intensity());
        assertEquals(Status.excluded(), f.communities().get(1).status());
        assertTrue(f.excludedPairs().contains("a", "b"));
    }

    @Test
    void noRoomForPeople() {
        var e = assertThrows(IllegalArgumentException.class, () -> CommunityFile.read(json(
                "{'communities': [{'id': 'a', 'themes': ['sport'], 'size': 'L', 'memberIds': ['u1']}]}")));
        assertTrue(e.getMessage().contains("unknown field \"memberIds\""), e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> CommunityFile.read(json(
                "{'communities': [{'id': 'a', 'themes': ['sport'], 'size': 'L', 'topics': [{'key': '#x', 'level': 'HIGH', 'authors': 7}]}]}")));
        assertThrows(IllegalArgumentException.class, () -> CommunityFile.read(json(
                "{'communities': [{'id': 'a', 'themes': ['sport'], 'size': 1200}]}")));
    }

    @Test
    void clearErrors() {
        var e = assertThrows(IllegalArgumentException.class, () -> CommunityFile.read(json(
                "{'communities': [{'id': 'a', 'themes': ['sport'], 'size': 'HUGE'}]}")));
        assertTrue(e.getMessage().contains("communities[0] (a)"), e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> CommunityFile.read(json(
                "{'communities': [{'id': 'a', 'themes': ['sport'], 'size': 'L', 'history': [{'other': 'b', 'date': '22/11/2026'}]}]}")));
    }

    @Test
    void settingsRoundTrip() {
        Settings s = SettingsJson.read(json("{'name': 'zayop', 'maxIntensity': 1, 'contrast': {'DEBATE': 0.95}, 'requireSharedLanguage': true}"));
        assertEquals("zayop", s.name());
        assertEquals(1, s.maxIntensity());
        assertEquals(0.95, s.contrast(com.zayop.crosscommunity.TensionType.DEBATE));
        assertTrue(s.requireSharedLanguage());
        assertEquals(60, s.cooldownDays());
        Settings back = SettingsJson.read(json(SuggestionsJson.write(SettingsJson.toJson(s)).replace('"', '\'')));
        assertEquals(s.toString(), back.toString());
        assertThrows(IllegalArgumentException.class, () -> SettingsJson.read(json("{'maxSizeGap': 5}")));
    }

    @Test
    void aTaxonomyWithAPlainTextRationale() {
        var g = TensionGraphs.read(json("{'version': 'x', 'tensions': [{'a': 'p', 'b': 'q', 'type': 'DEBATE', 'intensity': 2, 'rationale': 'texte'}]}"));
        assertEquals("texte", g.tensions().get(0).rationale().get("und"));
        assertThrows(IllegalArgumentException.class, () -> TensionGraphs.read(json(
                "{'version': 'x', 'tensions': [{'a': 'p', 'b': 'q', 'type': 'FEUD', 'intensity': 2}]}")));
    }
}
