# AGENTS.md

Backend d'un chatbot de restaurant (réservations, menu, horaires). Stack : Java 25, Gradle 9 (Kotlin DSL), Javalin 7, jOOQ, Flyway, PostgreSQL 17, LangChain4j sur une API compatible OpenAI (DeepSeek).

## Commandes

```sh
./gradlew build                                   # compile + Error Prone/NullAway + tests
./gradlew :features:conversation:test --tests "*ReservationToolsTest"   # un seul test
docker compose -f docker/postgres-compose.yml up -d                     # Postgres local
./gradlew :app:run                                # port 3000 (ou $PORT)
```

- Les tests `Postgres*RepositoryTest` utilisent Testcontainers : Docker doit tourner.
- `:app:run` lit `DB_URL`, `DB_USER` et `DB_PASSWORD` (obligatoires) et `DEEPSEEK_BASE_URL`, `DEEPSEEK_MODEL` et `DEEPSEEK_API_KEY` dans l'environnement. Les valeurs locales sont dans `dev.env` (ignoré par git, pas chargé automatiquement).
- `index.html` à la racine est un client de test qui appelle `POST /api/v1/conversation/send_message`.

## Architecture

Modules : `app` (main) → `config` (bootstrap et câblage) → `features:conversation` (métier) → `shared`.

- Pas de framework d'injection de dépendances : tout est instancié à la main dans `config/.../AppBootstrap` et `config/.../dependency/ConversationModule`. Un nouvel adapter, outil ou contrôleur doit y être branché.
- `features/conversation` suit une architecture hexagonale : `domain/`, `application/` (use cases et `port/outbound/`) et `adapter/` (`inbound/web` pour Javalin, `outbound/llm` pour LangChain4j, `outbound/persistence` pour jOOQ).
- Agent LLM : l'interface `ConversationAgentLlm` (prompt système en annotation, vérifié par `ConversationAgentLlmPromptTest`) et les classes `*Tools` (`@Tool` LangChain4j) qui s'appuient sur les ports. La mémoire est de 20 messages par session, et l'état de conversation est en mémoire.

## Pièges

- **NullAway en erreur** (mode JSpecify, `OnlyNullMarked`) : annoter les classes avec `@NullMarked` et les valeurs nullables avec `@Nullable`. NullAway est désactivé sur le code de test.
- **Migrations** : `features/conversation/src/main/resources/db/migration/NNN_description.sql` (pas de préfixe `V`, Flyway est configuré avec un préfixe vide). Le code jOOQ (`dev.stephyu.conversation.jooq.generated`) est généré à la compilation **uniquement à partir de `001_*.sql`**. Une migration de schéma dans un autre fichier ne sera pas visible par jOOQ si on ne modifie pas `jooq { ... scripts }` dans `features/conversation/build.gradle.kts`.
