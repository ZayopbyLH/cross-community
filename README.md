# Cross-Community Initiative

*[Français](README.fr.md)*

**An open-source Java library that suggests encounters between online communities — and never looks at people.**

Social networks lock everyone in a bubble, because their algorithms rank *people* to keep them scrolling.
The Cross-Community Initiative does the opposite: it only looks at **communities** (their theme, their size, their
languages) and suggests bringing two of them together, for one occasion, around the same subject seen from another
angle — two rival clubs, cyclists and drivers in town, readers and film lovers around an adaptation.

[Zayop](https://zayop.com) is its first user, with the *Cross-Verse*. Any platform that hosts groups (forums, servers,
channels, audio rooms) can use it too. Read the [manifesto](MANIFESTO.md).

## Five rules the code enforces

1. **No personal data.** The input format has no field for a user — no identifier, no behaviour, no individual
   history. You cannot slip one in, even by mistake: the JSON reader refuses unknown fields.
2. **Transparency.** The theme map, the tension graph, the score weights and the rules are public. Every suggestion
   comes with its reasons.
3. **Determinism.** The same inputs always give the same suggestions. No hidden randomness: anyone can redo the
   calculation.
4. **A human decides.** The library suggests. It never starts an encounter: the platform's team chooses, then both
   communities accept.
5. **No engagement optimisation.** The score seeks neither time spent nor clicks. It seeks balanced encounters between
   communities that share a subject and look at it differently.

## How it works

A community is described by group-level fields only:

| Field | Example | Why |
|---|---|---|
| `id` | `c-7f3a` | opaque, for the platform to find the group again |
| `themes` | 1 to 3 themes of the [theme map](data/taxonomy.json), weight 1 (main) or 0.5 (secondary) | subject and angle |
| `size` | `XS` < 50, `S` 50–199, `M` 200–999, `L` 1,000–4,999, `XL` 5,000–24,999, `XXL` ≥ 25,000 | balance; the exact count never leaves the platform |
| `languages` | `fr`, `en` | prefer groups that read each other |
| `status` | available, in an encounter until…, excluded | one encounter at a time |
| `history` | other community, date | vary the encounters |
| `topics` *(optional)* | `#derby`, high, match on 6 Dec | what both groups are discussing now, summarised by the platform |

**Hard rules** rule a pair out before any score: both available; a link in the [tension graph](data/tensions.json)
*or* a current topic shared at medium or high level (same discipline); intensity at most 2 (an event from the team's
agenda may reach 3); size gap at most 2 buckets; a common language only if the platform requires it; 60 days since
their last encounter; not in the platform's excluded pairs. A platform can make these stricter, never looser than
the published limits.

**Score** of an eligible pair, between 0 and 1:

```
S = 0.35 P + 0.30 C + 0.20 E + 0.15 N
```

- **P**, subject proximity: level of the closest common ancestor in the theme map / 3 (same subject 1, same
  discipline 0.67, same domain 0.33; a shared topic gives 1);
- **C**, angle contrast, from the link type: debate 1.0, contrast 0.9, rivalry 0.8, complement 0.7;
- **E**, size balance: 1 − bucket gap / 3;
- **N**, novelty: 1 if they never met, else days since their last encounter / 180, at most 1.

The score is multiplied by the weights of the two themes used, and by 0.9 without a common language.

## Use it

Java 21. Maven coordinates (publication on Maven Central in preparation):

```xml
<dependency>
  <groupId>com.zayop</groupId>
  <artifactId>cross-community-data</artifactId> <!-- brings cross-community-core -->
  <version>0.1.0</version>
</dependency>
```

```java
var engine = CrossCommunity.builder()
    .taxonomy(Taxonomies.bundled())       // theme map 2026.12.0
    .tensions(TensionGraphs.bundled())    // tension graph
    .settings(Settings.defaults())        // weights, intensity ≤ 2, size gap ≤ 2
    .build();

var orange = new Community("c-7f3a",
    List.of(WeightedTheme.main("sport.football")),
    SizeBucket.L, Set.of("fr"), Status.available(), List.of(),
    List.of(Topic.event("#derby", Topic.Level.HIGH, Topic.EventType.MATCH, LocalDate.of(2026, 12, 6), 1)));

List<Suggestion> best = engine.suggestFor(orange, candidates, 5);               // "who should this group meet?"
List<Suggestion> week = engine.pairAll(allCommunities, ExcludedPairs.none());  // a batch, each group at most once
Evaluation why = engine.evaluate(a, b);                                         // score and reasons, or broken rules

String line = Explanations.line(best.get(0), engine.taxonomy(), "fr");
// "même discipline : Football · #derby discuté dans les deux groupes (fort) · match le 6 déc. · même taille · …"
```

| Module | Content | Dependencies |
|---|---|---|
| `cross-community-core` | model, hard rules, score, pairing, reasons | none |
| `cross-community-data` | JSON readers and writers, bundled data | Jackson |
| `cross-community-cli` | command line (runnable jar) | the two above |

### Command line

```
mvn -q package -DskipTests
java -jar cli/target/cross-community.jar pair    --input examples/communities.json --format text --lang fr
java -jar cli/target/cross-community.jar suggest --input examples/communities.json --for v-console-gang
java -jar cli/target/cross-community.jar explain --input examples/communities.json --a v-esport --b v-retro
java -jar cli/target/cross-community.jar themes  --format text
```

See [examples/](examples/) for the input format and the expected results.

## Repository

```
README.md / README.fr.md   this page, in English and French
MANIFESTO.md               the manifesto of the initiative
spec/                      the specification (FR and EN)
data/                      taxonomy.json, tensions.json (CC BY-SA 4.0)
core/                      cross-community-core (Apache 2.0)
data-json/                 cross-community-data
cli/                       command line
examples/                  fictional communities and expected results
CONTRIBUTING.md            add a theme or a link, review, versions
```

Tests check every hard rule, the three score examples of the specification to the hundredth, the bundled data, the
examples, and determinism (shuffled inputs, same output): `mvn verify`.

## Licences

Code under the [Apache License 2.0](LICENSE). Data (theme map, tension graph) under
[CC BY-SA 4.0](data/LICENSE). Maintained by Zayop (Liamhub SAS); contributions welcome — see
[CONTRIBUTING.md](CONTRIBUTING.md).
