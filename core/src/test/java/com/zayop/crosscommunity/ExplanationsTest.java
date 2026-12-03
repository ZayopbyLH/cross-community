package com.zayop.crosscommunity;

import static com.zayop.crosscommunity.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ExplanationsTest {

    @Test
    void oneLineInFrenchAndEnglish() {
        Suggestion s = engine().evaluate(orange(), azur(), ExcludedPairs.none(), TODAY).suggestion();
        assertEquals("même sujet : clubs · rivalité amicale · même taille · jamais croisées · fr",
                Explanations.line(s, TAXONOMY, "fr"));
        assertEquals("same subject: clubs · friendly rivalry · same size · never crossed · fr",
                Explanations.line(s, TAXONOMY, "en"));
    }

    @Test
    void topicsAndHistory() {
        Topic derby = Topic.event("#derby", Topic.Level.HIGH, Topic.EventType.MATCH, java.time.LocalDate.of(2026, 12, 6), 1);
        Community vert = withHistory(community("c-vert", "sport.football.clubs.vert-fc", SizeBucket.M, "en"),
                new PastCross("c-orange", TODAY.minusDays(120)));
        Suggestion s = engine().evaluate(withTopics(orange(), derby), withTopics(vert, derby),
                ExcludedPairs.none(), TODAY).suggestion();
        assertEquals("même sujet : clubs · #derby discuté dans les deux groupes (fort) · match le 6 déc. · "
                        + "tailles proches · dernier cross il y a 120 jours · aucune langue commune",
                Explanations.line(s, TAXONOMY, "fr"));
    }
}
