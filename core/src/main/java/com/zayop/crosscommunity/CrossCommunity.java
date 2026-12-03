package com.zayop.crosscommunity;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * The Cross-Community engine: hard rules, score, pairing and reasons.
 *
 * <p>Deterministic: the same communities, settings and day always give the same suggestions, in the same order.
 * Ties are broken by identifiers, never by chance. The engine is immutable and thread-safe.
 *
 * <pre>{@code
 * var engine = CrossCommunity.builder()
 *     .taxonomy(Taxonomies.bundled())
 *     .tensions(TensionGraphs.bundled())
 *     .settings(Settings.defaults())
 *     .build();
 * List<Suggestion> best = engine.suggestFor(orange, candidates, 5);
 * List<Suggestion> week = engine.pairAll(allCommunities, ExcludedPairs.none());
 * }</pre>
 */
public final class CrossCommunity {
    /** A shared topic only counts between communities of the same discipline (level 2) or closer. */
    public static final int TOPIC_MIN_SHARED_DEPTH = 2;

    /** Order of suggestions: score, then identifiers. */
    public static final Comparator<Suggestion> ORDER = Comparator.comparingDouble(Suggestion::score).reversed()
            .thenComparing(Suggestion::a).thenComparing(Suggestion::b);

    private final Taxonomy taxonomy;
    private final TensionGraph tensions;
    private final Settings settings;
    private final Clock clock;

    private CrossCommunity(Builder b) {
        this.taxonomy = Objects.requireNonNull(b.taxonomy, "taxonomy");
        this.tensions = b.tensions != null ? b.tensions : TensionGraph.empty("none");
        this.settings = b.settings != null ? b.settings : Settings.defaults();
        this.clock = b.clock != null ? b.clock : Clock.systemUTC();
        this.tensions.checkAgainst(taxonomy);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Taxonomy taxonomy() {
        return taxonomy;
    }

    public TensionGraph tensions() {
        return tensions;
    }

    public Settings settings() {
        return settings;
    }

    // ---------------------------------------------------------------- questions

    /** "Who should this community meet?": the {@code k} best partners, today. */
    public List<Suggestion> suggestFor(Community community, Collection<Community> candidates, int k) {
        return suggestFor(community, candidates, k, ExcludedPairs.none(), today());
    }

    /** "Who should this community meet?": the {@code k} best partners on {@code asOf}, best first. */
    public List<Suggestion> suggestFor(Community community, Collection<Community> candidates, int k,
                                       ExcludedPairs excluded, LocalDate asOf) {
        if (k < 1) throw new IllegalArgumentException("k must be 1 or more");
        checkUniqueIds(candidates);
        List<Suggestion> out = new ArrayList<>();
        for (Community c : candidates) {
            if (c.id().equals(community.id())) continue;
            Evaluation e = evaluate(community, c, excluded, asOf);
            if (e.eligible()) out.add(e.suggestion());
        }
        out.sort(ORDER);
        return out.size() > k ? List.copyOf(out.subList(0, k)) : List.copyOf(out);
    }

    /** "Which encounters this week?": a batch where each community appears at most once, today. */
    public List<Suggestion> pairAll(Collection<Community> communities, ExcludedPairs excluded) {
        return pairAll(communities, excluded, today());
    }

    /**
     * "Which encounters this week?": a batch where each community appears at most once. Takes the best pair,
     * removes its two communities, and starts again. In each suggestion {@code a} is the smaller identifier.
     */
    public List<Suggestion> pairAll(Collection<Community> communities, ExcludedPairs excluded, LocalDate asOf) {
        checkUniqueIds(communities);
        List<Community> sorted = new ArrayList<>(communities);
        sorted.sort(Comparator.comparing(Community::id));
        List<Suggestion> all = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++)
            for (int j = i + 1; j < sorted.size(); j++) {
                Evaluation e = evaluate(sorted.get(i), sorted.get(j), excluded, asOf);
                if (e.eligible()) all.add(e.suggestion());
            }
        all.sort(ORDER);
        Set<String> used = new HashSet<>();
        List<Suggestion> out = new ArrayList<>();
        for (Suggestion s : all)
            if (!used.contains(s.a()) && !used.contains(s.b())) {
                out.add(s);
                used.add(s.a());
                used.add(s.b());
            }
        return List.copyOf(out);
    }

    /** One pair, today, without excluded pairs. */
    public Evaluation evaluate(Community a, Community b) {
        return evaluate(a, b, ExcludedPairs.none(), today());
    }

