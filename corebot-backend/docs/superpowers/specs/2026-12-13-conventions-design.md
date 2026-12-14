# Conventions de développement réutilisables — design

Date : 2026-12-13 · Statut : à valider

## Intention

Disposer d'un jeu de conventions que l'on dépose dans n'importe quel dépôt (personnel ou client) pour qu'une IA
qui y travaille écrive du code juste **du premier coup** : bonne couche, bons noms, bons tests, cohérent avec
l'existant, sans plusieurs itérations de correction. Les développeurs humains du client doivent pouvoir le suivre
aussi, sans nous.

Le contenu couvre quatre sujets : **architecture**, **cohérence**, **bonnes pratiques**, **tests**.
corebot-backend sert de référence : il applique déjà la plupart des principes visés.

## Objectifs

- Un **socle** commun, indépendant du langage et du framework, identique dans tous les dépôts.
- Une partie **propre à chaque dépôt** (`AGENTS.md`) : stack choisie, commandes, recettes, pièges, et comment
  chaque principe du socle y est appliqué et vérifié.
- Chaque règle du socle est **vérifiable** : par un test (ex. test d'architecture), un outil, ou un point de revue
  explicite.
- Lisible par tous les outils d'IA courants (Codex, Cursor, Copilot lisent `AGENTS.md` ; Claude via `CLAUDE.md`).

## Non-objectifs

- Pas d'intégration au kit sth-workflow.
- Pas de déclinaisons par stack prêtes à l'emploi (option C écartée) : on en écrira une seulement quand une
  deuxième stack sera réellement utilisée.
- Pas de script d'installation, de générateur de code ni de modèles de CI pour l'instant : l'installation est une
  copie de dossier.

## Anti-objectifs (échec même si « ça marche »)

- Des documents longs que l'IA survole : le socle dépasse ~150 lignes par fichier, l'`AGENTS.md` ~200 lignes.
- Des règles invérifiables, ou des principes abstraits sans exemple.
- Un `AGENTS.md` qui décrit un code idéal au lieu du code réel : l'IA imiterait des choses qui n'existent pas.
  Les écarts connus du dépôt au socle doivent y être listés.
- Des copies du socle modifiées localement dans un dépôt client, qui divergent et ne se mettent plus à jour.

## Approches considérées

- **A. Un seul `AGENTS.md`** (socle + projet) : le plus simple, mais long, et la mise à jour du socle sur N dépôts
  se fait à la main dans un fichier mélangé.
- **B. `AGENTS.md` court + `docs/conventions/`** — **retenue** : le socle se copie et se remplace d'un bloc ;
  l'IA ne charge que ce qui concerne sa tâche. Risque : l'IA n'ouvre pas les fichiers référencés ; parade : une
  liste de lecture obligatoire dans `AGENTS.md`.
- **C. B + déclinaisons par stack** : démarrage plus rapide sur une stack connue, mais maintenance anticipée de
  déclinaisons dont on n'a pas encore besoin.

## Décisions

### Langue
Socle, modèle d'`AGENTS.md` et `AGENTS.md` des dépôts : **anglais**. (Décision utilisateur.)

### Source de vérité : corebot-backend d'abord, un dépôt dédié ensuite
Décision utilisateur : tant que le socle n'est pas stabilisé, il est créé et mis au point **dans corebot-backend**.
Une fois figé, il sera extrait dans un dépôt git dédié, pour que chaque client reçoive l'original et non une copie
de copie. Le dossier `docs/conventions/` est donc autonome dès maintenant : l'extraire revient à le déplacer, sans
rien réécrire.

```
corebot-backend/
  AGENTS.md                 corebot's own file, rewritten from the template
  CLAUDE.md                 "@AGENTS.md" (unchanged)
  docs/conventions/         the core, copied as is into each repo
    README.md               version, index, when to read which file, how to deviate, how to install
    CHANGELOG.md            one entry per version
    architecture.md
    consistency.md
    good-practices.md
    testing.md
    languages/
      java.md               concrete Java rules (JAVA-001…), read only in Java repos
      java-examples.md      generic Java code for each building block (EX-01…)
    templates/
      AGENTS.md             per-repo template, sections to fill
      CLAUDE.md.template    "@AGENTS.md"
      DEVIATIONS.md, GLOSSARY.md, ADR.md   per-repo templates
  docs/DEVIATIONS.md, docs/GLOSSARY.md, docs/adr/   corebot's own files, from the templates
```

### Normes ou skills (décision utilisateur, révisée)
Les normes sont **projet**, les skills sont **personnelles** : chaque développeur, chez un client, peut utiliser
son propre jeu de skills ou aucun. La doc ne cite donc jamais de skill et se suffit à elle-même ; elle exprime ce
que le **résultat** doit respecter (testé, diff minimal, build vert). Aucune skill n'est livrée pour l'instant :
`docs/conventions/skills/` et `.claude/skills/` sont retirés. La section *How to work* du modèle devient
*Definition of done*.

### Ajouts issus de la veille (décision utilisateur : tout ajouter, sauf les skills)
Sources : mattpocock/skills, addyosmani/agent-skills, garrytan/gstack, pstack (Lauren Tan), AAIF et Phil Schmid
sur `AGENTS.md`.
- Exemples Java génériques dans `languages/java-examples.md` (EX-01…EX-10) ; les recettes citent les exemples,
  le code local n'est qu'un complément.
- Écarts sortis d'`AGENTS.md` dans `docs/DEVIATIONS.md` du dépôt (formuler en positif dans le fichier chargé
  à chaque session).
