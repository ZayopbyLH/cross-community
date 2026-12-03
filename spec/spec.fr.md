# Initiative Cross-Community · spécification v0

*Version 0 · données 2026.12.0 · [English](spec.en.md)*

## 1. L'initiative

L'Initiative Cross-Community est une bibliothèque Java open source qui suggère des rencontres entre communautés en
ligne, sans jamais toucher aux données des personnes. Elle part d'un constat : les réseaux sociaux enferment chacun
dans sa bulle, parce que leurs algorithmes classent les personnes pour les retenir.

Nous faisons l'inverse. L'algorithme ne regarde que les communautés (leur thème, leur taille, leurs langues) et
propose d'en réunir deux, le temps d'une occasion, autour d'un même sujet vu d'un autre angle : deux clubs rivaux,
vélo et voiture en ville, lecteurs et cinéphiles autour d'une adaptation.

Zayop en est le premier utilisateur, avec le Cross-Verse. Toute plateforme qui héberge des groupes (forums, serveurs,
canaux, salons audio) peut l'utiliser à son tour.

## 2. Principes

Cinq règles que le code doit rendre impossibles à contourner, pas seulement promettre.

1. **Aucune donnée de personne.** Le format d'entrée n'a aucun champ pour un utilisateur : ni identifiant, ni
   comportement, ni historique individuel. Le signal d'actualité arrive déjà résumé par groupe, après des seuils qui
   empêchent de remonter à une personne.
2. **Transparence.** La carte des thèmes, le graphe des tensions, les poids du score et les règles sont publics.
   Chaque suggestion arrive avec ses raisons.
3. **Déterminisme.** Les mêmes entrées donnent toujours les mêmes suggestions. Aucun hasard caché.
4. **Un humain décide.** L'algorithme suggère. Il ne lance jamais une rencontre : l'équipe de la plateforme choisit,
   puis les deux communautés acceptent.
5. **Aucune optimisation de l'engagement.** Le score ne cherche ni le temps passé ni les clics.

## 3. Données d'entrée

Une communauté se décrit par six champs, plus un septième facultatif, tous au niveau du groupe. La plateforme les
envoie ; la bibliothèque n'en demande et n'en garde aucun autre. Le lecteur JSON refuse tout champ inconnu.

| Champ | Type | Exemple | Pourquoi |
|---|---|---|---|
| `id` | texte opaque | `c-7f3a…` | retrouver la communauté chez la plateforme ; jamais un nom de personne |
| `themes` | 1 à 3 thèmes de la carte, avec un poids (1 = principal, 0,5 = secondaire) | `sport.football` | le sujet et l'angle |
| `size` | tranche de taille | `L` | équilibrer les rencontres ; le chiffre exact n'est pas nécessaire |
| `languages` | langues ISO 639-1 | `fr`, `en` | faire passer d'abord les groupes qui parlent la même langue |
| `status` | disponible, en cross jusqu'au…, exclu | `AVAILABLE` | un seul cross à la fois ; la modération peut exclure un groupe |
| `history` | rencontres passées : autre communauté, date | `c-91b2…`, 2026-11-22 | éviter de toujours réunir les mêmes |
| `topics` | sujets d'actualité (section 6), facultatif | `#derby`, fort | une occasion du moment |

Tranches de taille, par nombre de membres :

| Tranche | XS | S | M | L | XL | XXL |
|---|---|---|---|---|---|---|
| Membres | moins de 50 | 50 à 199 | 200 à 999 | 1 000 à 4 999 | 5 000 à 24 999 | 25 000 et plus |

La plateforme calcule elle-même la tranche : le nombre exact de membres ne quitte pas son serveur.

Une communauté « en cross jusqu'au » 10 décembre redevient disponible le 11.

## 4. Carte des thèmes

Tous les thèmes viennent d'une seule carte commune, publique et versionnée (`data/taxonomy.json`), rangée en quatre
niveaux : **domaine › discipline › sujet › angle**.

- **Identifiant** : le chemin en minuscules, séparé par des points (`sport.football.clubs.orange-fc`). Il ne change
  jamais, même si le libellé change. Le parent de chaque thème est dans la carte.