    /** One pair: the suggestion with its reasons, or every hard rule it breaks. */
    public Evaluation evaluate(Community a, Community b, ExcludedPairs excluded, LocalDate asOf) {
        Objects.requireNonNull(excluded, "excluded");
        Objects.requireNonNull(asOf, "asOf");
        if (a.id().equals(b.id())) return new Evaluation(a.id(), b.id(), null, List.of(RejectionCode.SAME_COMMUNITY));

        Set<RejectionCode> rejections = EnumSet.noneOf(RejectionCode.class);
        boolean knownThemes = knownThemes(a) && knownThemes(b);
        if (!knownThemes) rejections.add(RejectionCode.UNKNOWN_THEME);
        if (!a.status().isAvailableOn(asOf) || !b.status().isAvailableOn(asOf)) rejections.add(RejectionCode.NOT_AVAILABLE);
        if (excluded.contains(a.id(), b.id())) rejections.add(RejectionCode.EXCLUDED_PAIR);
        if (a.size().gap(b.size()) > settings.maxSizeGap()) rejections.add(RejectionCode.SIZE_GAP);

        Set<String> languages = new TreeSet<>(a.languages());
        languages.retainAll(b.languages());
        if (languages.isEmpty() && settings.requireSharedLanguage()) rejections.add(RejectionCode.NO_SHARED_LANGUAGE);

        LocalDate last = lastCross(a, b);
        long days = last == null ? -1 : ChronoUnit.DAYS.between(last, asOf);
        if (last != null && days < settings.cooldownDays()) rejections.add(RejectionCode.COOLDOWN);

        Candidate best = null;
        if (knownThemes) {
            List<Candidate> candidates = candidates(a, b);
            List<Candidate> allowed = candidates.stream().filter(Candidate::allowed).toList();
            if (candidates.isEmpty()) rejections.add(RejectionCode.NO_LINK);
            else if (allowed.isEmpty()) rejections.add(RejectionCode.INTENSITY_TOO_HIGH);
            else best = best(allowed, a, b, languages, days);
        }
        if (!rejections.isEmpty()) return new Evaluation(a.id(), b.id(), null, List.copyOf(rejections));
        return new Evaluation(a.id(), b.id(), suggestion(best, a, b, languages, last, days, asOf), List.of());
    }

    // ---------------------------------------------------------------- candidates and score

    /** A way to bring two communities together: a link of the graph, or a shared topic, for one pair of themes. */
    private record Candidate(int order, WeightedTheme ta, WeightedTheme tb, Tension link, Topic topicA, Topic topicB,
                             TensionType type, int intensity, boolean curated, boolean allowed) {
        boolean isTopic() {
            return topicA != null;
        }
    }

    private List<Candidate> candidates(Community a, Community b) {
        List<Candidate> out = new ArrayList<>();
        int order = 0;
        for (WeightedTheme ta : a.themes()) {
            for (WeightedTheme tb : b.themes()) {
                var link = tensions.find(ta.themeId(), tb.themeId());
                if (link.isPresent()) {
                    Tension t = link.get();
                    out.add(new Candidate(order++, ta, tb, t, null, null, t.type(), t.intensity(), false,
                            t.intensity() <= settings.maxIntensity()));
                }
                String common = Taxonomy.commonAncestor(ta.themeId(), tb.themeId());
                if (common == null || Taxonomy.depth(common) < TOPIC_MIN_SHARED_DEPTH) continue;
                for (Topic pa : a.topics()) {
                    if (pa.level().compareTo(settings.minTopicLevel()) < 0) continue;
                    for (Topic pb : b.topics()) {
                        if (!pb.key().equals(pa.key()) || pb.level().compareTo(settings.minTopicLevel()) < 0) continue;
                        boolean curated = pa.curated() && pb.curated();
                        int intensity = Math.max(pa.intensity(), pb.intensity());
                        int limit = curated ? settings.maxCuratedTopicIntensity() : settings.maxIntensity();
                        Topic.EventType event = pa.event() != null ? pa.event() : pb.event();
                        TensionType type = event == null ? TensionType.COMPLEMENT : event.tension();
                        out.add(new Candidate(order++, ta, tb, null, pa, pb, type, intensity, curated, intensity <= limit));
                    }
                }
            }
        }
        return out;
    }

    private Candidate best(List<Candidate> allowed, Community a, Community b, Set<String> languages, long days) {
        Candidate best = null;
        double bestScore = -1;
        for (Candidate c : allowed) {
            double s = round(score(c, a, b, languages, days));
            // Ties: a shared topic first (it is current), then the order of the themes and topics.
            if (s > bestScore || (s == bestScore && c.isTopic() && !best.isTopic())) {
                best = c;
                bestScore = s;
            }
        }
        return best;
    }

    private Components components(Candidate c, Community a, Community b, Set<String> languages, long days) {
        double p;
        if (c.isTopic()) p = 1.0;
        else {
            String common = Taxonomy.commonAncestor(c.ta().themeId(), c.tb().themeId());
            p = common == null ? 0.0 : Math.min(1.0, Taxonomy.depth(common) / 3.0);
        }
        double contrast = settings.contrast(c.type());
        double balance = 1.0 - a.size().gap(b.size()) / 3.0;
        double novelty = days < 0 ? 1.0 : Math.min(1.0, (double) days / settings.noveltyHorizonDays());
        double weight = c.ta().weight() * c.tb().weight();
        double language = languages.isEmpty() ? settings.noSharedLanguageFactor() : 1.0;
        return new Components(p, contrast, balance, novelty, weight, language);
    }