- Échelle de validation dans *Commands* (test ciblé → module → build complet).
- Nouvelles règles : tester le comportement par les interfaces publiques ; prouver sur le vrai artefact ; états
  illégaux non représentables ; opérations idempotentes ; corriger la cause ; extraire au 3ᵉ doublon ; le faux de
  test compte comme 2ᵉ implémentation d'un port ; migrer les appelants puis supprimer l'ancienne API ;
  commentaires = pourquoi, contraintes = types/tests ; taille des changements ; glossaire du domaine ; ADR ;
  formateur dans le build.
- Règle d'évolution des conventions (README) : corriger une erreur répétée au niveau le plus haut possible —
  architecture, puis types/lint/tests automatiques, puis doc.

### Règles propres à un langage (ajout utilisateur)
Le socle reste indépendant du langage. Les préférences d'écriture concrètes vont dans `languages/<langage>.md` :
`java.md` d'abord (streams, records, sealed + switch, Optional, JSpecify, interfaces fonctionnelles, booléens
`isXxx`/`hasXxx`). Chaque règle `JAVA-nnn` renvoie à la règle du socle qu'elle concrétise. Un dépôt Java ajoute
`languages/java.md` à sa liste de lecture obligatoire.

### Installation et mise à jour d'un dépôt
1. Copier `docs/conventions/` dans le dépôt.
2. Copier `docs/conventions/templates/AGENTS.md` (et `CLAUDE.md` s'il n'existe pas) à la racine, puis le remplir
   à partir du code réel.
3. Mise à jour : remplacer `docs/conventions/` en entier, relire le CHANGELOG, ajuster `AGENTS.md`.

Règle : on ne modifie jamais `docs/conventions/` dans un dépôt. Un écart se déclare dans `AGENTS.md`
(section *Deviations*), avec sa raison.

### Dépôt existant qui ne suit pas le socle (projet client déjà en place)
Le socle le dit explicitement : le code nouveau suit les conventions ; le code existant n'est pas refactoré en
dehors de la tâche demandée ; les écarts majeurs du code existant sont listés dans *Deviations*. Sans cette règle,
une IA tenterait de « mettre en conformité » tout le dépôt au premier ticket.