- **Libellés** : un par langue (au départ FR et EN).
- **Version** : chaque publication porte un numéro (`2026.12.0`). Une suggestion indique la version utilisée.
- **Point de départ** : les 20 catégories et 120 sous-catégories des Verses de Zayop (niveaux 1 et 2). Les sujets et
  les angles sont ajoutés au fil des besoins, par contribution publique.

## 5. Graphe des tensions

Le graphe des tensions (`data/tensions.json`) dit quels thèmes ont un regard différent sur un même sujet. Chaque lien
relie deux thèmes de la carte et porte un type, une intensité et une justification écrite.

| Type | Ce qu'il réunit | Exemple | Intensité habituelle |
|---|---|---|---|
| `RIVALRY` | deux camps d'un même jeu | Orange FC ↔ Azur FC | 1 |
| `COMPLEMENT` | deux façons d'aimer la même chose | livres de SF ↔ films de SF | 1 |
| `CONTRAST` | deux priorités qui se croisent | gastronomie ↔ nutrition | 2 |
| `DEBATE` | deux positions sur une question de société | vélo ↔ voiture en ville | 2 |

Intensité : **1** amicale (on se chambre, on partage une passion) ; **2** débat (on n'est pas d'accord, on
argumente) ; **3** conflit profond (identités, convictions fortes), écartée par défaut.

- Un lien vaut aussi pour les sous-thèmes de ses deux extrémités. Quand plusieurs liens s'appliquent, **le plus
  précis gagne** (la somme des niveaux de ses deux extrémités est la plus grande).
- Un lien ne relie jamais un thème à son propre ancêtre, et il y a au plus un lien par paire de thèmes.

## 6. Signal d'actualité

Deux groupes d'une même discipline qui parlent du même événement, en ce moment, forment une paire candidate, même sans
lien dans le graphe. C'est la plateforme qui repère ces sujets dans ses propres contenus ; la bibliothèque ne reçoit
qu'un résumé par groupe.

**Côté plateforme** (Zayop pour commencer) :

- **Source** : les contenus publics des 7 derniers jours. Les groupes privés sont exclus, sauf si leurs
  administrateurs l'acceptent.
- **Repérage** : les hashtags, et les mots-clés d'un agenda d'événements tenu par l'équipe (match, élection, sortie
  d'une œuvre), chacun avec une date et, si on les connaît, ses deux camps.
- **Seuil** : un sujet ne compte que si au moins 5 auteurs différents du groupe en parlent. Ce comptage reste sur le
  serveur de la plateforme et n'est jamais transmis.
- **Conservation** : des compteurs par groupe, effacés après 14 jours ; rien n'est gardé par contenu ni par auteur.

**Ce que reçoit la bibliothèque**, pour chaque groupe : une liste de sujets, chacun avec sa clé (`key`), son palier
(`LOW`, `MEDIUM`, `HIGH`), et pour un événement de l'agenda : son type (`MATCH`, `ELECTION`, `RELEASE`, `OTHER`), sa
date, son intensité (1 à 3) et `curated: true`. Un hashtag seul a l'intensité 1 et `curated: false`.

**Comment elle s'en sert** :

- Deux groupes dont les thèmes ont un ancêtre commun de niveau 2 au moins (même discipline, par exemple
  `sport.football`) et qui partagent une clé au palier moyen ou fort, des deux côtés, deviennent candidats.
- La proximité P vaut 1. Le type d'événement donne le contraste : match = rivalité (0,8), élection = débat (1,0),
  sortie = complément (0,7), autre ou hashtag seul = complément (0,7).
- La suggestion propose une fenêtre de ± 1 jour autour de la date de l'événement (jamais avant le jour du calcul ;
  aucune fenêtre si l'événement est passé).
- Si un lien et un sujet donnent le même score, le sujet l'emporte (il est d'actualité).

**Politique et conflits profonds** : un sujet d'intensité 3 n'est accepté que s'il vient de l'agenda tenu par
l'équipe (`curated` des deux côtés), et la rencontre se fait avec une modération renforcée. Un hashtag seul ne suffit
jamais à ouvrir ce type de rencontre. Une plateforme peut fermer complètement cette porte
(`maxCuratedTopicIntensity` = 2).

Une analyse des textes par IA pourra venir plus tard, en option de la plateforme ; elle ne fera jamais partie de la
bibliothèque.

## 7. Règles fermes

