# Conventions réutilisables — plan de réalisation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Écrire le socle de conventions (`docs/conventions/`), sa déclinaison Java, deux skills de méthode, et
réécrire l'`AGENTS.md` de corebot-backend à partir du modèle, pour qu'une IA écrive du code conforme du premier coup.

**Architecture:** Markdown uniquement. Normes indépendantes du langage (`docs/conventions/*.md`), règles Java
(`languages/java.md`), skills de méthode (`skills/`), modèles (`templates/`) ; le tout autonome et extractible.
L'`AGENTS.md` du dépôt dit comment le socle s'applique ici.

**Tech Stack:** Markdown. Vérifications par commandes bash et Gradle (`ArchitectureTest`).

**Spec:** `docs/superpowers/specs/2026-12-13-conventions-design.md`

## Global Constraints

- Langue : anglais pour tous les livrables.
- Fichiers de règles du socle et `languages/java.md` : ≤ 150 lignes chacun. `AGENTS.md` : ≤ 200 lignes.
  Skills : ≤ 60 lignes chacune.
- Le socle (`docs/conventions/*.md` à la racine du dossier, et `skills/`) ne cite aucun langage, framework ou
  outil. Mots interdits : `Java`, `Kotlin`, `Javalin`, `jOOQ`, `Spring`, `LangChain`, `Gradle`, `NullAway`,
  `ArchUnit`, `Postgres`, `Testcontainers`, `corebot`. Exemples génériques (`OrderUseCase`, `PlaceOrderCommand`).
  `languages/` et `templates/` en sont exemptés.
- Format d'une règle, identique partout :
  ```markdown
  ### ARCH-003 — Inbound adapters only call use case interfaces
  **MUST.** <énoncé à l'impératif, 1-3 lignes>
  *Why:* <une ligne>
  *Checked by:* <architecture test | build | review | the minimal-diff skill>
  ```
  Les règles `JAVA-nnn` ajoutent une ligne `*Implements:* PRAC-011` (règle(s) du socle concrétisée(s)).
- Identifiants : préfixe + trois chiffres, figés par le catalogue ci-dessous ; ne pas renuméroter ; une règle
  supprimée laisse son numéro vide.
- Version du socle : `0.1.0`.
- Commits : uniquement avec l'accord de l'utilisateur, sur la branche qu'il désigne. Chaque tâche se termine par
  un commit proposé.

## Catalogue des règles

Contrat entre les tâches qui écrivent les règles et celle qui les cite (tâche 5). Contenu : section « Contenu du
socle » du spec.