### Format des règles
Chaque règle du socle a un identifiant stable sur trois chiffres (`ARCH-001`, `CONS-003`, `PRAC-002`,
`TEST-004`, `JAVA-001`) pour qu'une revue ou une
IA puisse la citer. Une règle tient en : l'énoncé à l'impératif (MUST / SHOULD), une ligne de *pourquoi*, et
*comment c'est vérifié*. Les exemples de code restent génériques dans le socle ; les exemples concrets vont dans
`AGENTS.md` (chemins de fichiers réels à imiter).

### Lecture par l'IA
`AGENTS.md` impose de lire `architecture.md` et `consistency.md` avant toute modification de code, et indique
quand lire les deux autres (`testing.md` avant d'écrire un test, `good-practices.md` avant de toucher aux
entrées externes, au temps, aux erreurs, à la config). `CLAUDE.md` importe seulement `@AGENTS.md`.

## Contenu du socle

Tiré de corebot-backend et de sa revue d'architecture, formulé sans langage ni framework.

**architecture.md**
- Couches : domain / application (interfaces de use case, ports sortants, services) / adapters (entrants : HTTP,
  messages, outils LLM, jobs ; sortants : persistance, API externes, clients LLM) / racine de composition.
- Sens des dépendances : adapters → application → domain. Le domaine ne fait ni I/O ni appel à un framework.
- Un adapter entrant n'appelle qu'une interface de use case ; un adapter sortant implémente un port et n'appelle
  jamais de use case ; les adapters ne dépendent pas entre eux ni des classes de service.
- Les décisions métier vivent dans le domaine (règles pures, horloge injectée), jamais dans un adapter ou un
  repository.
- Transactions via un port, ouvertes par l'application.
- Les adapters possèdent leurs DTO : on n'expose jamais un objet du domaine tel quel à l'extérieur (HTTP, LLM).
- Découpage par fonctionnalité (chaque fonctionnalité a son hexagone).
- Vérifié par un test d'architecture (ArchUnit ou l'équivalent de la stack).

**consistency.md**
- Nommage : `XxxUseCase` (interface), `XxxService` (implémentation), `XxxPort` (sortant), adapters
  `<Tech><Concept><Rôle>` (`PostgresReservationRepository`, `SendMessageController`) ; `XxxCommand`, `XxxQuery`,
  `XxxResult`.
- Avant d'écrire, trouver l'équivalent existant dans le dépôt et l'imiter ; une seule façon de faire chaque chose ;
  pas de seconde bibliothèque pour un même besoin ; toute nouvelle dépendance se justifie.
- Une logique à un seul endroit (traduction, conversion d'identifiants, cache…).
- Identifiants en value objects, utilisés partout de la même façon.
- Erreurs : issues métier attendues en résultats typés ; exceptions pour les bugs et l'infrastructure ; une seule
  conversion des erreurs par frontière entrante.
- Configuration lue une fois au démarrage, passée en paramètre ; échec immédiat si elle manque.
- Booléens nommés comme des prédicats : `isXxx`, `hasXxx`, `canXxx`.
- Le plus petit changement qui résout le problème ; réutiliser avant d'écrire ; moins de lignes plutôt qu'un
  boilerplate « élégant » ; relire son diff pour le réduire.

**good-practices.md**
- Absence de valeur explicite (null-safety ou équivalent) ; immutabilité par défaut.
- Temps : horloge injectée, jamais « maintenant » en dur dans le code métier ; fuseau horaire explicite.
- Validation aux frontières ; invariants garantis par les constructeurs du domaine.
- Sécurité : pas de secret dans le code ni les logs ; l'identité vient d'un contexte authentifié côté serveur,
  jamais d'une entrée non fiable (y compris la sortie d'un LLM) ; toute entrée externe est non fiable.
