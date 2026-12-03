package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Current topics: a shared subject, discussed now in two groups of the same discipline. */
class TopicTest {
    static final java.time.LocalDate DERBY_DAY = TODAY.plusDays(3);

    static Topic derby(Topic.Level level) {
        return Topic.event("agenda:derby", level, Topic.EventType.MATCH, DERBY_DAY, 1);
    }

    static Community vert() {
        return community("c-vert", "sport.football.clubs.vert-fc", SizeBucket.L, "fr");
    }

    @Test
    void aSharedMatchBringsTwoClubsTogetherWithoutALink() {
        Suggestion s = engine().evaluate(withTopics(orange(), derby(Topic.Level.HIGH)),
                withTopics(vert(), derby(Topic.Level.MEDIUM)), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(new Components(1.0, 0.8, 1.0, 1.0, 1.0, 1.0), s.components());
        assertEquals(0.94, s.score(), 0.005);
        assertTrue(s.has(Reason.Code.SHARED_TOPIC));
        assertFalse(s.has(Reason.Code.TENSION));
        Reason topic = s.reasons().get(1);
        assertEquals("agenda:derby", topic.details().get("key"));
        assertEquals("HIGH", topic.details().get("levelA"));
        assertEquals("MEDIUM", topic.details().get("levelB"));
        assertEquals("MATCH", topic.details().get("event"));
        assertEquals(new DateWindow(DERBY_DAY.minusDays(1), DERBY_DAY.plusDays(1)), s.window());
    }

    @Test
    void lowLevelTopicsDoNotCount() {
        var e = engine().evaluate(withTopics(orange(), derby(Topic.Level.HIGH)),
                withTopics(vert(), derby(Topic.Level.LOW)), ExcludedPairs.none(), TODAY);
        assertEquals(List.of(RejectionCode.NO_LINK), e.rejections());
        Settings high = Settings.defaults().toBuilder().minTopicLevel(Topic.Level.HIGH).build();
        var h = engine(high).evaluate(withTopics(orange(), derby(Topic.Level.HIGH)),
                withTopics(vert(), derby(Topic.Level.MEDIUM)), ExcludedPairs.none(), TODAY);
        assertEquals(List.of(RejectionCode.NO_LINK), h.rejections());
    }

    @Test
    void topicsNeedTheSameDiscipline() {
        Topic tag = Topic.hashtag("#weekend", Topic.Level.HIGH);
        Community food = withTopics(community("c-food", "food.gastronomy", SizeBucket.L, "fr"), tag);
        var e = engine().evaluate(withTopics(orange(), tag), food, ExcludedPairs.none(), TODAY);
        assertEquals(List.of(RejectionCode.NO_LINK), e.rejections());
        // Same domain only (football and basketball) is not enough for a topic, but their link still works.
        Community basket = withTopics(community("c-basket", "sport.basketball", SizeBucket.L, "fr"), tag);
        Suggestion s = engine().evaluate(withTopics(orange(), tag), basket, ExcludedPairs.none(), TODAY).suggestion();
        assertTrue(s.has(Reason.Code.TENSION));
    }

    @Test
    void aHashtagCountsAsAComplementWithoutWindow() {
        Topic tag = Topic.hashtag("#mercato", Topic.Level.MEDIUM);
        Suggestion s = engine().evaluate(withTopics(orange(), tag), withTopics(vert(), tag),
                ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(0.7, s.components().contrast());
        assertNull(s.window());
        assertEquals(false, s.reasons().get(1).details().get("curated"));
    }

    @Test
    void deepConflictsOnlyFromTheTeamsAgenda() {
        Community left = community("c-left", "politics.parties.left", SizeBucket.L, "fr");
        Community right = community("c-right", "politics.parties.right", SizeBucket.L, "fr");
        Topic election = Topic.event("agenda:election", Topic.Level.HIGH, Topic.EventType.ELECTION, TODAY.plusDays(10), 3);
        Suggestion s = engine().evaluate(withTopics(left, election), withTopics(right, election),
                ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(1.0, s.components().contrast());
        assertEquals(3, s.reasons().get(1).details().get("intensity"));

        // The same intensity from a plain hashtag (not curated) is refused.
        Topic loose = new Topic("#election", Topic.Level.HIGH, Topic.EventType.ELECTION, TODAY.plusDays(10), false, 3);
        assertEquals(List.of(RejectionCode.INTENSITY_TOO_HIGH), engine().evaluate(withTopics(left, loose),
                withTopics(right, loose), ExcludedPairs.none(), TODAY).rejections());

        // A platform can turn deep conflicts off entirely.
        Settings calm = Settings.defaults().toBuilder().maxCuratedTopicIntensity(2).build();
        assertEquals(List.of(RejectionCode.INTENSITY_TOO_HIGH), engine(calm).evaluate(withTopics(left, election),
                withTopics(right, election), ExcludedPairs.none(), TODAY).rejections());
    }

    @Test
    void theWindowNeverStartsInThePast() {
        Topic today = Topic.event("agenda:today", Topic.Level.HIGH, Topic.EventType.MATCH, TODAY, 1);
        Suggestion s = engine().evaluate(withTopics(orange(), today), withTopics(vert(), today),
                ExcludedPairs.none(), TODAY).suggestion();
        assertEquals(new DateWindow(TODAY, TODAY.plusDays(1)), s.window());
        Topic past = Topic.event("agenda:past", Topic.Level.HIGH, Topic.EventType.MATCH, TODAY.minusDays(3), 1);
        Suggestion p = engine().evaluate(withTopics(orange(), past), withTopics(vert(), past),
                ExcludedPairs.none(), TODAY).suggestion();
        assertNull(p.window());
    }

    @Test
    void aTopicBeatsAnEqualLink() {
        // Orange and Azur have a rivalry link; the derby gives the same score, and wins because it is current.
        Suggestion s = engine().evaluate(withTopics(orange(), derby(Topic.Level.HIGH)),
                withTopics(azur(), derby(Topic.Level.HIGH)), ExcludedPairs.none(), TODAY).suggestion();
        assertTrue(s.has(Reason.Code.SHARED_TOPIC));
        assertNotNull(s.window());
    }
}