| ID | Titre |
|---|---|
| ARCH-001 | Layers: domain, application, adapters, composition root; one hexagon per feature |
| ARCH-002 | Dependencies point inward; the domain does no I/O and uses no framework |
| ARCH-003 | Inbound adapters only call use case interfaces |
| ARCH-004 | Outbound adapters implement a port; adapters never depend on each other, on services, or call use cases |
| ARCH-005 | Business decisions live in the domain, as pure rules with an injected clock |
| ARCH-006 | Transactions go through a port and are opened by the application |
| ARCH-007 | Adapters own their DTOs; domain objects never cross a boundary as is |
| ARCH-008 | Everything is wired in the composition root |
| ARCH-009 | An architecture test enforces ARCH-002 to ARCH-004 |
| CONS-001 | Application naming: `XxxUseCase`, `XxxService`, `XxxPort` |
| CONS-002 | Adapter naming `<Tech><Concept><Role>`; `XxxCommand`, `XxxQuery`, `XxxResult` |
| CONS-003 | Find the existing equivalent and imitate it before writing |
| CONS-004 | One way per concern; a new dependency is justified |
| CONS-005 | Each piece of logic lives in one place |
| CONS-006 | Identifiers are value objects, used the same way everywhere |
| CONS-007 | Expected outcomes are typed results; exceptions are for bugs and infrastructure; one error mapping per inbound boundary |
| CONS-008 | Configuration is read once at startup, passed in, and fails fast when missing |
| CONS-009 | Booleans are named as predicates: `isXxx`, `hasXxx`, `canXxx` |
| CONS-010 | Make the smallest change that solves the problem; reuse before writing; fewer lines beat boilerplate |
| PRAC-001 | Absence is explicit (null-safety or equivalent) |
| PRAC-002 | Immutable by default |
| PRAC-003 | Time comes from an injected clock; time zones are explicit |
| PRAC-004 | Validate at the boundaries; domain constructors guard invariants |
| PRAC-005 | No secret in code, logs or tests |
| PRAC-006 | Identity comes from a server-side authenticated context, never from untrusted input (LLM output included) |
| PRAC-007 | Logs carry no personal data; levels are consistent |
| PRAC-008 | Concurrent invariants are protected by the database and tested |
| PRAC-009 | A cache is a decorator of a port |
| PRAC-010 | No dead code, no unused abstraction |
| PRAC-011 | Declarative over imperative: transformation pipelines over loops with mutable accumulators |
| PRAC-012 | Closed sets of outcomes are closed hierarchies, handled exhaustively without a default branch |
| PRAC-013 | Domain logic is written as pure functions |
| PRAC-014 | SOLID, made concrete |
| TEST-001 | Domain: unit tests without mocks. Application: hand-written fake ports |
| TEST-002 | Persistence against a real database; HTTP through a real call |
| TEST-003 | One architecture test (see ARCH-009) |
| TEST-004 | One concurrency test per critical invariant |
| TEST-005 | Test first for any behavior change; one test per behavior, named after it |
| TEST-006 | Tests are deterministic: fixed clock, no external network, no sleep |
| TEST-007 | Done means the repo's build command is green, architecture test included |
| JAVA-001 | Every class is `@NullMarked` (JSpecify); nullable values are `@Nullable`; the null checker fails the build |
| JAVA-002 | `Optional` only as a return type; never a field, a parameter, or inside a collection |
| JAVA-003 | Records for value objects, commands, queries, results and DTOs; validation and defensive copies in the compact constructor |
| JAVA-004 | Closed outcomes are a `sealed interface` of records, consumed with `switch` pattern matching and no `default` |
| JAVA-005 | Streams for transformations (`.toList()`); a plain loop only for early exit, backtracking or checked exceptions |
| JAVA-006 | `java.util.function` types and method references over anonymous classes and ad-hoc single-method interfaces |
| JAVA-007 | Boolean names `isXxx`/`hasXxx`/`canXxx`, record components included (`boolean isActive`) |
| JAVA-008 | Classes are `final` by default, dependencies are constructor-injected, no mutable static state |
| JAVA-009 | Time comes from an injected `java.time.Clock`; never `now()` without a clock |

Correspondances `*Implements:*` : JAVA-001/002 → PRAC-001 ; JAVA-003 → PRAC-002, PRAC-004 ; JAVA-004 → PRAC-012,
CONS-007 ; JAVA-005 → PRAC-011 ; JAVA-006 → PRAC-013 ; JAVA-007 → CONS-009 ; JAVA-008 → PRAC-002, ARCH-008 ;
JAVA-009 → PRAC-003.

## Review Focus

1. **L'IA ne lit que `AGENTS.md` et ignore le socle.** La liste de lecture obligatoire est dans les 30 premières
   lignes d'`AGENTS.md` et du modèle → tâches 4 et 5.
2. **Une recette pointe vers un fichier qui n'existe pas.** Tout chemin cité dans `AGENTS.md` existe → tâche 5.
3. **`AGENTS.md` cite une règle inexistante.** Chaque identifiant cité est défini → tâche 5.
4. **Le socle contredit le code de corebot sans le déclarer.** Chaque règle est respectée ou listée dans
   *Deviations* → tâche 5.
5. **Sur un dépôt existant, l'IA refactore tout au premier ticket** (ou, avec `minimal-diff`, refuse un changement
   nécessaire). La règle « code nouveau conforme, code existant non refactoré hors tâche » est dans le README, le
   modèle et la skill `minimal-diff` → tâches 3 et 4.

---

### Task 1: `architecture.md` et `consistency.md`

**Files:** Create `docs/conventions/architecture.md`, `docs/conventions/consistency.md`

**Interfaces:** Produces ARCH-001…009, CONS-001…010.

- [ ] **Step 1:** `architecture.md` : une ligne d'intro, un schéma texte des couches et des flèches de dépendance,
  puis ARCH-001 à 009. ARCH-003/004 avec un mini-exemple générique interdit (`OrderController` →
  `OrderRepositoryPort`).
- [ ] **Step 2:** `consistency.md` : CONS-001 à 010. CONS-001/002 en tableau « élément → nom → exemple ».
  CONS-010 renvoie à la skill `minimal-diff`.