Avant tout score, une paire est écartée si une seule de ces règles n'est pas respectée. La réponse liste toutes les
règles enfreintes. Chaque règle a une valeur par défaut que la plateforme peut durcir, jamais assouplir au-delà des
limites indiquées.

| Règle | Code si enfreinte | Défaut | Limite |
|---|---|---|---|
| Deux communautés différentes | `SAME_COMMUNITY` | toujours | non réglable |
| Tous les thèmes sont dans la carte | `UNKNOWN_THEME` | toujours | non réglable |
| Les deux sont disponibles (ni en cross, ni exclues) | `NOT_AVAILABLE` | toujours | non réglable |
| La paire n'est pas dans la liste des paires écartées par la plateforme | `EXCLUDED_PAIR` | toujours | non réglable |
| Un lien dans le graphe, ou un sujet d'actualité partagé (palier moyen ou fort, même discipline) | `NO_LINK` | toujours | palier : moyen ou fort |
| Intensité au plus 2 (un événement de l'agenda : 3) | `INTENSITY_TOO_HIGH` | 2 (3) | 3 au maximum |
| Écart de taille au plus | `SIZE_GAP` | 2 tranches (M avec XL, pas L avec XS) | 3 tranches |
| Au moins une langue en commun, si la plateforme l'exige | `NO_SHARED_LANGUAGE` | non exigée | réglable |
| Pas de rencontre entre ces deux communautés depuis | `COOLDOWN` | 60 jours | 14 jours au minimum |

La liste des paires écartées permet à la plateforme d'exclure des rencontres pour ses propres raisons (même
propriétaire, conflit connu), sans dire lesquelles : la bibliothèque ne reçoit que les deux identifiants.

## 8. Score

Une paire qui passe les règles fermes reçoit un score entre 0 et 1, arrondi à 4 décimales :

```
S = (0,35 P + 0,30 C + 0,20 E + 0,15 N) × poids des thèmes × facteur de langue
```

| Composante | Ce qu'elle mesure | Calcul |
|---|---|---|
| P, proximité du sujet | les deux thèmes partagent-ils un sujet ? | niveau du plus proche ancêtre commun / 3, plafonné à 1 : même sujet 1, même discipline 0,67, même domaine 0,33, aucun 0 ; sujet d'actualité partagé : 1 |
| C, contraste d'angle | les regards sont-ils différents ? | selon le type : débat 1,0 ; contraste 0,9 ; rivalité 0,8 ; complément 0,7 |
| E, équilibre des tailles | aucun groupe ne noie l'autre | 1 − écart de tranches / 3 |
| N, nouveauté | varier les rencontres | 1 si jamais croisées ; sinon jours depuis la dernière rencontre / 180, plafonné à 1 |

- Quand une communauté a plusieurs thèmes, le calcul essaie chaque paire de thèmes et garde le meilleur score ; il
  est multiplié par le produit de leurs poids (un thème secondaire compte pour 0,5).
- Sans langue en commun, le score est multiplié par 0,9 : à intérêt égal, deux groupes qui se lisent passent devant,
  sans que les autres soient écartés.
- Les poids et les valeurs par type sont publics et réglables (`Settings`) ; chaque suggestion indique le nom des
  réglages utilisés.

Trois paires fictives, vérifiées par les tests au centième près :

| Paire | Tailles | P | C | E | N | Score |
|---|---|---|---|---|---|---|
| Orange FC ↔ Azur FC (rivalité), jamais croisées | L, L | 1 | 0,8 | 1 | 1 | **0,94** |
| Vélotaf ↔ Automobilistes (débat), jamais croisées | M, XL | 1 | 1,0 | 0,33 | 1 | **0,87** |
| Lecteurs SF ↔ Cinéphiles SF (complément), croisées il y a 90 jours | S, M | 1 | 0,7 | 0,67 | 0,5 | **0,77** |

**Limite connue de la version 0.** La carte 2026.12.0 n'a que deux niveaux. Entre deux disciplines d'un même domaine,
P vaut 0,33 ; entre deux domaines, 0. Un lien comme IA ↔ dessin donne donc au plus 0,65. Ajouter les niveaux « sujet »
et « angle » là où des liens existent fera monter ces scores.

## 9. Appariement et explications

