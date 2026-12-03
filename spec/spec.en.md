# Cross-Community Initiative · specification v0

*Version 0 · data 2026.12.0 · [Français](spec.fr.md)*

## 1. The initiative

The Cross-Community Initiative is an open-source Java library that suggests encounters between online communities,
without ever touching people's data. It starts from an observation: social networks lock everyone in a bubble, because
their algorithms rank people to keep them.

We do the opposite. The algorithm only looks at communities (their theme, their size, their languages) and suggests
bringing two of them together, for one occasion, around the same subject seen from another angle: two rival clubs,
cycling and driving in town, readers and film lovers around an adaptation.

Zayop is its first user, with the Cross-Verse. Any platform that hosts groups (forums, servers, channels, audio rooms)
can use it too.

## 2. Principles

Five rules the code must make impossible to bypass, not just promise.

1. **No personal data.** The input format has no field for a user: no identifier, no behaviour, no individual
   history. The topic signal arrives already summarised per group, after thresholds that make it impossible to trace
   a person.
2. **Transparency.** The theme map, the tension graph, the score weights and the rules are public. Every suggestion
   comes with its reasons.
3. **Determinism.** The same inputs always give the same suggestions. No hidden randomness.
4. **A human decides.** The algorithm suggests. It never starts an encounter: the platform's team chooses, then both
   communities accept.
5. **No engagement optimisation.** The score seeks neither time spent nor clicks.

## 3. Input

A community is described by six fields, plus an optional seventh, all at group level. The platform sends them; the
library asks for and keeps nothing else. The JSON reader refuses any unknown field.

| Field | Type | Example | Why |
|---|---|---|---|
| `id` | opaque text | `c-7f3a…` | for the platform to find the community again; never a person's name |
| `themes` | 1 to 3 themes of the map, with a weight (1 = main, 0.5 = secondary) | `sport.football` | subject and angle |
| `size` | size bucket | `L` | balance; the exact count is not needed |
| `languages` | ISO 639-1 codes | `fr`, `en` | prefer groups that speak the same language |
| `status` | available, in an encounter until…, excluded | `AVAILABLE` | one encounter at a time; moderation can exclude a group |
| `history` | past encounters: other community, date | `c-91b2…`, 2026-11-22 | avoid always pairing the same groups |
| `topics` | current topics (section 6), optional | `#derby`, high | an occasion of the moment |

Size buckets, by member count:

| Bucket | XS | S | M | L | XL | XXL |
|---|---|---|---|---|---|---|
| Members | fewer than 50 | 50 to 199 | 200 to 999 | 1,000 to 4,999 | 5,000 to 24,999 | 25,000 and more |

The platform computes the bucket itself: the exact member count never leaves its server.

A community "in an encounter until" 10 December is available again on the 11th.

## 4. Theme map

All themes come from one shared map, public and versioned (`data/taxonomy.json`), in four levels:
**domain › discipline › subject › angle**.

- **Identifier**: the lower-case path, separated by dots (`sport.football.clubs.orange-fc`). It never changes, even
  when the label does. Every theme's parent is in the map.
- **Labels**: one per language (French and English to start with).
- **Version**: every release has a number (`2026.12.0`). A suggestion names the version it used.
- **Starting point**: the 20 categories and 120 subcategories of Zayop Verses (levels 1 and 2). Subjects and angles
  are added as needed, by public contribution.

## 5. Tension graph

The tension graph (`data/tensions.json`) says which themes look at the same subject differently. Each link joins two
themes of the map and has a type, an intensity and a written rationale.

| Type | What it brings together | Example | Usual intensity |
|---|---|---|---|
| `RIVALRY` | two sides of the same game | Orange FC ↔ Azur FC | 1 |
| `COMPLEMENT` | two ways to love the same thing | SF books ↔ SF films | 1 |
| `CONTRAST` | two priorities that cross | gastronomy ↔ nutrition | 2 |
| `DEBATE` | two positions on a public question | cycling ↔ driving in town | 2 |

Intensity: **1** friendly (teasing, a shared passion); **2** debate (disagreement, arguments); **3** deep conflict
(identities, strong convictions), off by default.

