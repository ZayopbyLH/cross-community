# Contributing

*Les contributions en français sont les bienvenues.*

Thank you for helping communities meet. There are three kinds of contributions.

## 1. Add a theme to the map (`data/taxonomy.json`)

The map has four levels: **domain › discipline › subject › angle** (`sport.football.clubs.orange-fc`).
Version 2026.12.0 holds the first two levels (the categories and subcategories of Zayop Verses); subjects and angles
are added as needed.

- The identifier is lower-case ASCII, segments separated by dots, with `-` or `_` inside a segment. **It never
  changes**, even when the label does.
- Its parent must already be in the map.
- Give at least a French and an English label.
- Do not add themes that describe people rather than subjects (an ethnicity, a health condition, a sexual
  orientation…). Regional and cultural themes describe what a group talks about, never who its members are.

## 2. Add or change a link (`data/tensions.json`)

```json
{
  "a": "society.mobility.city.cycling",
  "b": "society.mobility.city.driving",
  "type": "DEBATE",
  "intensity": 2,
  "rationale": {
    "fr": "Même espace public, priorités opposées ; chacun connaît mal le quotidien de l'autre.",
    "en": "Same public space, opposite priorities; each knows little of the other's daily life."
  }
}
```

- **type**: `RIVALRY` (two sides of the same game), `COMPLEMENT` (two ways to love the same thing), `CONTRAST` (two
  priorities that cross), `DEBATE` (two positions on a public question).
- **intensity**: 1 friendly, 2 debate, 3 deep conflict (identities, strong convictions). Intensity 3 is off by
  default and must stay a `DEBATE`.
- A link applies to the sub-themes of its two ends; put it at the most general level where it is true. The most
  specific link wins.
- A link never joins a theme and its own ancestor, and there is one link at most per pair of themes.
- The rationale says, in one sentence, why the two groups would gain from meeting.

## 3. Code

- Java 21, no dependency in `core`. Code, Javadoc and identifiers in English.
- Every hard rule and every score change comes with a test; `mvn verify` must pass.
- Determinism is a promise: no randomness, no dependence on the order of inputs, no clock in the core logic other
  than the injected one.
- The input format must never gain a field about people.

## Review and versions

- Contributions are made by pull request. Every new theme or link is reviewed by the maintainer, **Alex Emeka**,
  before it enters a version.
- **Data** is released at most once a month, numbered by date: `2026.12.0`, `2027.01.0`. Each release comes with a
  note listing the links added, removed or changed, and the feedback statistics.
- **Code** follows semantic versioning (`0.1.0`, …).
- By contributing, you agree that your code is licensed under Apache 2.0 and your data under CC BY-SA 4.0.

## Feedback from platforms

A platform may send back, per suggestion: the decision (accepted by both, declined by a or b, expired), the end
(completed, stopped by the team), and a single count of moderation incidents for the whole encounter. Never anything
about people. In version 0, feedback changes nothing automatically: it feeds published statistics (for example, the
acceptance rate of intensity-2 debates) and manual corrections of the graph or the weights in a new release.