La bibliothèque répond à deux questions et rend toujours des suggestions classées et expliquées.

1. **« Avec qui croiser cette communauté ? »** (`suggestFor`, le bouton « Crosser avec » du board) : les k meilleures
   partenaires, 5 par défaut, par score décroissant.
2. **« Quelles rencontres proposer cette semaine ? »** (`pairAll`) : des paires où chaque communauté n'apparaît
   qu'une fois. On prend la meilleure paire, on retire ses deux communautés, et on recommence.

En cas d'égalité de score, l'ordre est fixé par les identifiants. Le résultat ne dépend ni du hasard, ni de l'ordre
des communautés en entrée. `evaluate(a, b)` donne le détail d'une paire : son score et ses raisons, ou toutes les
règles qu'elle enfreint.

Chaque suggestion porte ses raisons sous forme de codes, que la plateforme traduit :

| Code | Détails |
|---|---|
| `SAME_SUBJECT` / `SAME_DISCIPLINE` / `SAME_DOMAIN` | `theme` : le plus proche ancêtre commun |
| `TENSION` | `type`, `intensity`, `a`, `b` (le lien retenu) |
| `SHARED_TOPIC` | `key`, `levelA`, `levelB`, `event`, `date`, `windowFrom`, `windowTo`, `type`, `intensity`, `curated` |
| `THEME_WEIGHT` | `a`, `b` : poids des thèmes, quand un thème secondaire est retenu |
| `SIZE_BALANCE` | `a`, `b` : les tranches |
| `NEVER_CROSSED` / `LAST_CROSSED` | `date`, `days` |
| `SHARED_LANGUAGE` / `NO_SHARED_LANGUAGE` | `languages` |

```json
{
  "a": "c-7f3a", "b": "c-91b2", "score": 0.94,
  "themes": {"a": "sport.football.clubs.orange-fc", "b": "sport.football.clubs.azur-fc"},
  "reasons": [
    {"code": "SAME_SUBJECT", "theme": "sport.football.clubs"},
    {"code": "TENSION", "type": "RIVALRY", "intensity": 1, "a": "…orange-fc", "b": "…azur-fc"},
    {"code": "SIZE_BALANCE", "a": "L", "b": "L"},
    {"code": "NEVER_CROSSED"},
    {"code": "SHARED_LANGUAGE", "languages": ["fr"]}
  ],
  "components": {"P": 1.0, "C": 0.8, "E": 1.0, "N": 1.0, "themeWeight": 1.0, "languageFactor": 1.0},
  "taxonomyVersion": "2026.12.0", "tensionsVersion": "2026.12.0", "settings": "default"
}
```

`Explanations.line` en fait une ligne pour le board : « même sujet : Clubs · rivalité amicale · même taille · jamais
croisées · fr ».

## 10. Retours

Pour s'améliorer, l'initiative n'utilise que ce qui arrive aux rencontres, jamais ce que font les personnes. La
plateforme peut renvoyer, pour chaque suggestion : la décision (acceptée par les deux, refusée par a ou par b,
expirée), la fin (menée à terme, arrêtée par l'équipe) et un nombre d'incidents de modération pour toute la rencontre.

Dans la version 0, ces retours ne modifient rien automatiquement. Ils servent à publier des statistiques par type de
lien et par intensité, et à corriger à la main le graphe ou les poids, dans une nouvelle version publiée.

## 11. Modules

| Module | Contenu | Dépendances |
|---|---|---|
| `com.zayop:cross-community-core` | modèle, règles fermes, score, appariement, raisons | aucune |
| `com.zayop:cross-community-data` | lecture et écriture JSON, données par défaut incluses | Jackson |
| `cross-community-cli` | ligne de commande (jar exécutable, publié sur GitHub) | les deux ci-dessus |

## 12. Licences et gouvernance

Code sous **Apache 2.0**, données sous **CC BY-SA 4.0**. Le dépôt `ZayopbyLH/cross-community` est maintenu par Zayop
(Liamhub SAS). Les contributions passent par demande de fusion ; chaque thème ou lien nouveau est relu par le
mainteneur, Alex Emeka. Une version des données par mois au plus (`2026.12.0`, `2027.01.0`), accompagnée d'une note
des changements ; le code suit la numérotation habituelle (`0.1.0`, …).
