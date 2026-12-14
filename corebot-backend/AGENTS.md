# AGENTS.md

## What this repo is
Backend of a restaurant chatbot: reservations, menu, opening hours and establishment information, answered by an
LLM agent that calls the application through tools. One HTTP entry point: `POST /api/v1/conversation/send_message`.

## Mandatory reading
Before changing any code, read:
1. `docs/conventions/architecture.md`, `docs/conventions/consistency.md`, `docs/conventions/code-design.md` and
   `docs/GLOSSARY.md`.
2. `docs/conventions/languages/java.md`, and `docs/conventions/languages/java-examples.md` when writing a new
   building block.
3. `docs/conventions/testing.md` before writing a test; `docs/conventions/good-practices.md` before touching external
   input, identity, time, errors, logs or configuration; `docs/conventions/operations.md` before adding an outbound
   call, a cache, an in-memory store or a log; `docs/adr/` before a structural change.
4. `docs/conventions/llm.md` before changing a prompt, a tool or the agent.
5. `docs/DEVIATIONS.md` before imitating existing code: imitate the examples and the conventions, not a listed gap.

## Definition of done
- Every behavior change comes with its tests, written first (TEST-005). Test methods are named `shouldXxx`.
- The diff contains only what the task requires (CONS-010).
- `./gradlew build` is green (TEST-007); a change visible from outside was exercised for real (TEST-009), e.g. with
  `./gradlew :app:run` and `index.html`. When Docker or the DeepSeek key is not available, say which step was not run
  and why, instead of declaring the change done.

## Stack
- Java 25, Gradle 9 (Kotlin DSL), Error Prone + NullAway (JSpecify mode).
- Javalin 7 (HTTP), Jackson (JSON).
- PostgreSQL 17, Flyway (migrations), jOOQ (queries, code generated from the schema).
- LangChain4j on an OpenAI-compatible API (DeepSeek).
- JUnit 6, Testcontainers (PostgreSQL), ArchUnit.

## Commands
Validation ladder:
```sh
./gradlew :features:conversation:test --tests "*ReservationServiceTest"   # 1. one test class while iterating
./gradlew :features:conversation:test                                    # 2. the feature's tests before finishing
./gradlew build                                                          # 3. full check to declare done
```
Other commands:
```sh
./gradlew :features:conversation:test --tests "*ArchitectureTest"   # architecture and naming rules only
docker compose -f docker/postgres-compose.yml up -d                 # local PostgreSQL
./gradlew :app:run                                                  # port 3000 (or $PORT)
```
- Steps 2 and 3 run the Testcontainers tests (`Postgres*RepositoryTest`, `EstablishmentToolsTest`,
  `OpeningHoursToolsTest`). Without Docker they are **skipped, not failed**: the build is green with skipped tests,
  which is not done. Report the number of skipped tests.
- `:app:run` reads `DB_URL`, `DB_USER`, `DB_PASSWORD` (required) and `DEEPSEEK_BASE_URL`, `DEEPSEEK_MODEL`,
  `DEEPSEEK_API_KEY` from the environment. Local values are in `dev.env` (git-ignored, not loaded automatically).
- `index.html` at the root is a test client that calls the HTTP endpoint.

## Layout
`$M` = `features/conversation/src/main/java/dev/stephyu/conversation`, `$T` = the same path under `src/test/java`.

Gradle modules: `app` (main) → `config` (composition root) → `features:conversation` (the feature) → `shared`.

| Hexagon part | Where |
|---|---|
| Composition root | `config/src/main/java/dev/stephyu/config/dependency/ConversationModule.java` (feature objects); `AppBootstrap`, `DatabaseBootstrap`, `JavalinFactory` (infrastructure) |
| Domain | `$M/domain/` |
| Application | `$M/application/` (services), `$M/application/usecase/` (use case interfaces), `$M/application/port/outbound/` (ports) |
| Inbound adapters | `$M/adapter/inbound/web/` (Javalin), `$M/adapter/inbound/llm/` (LangChain4j `@Tool` classes, called by the model) |
| Outbound adapters | `$M/adapter/outbound/llm/` (the agent and its prompt), `$M/adapter/outbound/persistence/` (jOOQ, in-memory) |

## How the conventions are enforced here
| Rules | Mechanism |
|---|---|
| ARCH-002 to ARCH-004, ARCH-009, CONS-001, TEST-003 | `$T/ArchitectureTest.java` (dependencies and naming) |
| PRAC-001, JAVA-001 | NullAway as a compile error on production code (`./gradlew build`) |
| PRAC-012, JAVA-004 | The compiler checks `switch` exhaustiveness over sealed interfaces; review checks there is no `default` |
| TEST-002 | `Postgres*RepositoryTest` against a PostgreSQL container |
| TEST-004, PRAC-008 | Concurrency test in `$T/adapter/outbound/persistence/postgres/PostgresReservationRepositoryTest.java` |
| Everything else | Review |