- [ ] **Step 3: Vérifier.**
  ```bash
  cd docs/conventions
  wc -l architecture.md consistency.md                                     # ≤ 150 chacun
  grep -cE '^### (ARCH|CONS)-[0-9]{3} — ' architecture.md consistency.md    # 9 et 10
  grep -c '^\*Checked by:\*' architecture.md consistency.md                 # 9 et 10
  grep -nE 'Java|Kotlin|Javalin|jOOQ|Spring|LangChain|Gradle|NullAway|ArchUnit|Postgres|Testcontainers|corebot' \
       architecture.md consistency.md                                       # rien
  ```
- [ ] **Step 4:** Proposer le commit `docs(conventions): add architecture and consistency rules`.

### Task 2: `good-practices.md` et `testing.md`

**Files:** Create `docs/conventions/good-practices.md`, `docs/conventions/testing.md`

**Interfaces:** Produces PRAC-001…014, TEST-001…007.

- [ ] **Step 1:** `good-practices.md` : PRAC-001 à 014. PRAC-006 avec l'exemple générique d'un outil LLM qui
  reçoit `userId` en paramètre (interdit) face à un contexte injecté côté serveur (attendu). PRAC-014 décline
  chaque lettre de SOLID en une ligne concrète (S : une raison de changer ; O : étendre par une nouvelle
  implémentation de port ; L : une implémentation de port respecte son contrat documenté ; I : une interface de
  use case par fonctionnalité ; D : l'application dépend des ports).
- [ ] **Step 2:** `testing.md` : en tête, tableau « couche → type de test → doubles autorisés » ; puis TEST-001 à
  007. TEST-005 renvoie à la skill `tdd`.
- [ ] **Step 3: Vérifier** comme en tâche 1 ; attendus : 14 et 7 règles, 14 et 7 `*Checked by:*`, aucun mot
  interdit.
- [ ] **Step 4:** Proposer le commit `docs(conventions): add good practices and testing rules`.

### Task 3: `languages/java.md` et les skills

**Files:**
- Create `docs/conventions/languages/java.md`
- Create `docs/conventions/skills/tdd/SKILL.md`, `docs/conventions/skills/minimal-diff/SKILL.md`

**Interfaces:**
- Consumes: catalogue (identifiants du socle pour `*Implements:*`).
- Produces: JAVA-001…009 ; skills nommées `tdd` et `minimal-diff` (frontmatter `name`, `description`).

- [ ] **Step 1:** `java.md` : JAVA-001 à 009, chacune avec `*Implements:*` (table de correspondance ci-dessus) et
  un exemple de 2 à 6 lignes « do » (et « don't » quand il éclaire).
- [ ] **Step 2:** `skills/tdd/SKILL.md`. `description` : « Use before writing or changing any behavior: one
  failing test, the minimal code, then refactor. » Étapes : choisir un comportement ; écrire le test nommé
  d'après lui ; le lancer et constater l'échec pour la bonne raison ; code minimal ; lancer la commande de build
  du dépôt (`AGENTS.md` → *Commands*) ; refactorer à vert ; recommencer. Renvoie à TEST-005, 006, 007.
- [ ] **Step 3:** `skills/minimal-diff/SKILL.md`. `description` : « Use before declaring a task done: review your
  own diff and make it as small as possible. » Étapes : `git status` et `git diff` (fichiers non suivis compris) ;
  pour chaque bloc : nécessaire à la tâche ? déjà écrit ailleurs (chercher avant) ? réutilisable ? supprimable ?
  conforme aux règles (citer l'identifiant) ? ; annuler tout changement hors tâche, sans refactorer le code
  existant non demandé ; relancer le build. Renvoie à CONS-003, 005, 010, PRAC-010.
- [ ] **Step 4: Vérifier.**
  ```bash
  cd docs/conventions
  wc -l languages/java.md skills/*/SKILL.md                     # ≤ 150, ≤ 60
  grep -cE '^### JAVA-[0-9]{3} — ' languages/java.md           # 9
  grep -c '^\*Implements:\*' languages/java.md                  # 9
  head -4 skills/tdd/SKILL.md skills/minimal-diff/SKILL.md      # frontmatter name + description
  grep -nE 'Java|Kotlin|Javalin|jOOQ|Spring|LangChain|Gradle|NullAway|ArchUnit|Postgres|Testcontainers|corebot' \
       skills/*/SKILL.md                                        # rien
  ```
- [ ] **Step 5:** Proposer le commit `docs(conventions): add Java rules and tdd, minimal-diff skills`.

### Task 4: README du socle, CHANGELOG et modèles

**Files:** Create `docs/conventions/README.md`, `docs/conventions/CHANGELOG.md`,
`docs/conventions/templates/AGENTS.md`, `docs/conventions/templates/CLAUDE.md`

**Interfaces:**
- Produces: le modèle d'`AGENTS.md` avec 11 sections, dans cet ordre et avec ces titres exacts :
  `## What this repo is`, `## Mandatory reading`, `## How to work`, `## Stack`, `## Commands`, `## Layout`,
  `## How the conventions are enforced here`, `## Recipes`, `## Pitfalls`, `## Deviations`,
  `## Conventions version`.

- [ ] **Step 1:** `README.md` : version `0.1.0` ; index (normes, `languages/`, `skills/`, `templates/`) ; *Norms
  vs skills* (2 lignes) ; *When to read which file* (architecture + consistency + le fichier de langage avant toute
  modification ; testing avant un test ; good-practices avant entrées externes, temps, erreurs, config) ;
  *Existing codebases* ; *Deviating from a rule* ; *Install and update* (copier `docs/conventions/`, copier
  `skills/*` dans `.claude/skills/`, remplir le modèle ; mise à jour = remplacer le dossier et recopier les skills).
- [ ] **Step 2:** `CHANGELOG.md` : `0.1.0 — 2026-12-13 — Initial core: 40 rules, Java rules (9), skills tdd and
  minimal-diff.`
- [ ] **Step 3:** `templates/AGENTS.md` : les 11 sections, chacune avec un commentaire `<!-- ... -->` qui dit quoi
  y mettre. *Mandatory reading* et *How to work* sont déjà remplis (identiques partout) : *How to work* résume en
  3 lignes `tdd` et `minimal-diff` et donne leurs chemins.
- [ ] **Step 4:** `templates/CLAUDE.md` : la seule ligne `@AGENTS.md`.
- [ ] **Step 5: Vérifier.**
  ```bash
  cd docs/conventions
  grep -c '^## ' templates/AGENTS.md                            # 11
  grep -n '^## Mandatory reading' templates/AGENTS.md           # ligne ≤ 30
  grep -ln 'Existing codebases' README.md templates/AGENTS.md   # les deux
  for f in $(grep -oE '[a-z-]+(/[a-zA-Z-]+)*\.md' README.md | sort -u); do [ -f "$f" ] || echo "missing $f"; done  # rien
  ```
- [ ] **Step 6:** Proposer le commit `docs(conventions): add index, changelog and templates`.

### Task 5: équiper corebot-backend

**Files:**
- Modify: `AGENTS.md` (réécrit en anglais depuis le modèle)
- Create: `.claude/skills/tdd/SKILL.md`, `.claude/skills/minimal-diff/SKILL.md` (copies exactes)
- Unchanged: `CLAUDE.md`

- [ ] **Step 1:** Copier les skills : `cp -r docs/conventions/skills/* .claude/skills/`.
- [ ] **Step 2:** Reprendre tout le contenu de l'`AGENTS.md` actuel (commandes, modules, NullAway, migrations sans
  préfixe `V`, jOOQ depuis `001_*.sql` seulement, Docker pour Testcontainers, `dev.env`, `index.html`) dans
  *Commands*, *Layout* ou *Pitfalls*. *Mandatory reading* ajoute `docs/conventions/languages/java.md`.
- [ ] **Step 3:** *How the conventions are enforced here* : ARCH-002/003/004, ARCH-009, TEST-003 →
  `features/conversation/src/test/java/dev/stephyu/conversation/ArchitectureTest.java` ; PRAC-001, JAVA-001 →
  NullAway en erreur (`./gradlew build`) ; TEST-002 → `Postgres*RepositoryTest` (Testcontainers) ; ARCH-008 →
  `config/src/main/java/dev/stephyu/config/dependency/ConversationModule.java` ; le reste → revue et skill
  `minimal-diff`.
- [ ] **Step 4:** *Recipes*, avec en tête les préfixes `$M = features/conversation/src/main/java/dev/stephyu/conversation`
  et `$T` (équivalent test) ; toute classe citée par son chemin relatif à ce préfixe :
  1. *Add a use case* : `application/usecase/XxxUseCase.java` + `application/XxxService.java` (+ port dans
     `application/port/outbound/`) ; imiter `application/usecase/ReservationUseCase.java`,
     `application/ReservationService.java`, `application/ReservationServiceTest.java` ; brancher dans
     `ConversationModule`.
  2. *Add an LLM tool* : `adapter/inbound/llm/XxxTools.java` ; imiter `adapter/inbound/llm/ReservationTools.java`
     et son test ; ajouter à `.tools(...)` ; mettre à jour le prompt de `adapter/outbound/llm/ConversationAgentLlm.java`
     et `adapter/outbound/llm/ConversationAgentLlmPromptTest.java`.
  3. *Add an HTTP endpoint* : imiter `adapter/inbound/web/SendMessageController.java` ; l'ajouter à la liste
     renvoyée par `ConversationModule.httpEndpoints`.
  4. *Add a repository* : `adapter/outbound/persistence/postgres/PostgresXxxRepository.java` ; imiter
     `adapter/outbound/persistence/postgres/PostgresReservationRepository.java` et son `…TestSupport`.
  5. *Add a migration* : `NNN_description.sql` ; renvoi à *Pitfalls* (jOOQ).
- [ ] **Step 5:** *Deviations*, en-tête « Do not copy these patterns; do not fix them outside a task that asks for
  it. », une ligne par écart (règle, où) : PRAC-006 (`ReservationTools` reçoit `channelUserId`/`establishmentId`
  du LLM) ; PRAC-010 (`ConversationSession` chargée et sauvée, jamais lue) ; ARCH-007 (`EstablishmentTools`,
  `OpeningHoursTools` sérialisent des objets du domaine) ; CONS-005 (traduction dans `MenuTools`,
  `PostgresEstablishmentRepository`, `EstablishmentService`) ; CONS-006 (`MenuSearchQuery`/`MenuItemSearchQuery`
  prennent un `UUID`) ; PRAC-009 (cache dans `MenuTools`) ; PRAC-003/JAVA-009 (`ZoneId.systemDefault()` dans
  `ConversationAgentAdapter`) ; CONS-008 (`LlmModelConfig` lu dans `ConversationModule`, clé par défaut `"xxx"`) ;
  CONS-007 (`BusinessException` jamais levée, rejet du guardrail → 500) ; CONS-009/JAVA-007 (booléens `active`,
  `reservable`, `openForDate`…).
- [ ] **Step 6: Revue croisée (Review Focus n° 4).** Pour chacune des 49 règles, constater dans le code qu'elle est
  respectée ou listée dans *Deviations* ; compléter.
- [ ] **Step 7: Vérifier.**
  ```bash
  wc -l AGENTS.md                                               # ≤ 200
  grep -n '^## Mandatory reading' AGENTS.md                     # ligne ≤ 30
  diff -r docs/conventions/skills .claude/skills                # rien
  for id in $(grep -oE '\b(ARCH|CONS|PRAC|TEST|JAVA)-[0-9]{3}\b' AGENTS.md | sort -u); do
    grep -rqE "^### $id — " docs/conventions || echo "unknown $id"; done            # rien
  M=features/conversation/src/main/java/dev/stephyu/conversation
  T=features/conversation/src/test/java/dev/stephyu/conversation
  for p in $(grep -oE '`[A-Za-z0-9_./*-]+\.(java|kts|sql|md|html)`' AGENTS.md | tr -d '`' | grep -vE '\*|NNN|Xxx' | sort -u); do
    [ -e "$p" ] || [ -e "$M/$p" ] || [ -e "$T/$p" ] || echo "missing $p"; done      # rien
  ./gradlew :features:conversation:test --tests "*ArchitectureTest"               # BUILD SUCCESSFUL
  ```
- [ ] **Step 8:** Proposer le commit `docs: equip corebot-backend with the conventions core`.

### Task 6: Essai à blanc (critère de réussite du spec)

Ne se lance qu'avec l'accord de l'utilisateur : il faut une session d'IA vierge.

- [ ] **Step 1:** Dans une session neuve, donner uniquement : « Add an LLM tool that returns the allergens of a given
  dish. Follow AGENTS.md. »
- [ ] **Step 2:** Constater : build et `ArchitectureTest` verts ; nommage CONS-001/002, CONS-009 ; recette *Add an
  LLM tool* suivie ; aucun écart de *Deviations* recopié (pas de `channelUserId` en paramètre) ; diff minimal.
- [ ] **Step 3:** Corriger le document fautif pour chaque correction nécessaire ; `CHANGELOG.md` → `0.1.1` si le
  socle change. Jeter le code de l'essai.

---

# Phase 2 — normes autonomes, veille, cohérence (version 0.2.0)

Décisions : la doc ne cite aucune skill ; aucune skill n'est livrée ; tout le reste de la veille est ajouté ; les
mineurs différés de la phase 1 sont corrigés. Contraintes globales de la phase 1 inchangées, sauf : la liste de
mots interdits exempte aussi `README.md` et `CHANGELOG.md` ; `languages/java-examples.md` ≤ 400 lignes.

## Catalogue — ajouts et changements

| ID | Titre |
|---|---|
| ARCH-010 | Structural decisions are recorded as ADRs |
| CONS-011 | Extract duplication at the third occurrence |
| CONS-012 | Migrate every caller, then delete the old API in the same change |
| CONS-013 | Comments explain why; a constraint becomes a type, a check or a test |
| CONS-014 | Changes stay small; one dependency upgrade per change |
| CONS-015 | Names come from the domain glossary |
| PRAC-015 | Make illegal states unrepresentable; parse external data at the boundary |
| PRAC-016 | Operations are idempotent |
| PRAC-017 | Fix the root cause, not the symptom |
| TEST-008 | Tests verify behavior through public interfaces |
| TEST-009 | Prove it works on the real artifact |
| JAVA-010 | Formatting is done by a formatter in the build |

Changés : CONS-005 (renvoie à CONS-011), CONS-010 (sans skill : « the diff contains only what the task requires »),
CONS-009 (`shouldXxx` admis), PRAC-008 (*Checked by* : review), PRAC-010 (un port dont la seule autre
implémentation est un faux de test reste justifié), TEST-005 (sans skill), *Checked by* honnêtes pour ARCH-002 et
PRAC-012.

### Task 7: retirer les skills et nettoyer le socle
- [ ] Supprimer `docs/conventions/skills/`, `.claude/skills/` (et `.claude/` s'il est vide).
- [ ] Retirer toute mention de skill dans `docs/conventions/` (README : index, « Norms vs skills », installation).
- [ ] Appliquer les règles changées ci-dessus.
- [ ] Vérifier : `grep -rniE 'skill' docs/conventions AGENTS.md` → rien.

### Task 8: nouvelles règles
- [ ] Écrire les 12 règles ajoutées dans leur fichier (préfixe = fichier ; JAVA-010 dans `java.md`).
- [ ] README : section *Evolving the conventions* (échelle de correction : architecture → types/lint/tests
  automatiques → doc) ; *When to read which file* inclut `java-examples.md`, `GLOSSARY.md`, `docs/adr/`.
- [ ] Vérifier : comptes ARCH 10, CONS 15, PRAC 17, TEST 9, JAVA 10 ; formats ; mots interdits ; limites de lignes.

### Task 9: `languages/java-examples.md`
- [ ] Domaine neutre (commandes de produits). EX-01 identifiant ; EX-02 use case + Command/Query/Result sealed ;
  EX-03 policy pure avec `Clock` ; EX-04 service + transaction ; EX-05 port + repository ; EX-06 adapter HTTP +
  DTO + mapping des résultats ; EX-07 outil LLM avec identité côté serveur ; EX-08 racine de composition ;
  EX-09 tests (domaine, service avec faux port, `shouldXxx`) ; EX-10 `ArchitectureTest` (couches + nommage).
  Chaque exemple cite les règles qu'il illustre ; aucun framework web/SQL précis hors commentaires.
- [ ] Vérifier : 10 sections `## EX-0n`/`## EX-10`, chaque règle citée existe.

### Task 10: modèles et corebot
- [ ] Modèles : `AGENTS.md` (*How to work* → *Definition of done* ; *Deviations* → pointeur vers
  `docs/DEVIATIONS.md` ; *Commands* avec échelle de validation ; recettes citant EX-nn) ; nouveaux
  `templates/DEVIATIONS.md`, `templates/GLOSSARY.md`, `templates/ADR.md`.
- [ ] corebot : `AGENTS.md` réécrit selon le modèle ; `docs/DEVIATIONS.md` (tableau actuel + Spotless absent) ;
  `docs/GLOSSARY.md` (termes tirés du code) ; `docs/adr/0001-hexagonal-architecture-with-manual-wiring.md` ;
  règles de nommage ArchUnit (use cases, services, ports) ajoutées à `ArchitectureTest` — elles doivent passer.
- [ ] Corriger les mineurs : JUnit 6 ; `$M` défini avant usage ; repli quand il n'y a pas de fichier de langage.
- [ ] Vérifier : identifiants, chemins, limites, `ArchitectureTest` vert ; CHANGELOG `0.2.0`.

### Task 11: relecture neuve de cohérence, puis essai à blanc (avec accord)