- A link also applies to the sub-themes of its two ends. When several links apply, **the most specific wins** (the
  largest sum of the levels of its two ends).
- A link never joins a theme and its own ancestor, and there is at most one link per pair of themes.

## 6. Topic signal

Two groups of the same discipline that are discussing the same event right now form a candidate pair, even without a
link in the graph. The platform detects these topics in its own content; the library only receives a summary per
group.

**On the platform's side** (Zayop to start with):

- **Source**: public content of the last 7 days. Private groups are excluded, unless their administrators agree.
- **Detection**: hashtags, and keywords of an event agenda kept by the team (match, election, release of a work),
  each with a date and, when known, its two sides.
- **Threshold**: a topic only counts if at least 5 different authors of the group discuss it. This count stays on the
  platform's server and is never sent.
- **Retention**: counters per group, deleted after 14 days; nothing is kept per content or per author.

**What the library receives**, per group: a list of topics, each with its `key`, its level (`LOW`, `MEDIUM`, `HIGH`),
and for an agenda event: its type (`MATCH`, `ELECTION`, `RELEASE`, `OTHER`), date, intensity (1 to 3) and
`curated: true`. A plain hashtag has intensity 1 and `curated: false`.

**How it uses them**:

- Two groups whose themes share an ancestor of level 2 or deeper (same discipline, for example `sport.football`) and
  that share a key at medium or high level, on both sides, become candidates.
- Proximity P is 1. The event type gives the contrast: match = rivalry (0.8), election = debate (1.0), release =
  complement (0.7), other or plain hashtag = complement (0.7).
- The suggestion proposes a window of ± 1 day around the event date (never before the day of the calculation; no
  window once the event is over).
- When a link and a topic give the same score, the topic wins (it is current).

**Politics and deep conflicts**: a topic of intensity 3 is only accepted when it comes from the agenda kept by the
team (`curated` on both sides), and the encounter takes place with reinforced moderation. A plain hashtag is never
enough to open such an encounter. A platform can close this door entirely (`maxCuratedTopicIntensity` = 2).

An AI analysis of texts may come later, as a platform option; it will never be part of the library.

## 7. Hard rules

Before any score, a pair is ruled out if any one of these rules is broken. The answer lists every broken rule. Each
rule has a default that the platform can make stricter, never looser than the stated limits.

| Rule | Code when broken | Default | Limit |
|---|---|---|---|
| Two different communities | `SAME_COMMUNITY` | always | not adjustable |
| All themes are in the map | `UNKNOWN_THEME` | always | not adjustable |
| Both are available (not in an encounter, not excluded) | `NOT_AVAILABLE` | always | not adjustable |
| The pair is not in the platform's excluded pairs | `EXCLUDED_PAIR` | always | not adjustable |
| A link in the graph, or a shared current topic (medium or high, same discipline) | `NO_LINK` | always | level: medium or high |
| Intensity at most 2 (an agenda event: 3) | `INTENSITY_TOO_HIGH` | 2 (3) | 3 at most |
| Size gap at most | `SIZE_GAP` | 2 buckets (M with XL, not L with XS) | 3 buckets |
| At least one common language, if the platform requires it | `NO_SHARED_LANGUAGE` | not required | adjustable |
| No encounter between these two communities for | `COOLDOWN` | 60 days | 14 days at least |

The excluded pairs let the platform rule out encounters for its own reasons (same owner, known conflict) without
saying which: the library only receives the two identifiers.

## 8. Score

A pair that passes the hard rules gets a score between 0 and 1, rounded to 4 decimals:

```
S = (0.35 P + 0.30 C + 0.20 E + 0.15 N) × theme weights × language factor
```

| Component | What it measures | Calculation |
|---|---|---|
| P, subject proximity | do the two themes share a subject? | level of the closest common ancestor / 3, at most 1: same subject 1, same discipline 0.67, same domain 0.33, none 0; shared current topic: 1 |
| C, angle contrast | are the viewpoints different? | by type: debate 1.0; contrast 0.9; rivalry 0.8; complement 0.7 |
| E, size balance | neither group drowns the other | 1 − bucket gap / 3 |
| N, novelty | vary the encounters | 1 if never crossed; else days since the last encounter / 180, at most 1 |