## Recipes
**Add a use case** — imitate EX-02 (interface), EX-03 (policy), EX-04 (service), EX-09 (tests).
1. `$M/application/usecase/XxxUseCase.java`, with its `Command`/`Query`/`Result` records nested inside.
2. Outbound port(s) in `$M/application/port/outbound/`, named `XxxPort` (EX-05).
3. Decisions in a policy under `$M/domain/<concept>/`, tested alone with a fixed clock.
4. `$M/application/XxxService.java`, tested with hand-written fakes under `$T/application/`.
5. Wire it in `ConversationModule`. New domain terms go into `docs/GLOSSARY.md`.

**Add an LLM tool** — imitate EX-07.
1. Reuse the use case method that already returns the data when there is one (e.g. `MenuUseCase.searchMenuItems`
   returns the allergens). Add the tool method to the tool class of the concept (`<Concept>Tools`) if it exists;
   otherwise create `$M/adapter/inbound/llm/<Concept>Tools.java`, depending on a use case interface. A new method
   follows EX-07 (typed payload, no `try`/`catch`, no cache) even when the other methods of the class are listed
   deviations.
2. Identity (PRAC-006): the agent's memory key is `channelUserId|establishmentId`, built by
   `ConversationAgentAdapter`. A new tool method reads it with `@ToolMemoryId`; it never takes `establishmentId` or
   `channelUserId` as parameters. Parse it with `$M/adapter/llm/ConversationKey.java`. If that class does not exist
   yet, creating it and using it in `ConversationAgentAdapter` is part of the task. Existing tool methods keep their
   parameters (listed in `docs/DEVIATIONS.md`).
3. Test with a fake use case under `$T/adapter/inbound/llm/`, calling the tool through LangChain4j's
   `DefaultToolExecutor`: the test then sees the parameter names and the JSON the model receives.
4. Add a new tool class to `.tools(...)` in `ConversationModule`.
5. Describe when to use it in the system prompt of `$M/adapter/outbound/llm/ConversationAgentLlm.java`, and update
   `$T/adapter/outbound/llm/ConversationAgentLlmPromptTest.java`.
6. Errors: there is no tool error handler yet (`docs/DEVIATIONS.md`), so an unexpected exception reaches the model as
   raw text. Do not add a `try`/`catch` in the tool; adding the handler is a separate task.

**Add an HTTP endpoint** — imitate EX-06.
1. Controller in `$M/adapter/inbound/web/` with a `register(RoutesConfig)` method; request and response records in
   `$M/adapter/inbound/web/dto/`.
2. Add `controller::register` to the list returned by `ConversationModule.httpEndpoints`.
3. Exceptions are mapped once, in `config/src/main/java/dev/stephyu/config/exception/GlobalExceptionHandlers.java`.
   Invalid input is rejected with Javalin's `BadRequestResponse` (mapped to 400); an `IllegalArgumentException` is
   still mapped to 500 here (see `docs/DEVIATIONS.md`).

**Add a repository** — imitate EX-05.
1. `$M/adapter/outbound/persistence/postgres/PostgresXxxRepository.java` implementing the port, built on the shared
   `DSLContext`.
2. Test against PostgreSQL under `$T/adapter/outbound/persistence/postgres/`, reusing only the container setup of
   `$T/adapter/outbound/persistence/postgres/PostgresReservationRepositoryTestSupport.java` (its clock and
   `Thread.sleep` are listed deviations).
3. Wire it in `ConversationModule`.

**Add a migration**
`features/conversation/src/main/resources/db/migration/NNN_description.sql` — read *Pitfalls* first.

## Pitfalls
- **NullAway is an error** (JSpecify mode, `OnlyNullMarked`): annotate classes with `@NullMarked` and nullable values
  with `@Nullable`. NullAway is disabled on test code.
- **Migrations have no `V` prefix**: Flyway is configured with an empty prefix
  (`features/conversation/src/main/resources/db/migration/001_restaurant_menu_schema.sql`).
- **jOOQ only sees `001_*.sql`**: the jOOQ code (`dev.stephyu.conversation.jooq.generated`) is generated at compile
  time from `001_*.sql` only. A schema change in another file is invisible to jOOQ unless `jooq { ... scripts }` is
  changed in `features/conversation/build.gradle.kts`.
- **Transactions**: the `DSLContext` must come from `DatabaseBootstrap.createDslContext` (thread-local transaction
  provider) for repositories to join the transaction opened by `JooqTransactionAdapter`.
- **Conversation memory**: 20 messages per memory key, held in memory; lost on restart.
- **Tool parameter names**: the build does not compile with `-parameters`, so LangChain4j shows the model `arg0`,
  `arg1`… unless each parameter is named: always write `@P(name = "menuItemName", value = "…")`.

## Conventions version
0.2.0
