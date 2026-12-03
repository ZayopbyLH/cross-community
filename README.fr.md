# Initiative Cross-Community

*[English](README.md)*

**Une bibliothèque Java open source qui suggère des rencontres entre communautés en ligne, sans jamais regarder les
personnes.**

Les réseaux sociaux enferment chacun dans sa bulle, parce que leurs algorithmes classent les *personnes* pour les
retenir. L'Initiative Cross-Community fait l'inverse : elle ne regarde que les **communautés** (leur thème, leur
taille, leurs langues) et propose d'en réunir deux, le temps d'une occasion, autour d'un même sujet vu d'un autre
angle : deux clubs rivaux, vélo et voiture en ville, lecteurs et cinéphiles autour d'une adaptation.

[Zayop](https://zayop.com) en est le premier utilisateur, avec le *Cross-Verse*. Toute plateforme qui héberge des
groupes (forums, serveurs, canaux, salons audio) peut l'utiliser à son tour. Lire le [manifeste](MANIFESTO.md).

## Cinq règles que le code fait respecter

1. **Aucune donnée de personne.** Le format d'entrée n'a aucun champ pour un utilisateur : ni identifiant, ni
   comportement, ni historique individuel. On ne peut pas en glisser, même par erreur : le lecteur JSON refuse tout
   champ inconnu.
2. **Transparence.** La carte des thèmes, le graphe des tensions, les poids du score et les règles sont publics.
   Chaque suggestion arrive avec ses raisons.
3. **Déterminisme.** Les mêmes entrées donnent toujours les mêmes suggestions. Aucun hasard caché : n'importe qui peut
   refaire le calcul.
4. **Un humain décide.** La bibliothèque suggère. Elle ne lance jamais une rencontre : l'équipe de la plateforme
   choisit, puis les deux communautés acceptent.
5. **Aucune optimisation de l'engagement.** Le score ne cherche ni le temps passé ni les clics. Il cherche des
   rencontres équilibrées entre des communautés qui ont un sujet en commun et un regard différent.

## Fonctionnement

Une communauté se décrit seulement par des champs de groupe :

| Champ | Exemple | Pourquoi |
|---|---|---|
| `id` | `c-7f3a` | opaque, pour que la plateforme retrouve le groupe |
| `themes` | 1 à 3 thèmes de la [carte](data/taxonomy.json), poids 1 (principal) ou 0,5 (secondaire) | le sujet et l'angle |
| `size` | `XS` < 50, `S` 50-199, `M` 200-999, `L` 1 000-4 999, `XL` 5 000-24 999, `XXL` ≥ 25 000 | l'équilibre ; le nombre exact ne quitte pas la plateforme |
| `languages` | `fr`, `en` | faire passer d'abord les groupes qui se lisent |
| `status` | disponible, en cross jusqu'au…, exclu | un seul cross à la fois |
| `history` | autre communauté, date | varier les rencontres |
| `topics` *(facultatif)* | `#derby`, fort, match le 6 déc. | ce dont les deux groupes parlent en ce moment, résumé par la plateforme |

**Règles fermes** : avant tout score, une paire est écartée si les deux ne sont pas disponibles ; s'il n'y a ni lien
dans le [graphe des tensions](data/tensions.json), ni sujet d'actualité partagé au palier moyen ou fort (même
discipline) ; si l'intensité dépasse 2 (un événement de l'agenda de l'équipe peut aller jusqu'à 3) ; si l'écart de
taille dépasse 2 tranches ; sans langue commune, seulement si la plateforme l'exige ; si elles se sont croisées il y a
moins de 60 jours ; si la plateforme a écarté la paire. Une plateforme peut durcir ces règles, jamais les assouplir
au-delà des limites publiées.

**Score** d'une paire éligible, entre 0 et 1 :

```
S = 0,35 P + 0,30 C + 0,20 E + 0,15 N
```

- **P**, proximité du sujet : niveau du plus proche ancêtre commun dans la carte / 3 (même sujet 1, même discipline
  0,67, même domaine 0,33 ; un sujet d'actualité partagé donne 1) ;
- **C**, contraste d'angle, selon le type du lien : débat 1,0 ; contraste 0,9 ; rivalité 0,8 ; complément 0,7 ;
- **E**, équilibre des tailles : 1 − écart de tranches / 3 ;
- **N**, nouveauté : 1 si jamais croisées, sinon jours depuis la dernière rencontre / 180, plafonné à 1.

Le score est multiplié par les poids des deux thèmes retenus, et par 0,9 sans langue commune.

## Utilisation

Java 21. Coordonnées Maven (publication sur Maven Central en préparation) :

```xml
<dependency>
  <groupId>com.zayop</groupId>
  <artifactId>cross-community-data</artifactId> <!-- apporte cross-community-core -->
  <version>0.1.0</version>
</dependency>
```

```java
var engine = CrossCommunity.builder()
    .taxonomy(Taxonomies.bundled())       // carte des thèmes 2026.12.0
    .tensions(TensionGraphs.bundled())    // graphe des tensions
    .settings(Settings.defaults())        // poids, intensité ≤ 2, écart de taille ≤ 2
    .build();

List<Suggestion> best = engine.suggestFor(orange, candidates, 5);               // « avec qui croiser ce groupe ? »
List<Suggestion> week = engine.pairAll(allCommunities, ExcludedPairs.none());  // un lot, chaque groupe une fois
Evaluation why = engine.evaluate(a, b);                                         // score et raisons, ou règles enfreintes

String line = Explanations.line(best.get(0), engine.taxonomy(), "fr");
```

Ligne de commande :

```
mvn -q package -DskipTests
java -jar cli/target/cross-community.jar pair    --input examples/communities.json --format text --lang fr
java -jar cli/target/cross-community.jar suggest --input examples/communities.json --for v-console-gang
java -jar cli/target/cross-community.jar explain --input examples/communities.json --a v-esport --b v-retro
```

Le dossier [examples/](examples/) montre le format d'entrée et les résultats attendus. La
[spécification complète](spec/spec.fr.md) détaille chaque règle.

## Licences

Code sous [licence Apache 2.0](LICENSE). Données (carte des thèmes, graphe des tensions) sous
[CC BY-SA 4.0](data/LICENSE). Maintenu par Zayop (Liamhub SAS) ; les contributions sont les bienvenues, voir
[CONTRIBUTING.md](CONTRIBUTING.md).