    private double score(Candidate c, Community a, Community b, Set<String> languages, long days) {
        Components k = components(c, a, b, languages, days);
        return (settings.weightProximity() * k.proximity() + settings.weightContrast() * k.contrast()
                + settings.weightBalance() * k.balance() + settings.weightNovelty() * k.novelty())
                * k.themeWeight() * k.languageFactor();
    }

    private Suggestion suggestion(Candidate c, Community a, Community b, Set<String> languages, LocalDate last,
                                  long days, LocalDate asOf) {
        Components k = components(c, a, b, languages, days);
        double score = round(score(c, a, b, languages, days));
        List<Reason> reasons = new ArrayList<>();

        String common = Taxonomy.commonAncestor(c.ta().themeId(), c.tb().themeId());
        if (common != null) {
            int depth = Taxonomy.depth(common);
            Reason.Code code = depth >= 3 ? Reason.Code.SAME_SUBJECT
                    : depth == 2 ? Reason.Code.SAME_DISCIPLINE : Reason.Code.SAME_DOMAIN;
            reasons.add(Reason.of(code, "theme", common));
        }

        DateWindow window = null;
        if (c.isTopic()) {
            Topic.EventType event = c.topicA().event() != null ? c.topicA().event() : c.topicB().event();
            LocalDate date = c.topicA().date() != null ? c.topicA().date() : c.topicB().date();
            if (date != null) {
                LocalDate from = date.minusDays(settings.topicWindowDays()), to = date.plusDays(settings.topicWindowDays());
                if (!to.isBefore(asOf)) window = new DateWindow(from.isBefore(asOf) ? asOf : from, to);
            }
            reasons.add(Reason.of(Reason.Code.SHARED_TOPIC,
                    "key", c.topicA().key(),
                    "levelA", c.topicA().level().name(),
                    "levelB", c.topicB().level().name(),
                    "event", event == null ? null : event.name(),
                    "date", date == null ? null : date.toString(),
                    "windowFrom", window == null ? null : window.from().toString(),
                    "windowTo", window == null ? null : window.to().toString(),
                    "type", c.type().name(),
                    "intensity", c.intensity(),
                    "curated", c.curated()));
        } else {
            reasons.add(Reason.of(Reason.Code.TENSION,
                    "type", c.type().name(), "intensity", c.intensity(), "a", c.link().a(), "b", c.link().b()));
        }
        if (k.themeWeight() < 1.0)
            reasons.add(Reason.of(Reason.Code.THEME_WEIGHT, "a", c.ta().weight(), "b", c.tb().weight()));
        reasons.add(Reason.of(Reason.Code.SIZE_BALANCE, "a", a.size().name(), "b", b.size().name()));
        if (last == null) reasons.add(Reason.of(Reason.Code.NEVER_CROSSED));
        else reasons.add(Reason.of(Reason.Code.LAST_CROSSED, "date", last.toString(), "days", days));
        if (languages.isEmpty()) reasons.add(Reason.of(Reason.Code.NO_SHARED_LANGUAGE));
        else reasons.add(Reason.of(Reason.Code.SHARED_LANGUAGE, "languages", List.copyOf(languages)));

        return new Suggestion(a.id(), b.id(), score, c.ta().themeId(), c.tb().themeId(), k, reasons, window,
                taxonomy.version(), tensions.version(), settings.name());
    }

    // ---------------------------------------------------------------- helpers

    private boolean knownThemes(Community c) {
        for (WeightedTheme t : c.themes()) if (!taxonomy.contains(t.themeId())) return false;
        return true;
    }

    private static LocalDate lastCross(Community a, Community b) {
        LocalDate last = null;
        for (PastCross p : a.history()) if (p.otherId().equals(b.id()) && (last == null || p.date().isAfter(last))) last = p.date();
        for (PastCross p : b.history()) if (p.otherId().equals(a.id()) && (last == null || p.date().isAfter(last))) last = p.date();
        return last;
    }

    private static void checkUniqueIds(Collection<Community> communities) {
        Set<String> ids = new HashSet<>();
        for (Community c : communities)
            if (!ids.add(c.id())) throw new IllegalArgumentException("duplicate community id " + c.id());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    static double round(double v) {
        return Math.round(v * 10_000.0) / 10_000.0;
    }

    public static final class Builder {
        private Taxonomy taxonomy;
        private TensionGraph tensions;
        private Settings settings;
        private Clock clock;

        private Builder() {
        }

        /** The theme map (required). */
        public Builder taxonomy(Taxonomy taxonomy) {
            this.taxonomy = taxonomy;
            return this;
        }

        /** The tension graph (empty by default: only shared topics bring communities together). */
        public Builder tensions(TensionGraph tensions) {
            this.tensions = tensions;
            return this;
        }

        /** The settings ({@link Settings#defaults()} by default). */
        public Builder settings(Settings settings) {
            this.settings = settings;
            return this;
        }

        /** The clock that gives "today" for the methods without a date (UTC system clock by default). */
        public Builder clock(Clock clock) {
            this.clock = clock;
            return this;
        }

        /**
         * @throws IllegalArgumentException when the tension graph names a theme missing from the map
         */
        public CrossCommunity build() {
            return new CrossCommunity(this);
        }
    }
}