- Logs : sans données personnelles, niveaux cohérents.
- Invariants concurrents protégés par la base (verrou, contrainte), avec un test.
- Cache = décorateur d'un port, pas une logique dans un adapter entrant.
- Pas de code mort ni d'abstraction inutilisée.
- Déclaratif plutôt qu'impératif : pipelines de transformation plutôt que boucles à accumulateur mutable.
- Ensembles d'issues fermés : hiérarchie fermée + traitement exhaustif, sans branche par défaut.
- Domaine en fonctions pures : entrées → sortie, sans effet de bord.
- SOLID, rendu concret (une raison de changer par classe, dépendre des ports, interfaces par use case).

**testing.md**
- Pyramide : domaine en tests unitaires sans mock ; application avec des faux ports écrits à la main ;
  persistance contre une vraie base (conteneur) ; HTTP par appel réel ; un test d'architecture ; un test de
  concurrence pour chaque invariant critique.
- Test d'abord pour tout changement de comportement ; un test par comportement, nommé d'après ce comportement.
- Déterministe : horloge fixe, pas de réseau externe, pas d'attente.
- Fini = la commande de build du dépôt est verte, test d'architecture compris.

## Modèle d'`AGENTS.md` (sections)

1. What this repo is (2-3 lignes).
2. Stack (versions).
3. Commands : build, un seul test, lancer, base locale.
4. Layout : modules/dossiers et leur place dans l'hexagone.
5. Mandatory reading : quels fichiers de `docs/conventions/` lire, et quand.
6. How the conventions are enforced here : règle → outil / test / fichier.
7. Recipes : ajouter un use case, un adapter entrant, un adapter sortant / repository, une migration — fichiers à
   créer, où, et fichier existant à imiter.
8. Pitfalls : pièges propres à la stack.
9. Deviations : écarts connus au socle, avec raison (et dette à résorber).
10. Conventions version.

## Premier dépôt équipé : corebot-backend

- Copier le socle, réécrire `AGENTS.md` en anglais selon le modèle (en reprenant ce qu'il contient déjà).
- Recettes écrites à partir du code réel (ex. `ReservationUseCase` → `ReservationService` → `ReservationTools`,
  branchement dans `ConversationModule`).
- Table de vérification : ARCH → `ArchitectureTest` ; null-safety → NullAway ; etc.
- Deviations : relever les écarts constatés à la revue (identité passée par le LLM, session inutilisée, objets du
  domaine sérialisés vers le LLM, logique de traduction dupliquée, cache dans `MenuTools`, `systemDefault()` au lieu
  de l'horloge injectée). On les liste, on ne les corrige pas dans ce travail.

## Critère de réussite

Une IA sans autre contexte que le dépôt reçoit une petite demande dans corebot-backend (par exemple : « ajouter un
outil qui donne les allergènes d'un plat ») et produit du code qui passe le build et le test d'architecture et
respecte le nommage et les recettes, sans correction de notre part. On fait cet essai une fois le dépôt équipé, et
on corrige les documents d'après ce qui a manqué.

## Décisions prises par Claude (à vérifier)

- Le modèle d'`AGENTS.md` vit dans `docs/conventions/templates/` : il voyage avec le socle, et l'extraction en
  dépôt dédié n'aura qu'un dossier à déplacer.
- Règle « code nouveau conforme, code existant non refactoré hors tâche » pour les dépôts clients existants.
- Faux ports écrits à la main plutôt que bibliothèque de mock (c'est déjà la pratique de corebot-backend).
- Identifiants de règles `ARCH-n`, `CONS-n`, `PRAC-n`, `TEST-n` ; limites ~150 lignes par fichier du socle,
  ~200 lignes pour `AGENTS.md`.
- `CLAUDE.md` importe seulement `AGENTS.md` ; la lecture du socle passe par la liste obligatoire.
- Les écarts relevés dans corebot-backend sont listés, pas corrigés, dans ce travail.

## Laissé au réalisateur

- La formulation exacte des règles et leur numérotation, dans le respect des limites de longueur.
- Le choix des exemples génériques dans le socle.
- Le contenu du CHANGELOG initial (version 0.1.0).
