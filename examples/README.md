# Examples

`communities.json` describes 16 fictional Verses on 3 December 2026, with the bundled data (map and graph 2026.12.0).
The files in `expected/` are the exact outputs of the command line; the `cli` tests check them on every build.

| File | Command |
|---|---|
| `expected/pair.json` | `pair --input examples/communities.json` |
| `expected/pair.fr.txt` | `pair --input examples/communities.json --format text --lang fr` |
| `expected/pair.en.txt` | `pair --input examples/communities.json --format text` |
| `expected/suggest-v-console-gang.json` | `suggest --input examples/communities.json --for v-console-gang` |
| `expected/explain-v-esport-v-retro.json` | `explain --input examples/communities.json --a v-esport --b v-retro` |
| `expected/explain-v-polars-v-cine-club.json` | `explain --input examples/communities.json --a v-polars --b v-cine-club` |

What they show:

- **A derby** (`v-orange-fc`, `v-azur-fc`): both Verses are only `sport.football`, with no link between them, but they
  share the `#derby` topic from the team's agenda → a rivalry, P = 1, a window around 6 December.
- **An election** (`v-debat-gauche`, `v-debat-droite`): intensity 3, accepted only because it comes from the agenda
  (`curated`); with `"maxCuratedTopicIntensity": 2` in the settings, the pair disappears.
- **Links across disciplines** (console ↔ PC, AI ↔ drawing, road trips ↔ ecology, series ↔ films): accepted, with a
  low P because map 2026.12.0 only has two levels.
- **Rules**: `v-esport` is in an encounter until 10 December (`NOT_AVAILABLE`); `v-retro` and `v-console-gang` are
  excluded by the platform; `v-polars` and `v-cine-club` met 105 days ago (N = 0.58) and lose `v-cine-club` to a
  better pair.