- When a community has several themes, every pair of themes is tried and the best score is kept; it is multiplied by
  the product of their weights (a secondary theme counts for 0.5).
- Without a common language, the score is multiplied by 0.9: at equal interest, two groups that read each other come
  first, without ruling the others out.
- Weights and type values are public and adjustable (`Settings`); every suggestion names the settings it used.

Three fictional pairs, checked by the tests to the hundredth:

| Pair | Sizes | P | C | E | N | Score |
|---|---|---|---|---|---|---|
| Orange FC ↔ Azur FC (rivalry), never crossed | L, L | 1 | 0.8 | 1 | 1 | **0.94** |
| Bike commuters ↔ Drivers (debate), never crossed | M, XL | 1 | 1.0 | 0.33 | 1 | **0.87** |
| SF readers ↔ SF film lovers (complement), crossed 90 days ago | S, M | 1 | 0.7 | 0.67 | 0.5 | **0.77** |

**Known limit of version 0.** Map 2026.12.0 only has two levels. Between two disciplines of the same domain, P is
0.33; between two domains, 0. A link such as AI ↔ drawing therefore gives at most 0.65. Adding "subject" and "angle"
levels where links exist will raise these scores.

## 9. Pairing and explanations

The library answers two questions and always returns ranked, explained suggestions.

1. **"Who should this community meet?"** (`suggestFor`, the "Cross with" button of Zayop's board): the k best
   partners, 5 by default, by decreasing score.
2. **"Which encounters should we suggest this week?"** (`pairAll`): pairs where each community appears at most once.
   Take the best pair, remove its two communities, start again.

Ties are broken by identifiers. The result depends neither on chance nor on the order of the input communities.
`evaluate(a, b)` gives the detail of one pair: its score and reasons, or every rule it breaks.

Every suggestion carries its reasons as codes the platform translates:

| Code | Details |
|---|---|
| `SAME_SUBJECT` / `SAME_DISCIPLINE` / `SAME_DOMAIN` | `theme`: the closest common ancestor |
| `TENSION` | `type`, `intensity`, `a`, `b` (the link used) |
| `SHARED_TOPIC` | `key`, `levelA`, `levelB`, `event`, `date`, `windowFrom`, `windowTo`, `type`, `intensity`, `curated` |
| `THEME_WEIGHT` | `a`, `b`: theme weights, when a secondary theme is used |
| `SIZE_BALANCE` | `a`, `b`: the buckets |
| `NEVER_CROSSED` / `LAST_CROSSED` | `date`, `days` |
| `SHARED_LANGUAGE` / `NO_SHARED_LANGUAGE` | `languages` |

`Explanations.line` turns them into one line for a dashboard: "same subject: Clubs · friendly rivalry · same size ·
never crossed · fr".

## 10. Feedback

To improve, the initiative only uses what happens to encounters, never what people do. The platform may send back,
per suggestion: the decision (accepted by both, declined by a or b, expired), the end (completed, stopped by the team)
and a single count of moderation incidents for the whole encounter.

In version 0, feedback changes nothing automatically. It feeds published statistics by link type and intensity, and
manual corrections of the graph or the weights in a new release.

## 11. Modules

| Module | Content | Dependencies |
|---|---|---|
| `com.zayop:cross-community-core` | model, hard rules, score, pairing, reasons | none |
| `com.zayop:cross-community-data` | JSON reading and writing, bundled data | Jackson |
| `cross-community-cli` | command line (runnable jar, released on GitHub) | the two above |

## 12. Licences and governance

Code under **Apache 2.0**, data under **CC BY-SA 4.0**. The `ZayopbyLH/cross-community` repository is maintained by
Zayop (Liamhub SAS). Contributions go through pull requests; every new theme or link is reviewed by the maintainer,
Alex Emeka. At most one data release per month (`2026.12.0`, `2027.01.0`), with a change note; the code follows
semantic versioning (`0.1.0`, …).
