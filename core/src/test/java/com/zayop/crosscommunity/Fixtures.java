package com.zayop.crosscommunity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A small four-level theme map and tension graph, close to the examples of the specification. */
final class Fixtures {
    static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    static final Taxonomy TAXONOMY = Taxonomy.of("test.1", themes(
            "sport", "sport.football", "sport.football.clubs", "sport.football.clubs.orange-fc",
            "sport.football.clubs.azur-fc", "sport.football.clubs.vert-fc", "sport.basketball",
            "society", "society.mobility", "society.mobility.city", "society.mobility.city.cycling",
            "society.mobility.city.driving",
            "culture", "culture.sf", "culture.sf.adaptations", "culture.sf.adaptations.books",
            "culture.sf.adaptations.films",
            "politics", "politics.parties", "politics.parties.left", "politics.parties.right",
            "food", "food.gastronomy", "food.nutrition"));

    static final TensionGraph TENSIONS = TensionGraph.of("test.1", List.of(
            link("sport.football.clubs.orange-fc", "sport.football.clubs.azur-fc", TensionType.RIVALRY, 1),
            link("society.mobility.city.cycling", "society.mobility.city.driving", TensionType.DEBATE, 2),
            link("culture.sf.adaptations.books", "culture.sf.adaptations.films", TensionType.COMPLEMENT, 1),
            link("politics.parties.left", "politics.parties.right", TensionType.DEBATE, 3),
            link("sport.football", "sport.basketball", TensionType.RIVALRY, 1),
            link("sport.football.clubs", "sport.basketball", TensionType.CONTRAST, 1),
            link("food.gastronomy", "food.nutrition", TensionType.CONTRAST, 2)));

    static CrossCommunity engine() {
        return engine(Settings.defaults());
    }

    static CrossCommunity engine(Settings settings) {
        return CrossCommunity.builder().taxonomy(TAXONOMY).tensions(TENSIONS).settings(settings).build();
    }

    static Community community(String id, String theme, SizeBucket size, String... languages) {
        return new Community(id, List.of(WeightedTheme.main(theme)), size, Set.of(languages), Status.available(), List.of());
    }

    static Community withHistory(Community c, PastCross... history) {
        return new Community(c.id(), c.themes(), c.size(), c.languages(), c.status(), List.of(history), c.topics());
    }

    static Community withStatus(Community c, Status status) {
        return new Community(c.id(), c.themes(), c.size(), c.languages(), status, c.history(), c.topics());
    }

    static Community withTopics(Community c, Topic... topics) {
        return new Community(c.id(), c.themes(), c.size(), c.languages(), c.status(), c.history(), List.of(topics));
    }

    static Community orange() {
        return community("c-orange", "sport.football.clubs.orange-fc", SizeBucket.L, "fr");
    }

    static Community azur() {
        return community("c-azur", "sport.football.clubs.azur-fc", SizeBucket.L, "fr");
    }

    static Community velotaf() {
        return community("c-velotaf", "society.mobility.city.cycling", SizeBucket.M, "fr");
    }

    static Community drivers() {
        return community("c-drivers", "society.mobility.city.driving", SizeBucket.XL, "fr");
    }

    static Community sfReaders() {
        return community("c-sf-readers", "culture.sf.adaptations.books", SizeBucket.S, "fr", "en");
    }

    static Community sfFilms() {
        return community("c-sf-films", "culture.sf.adaptations.films", SizeBucket.M, "en");
    }

    private static List<Theme> themes(String... ids) {
        List<Theme> out = new ArrayList<>();
        for (String id : ids) out.add(new Theme(id, Map.of("en", id.substring(id.lastIndexOf('.') + 1))));
        return out;
    }

    private static Tension link(String a, String b, TensionType type, int intensity) {
        return new Tension(a, b, type, intensity, Map.of("en", "test"));
    }

    private Fixtures() {
    }
}
