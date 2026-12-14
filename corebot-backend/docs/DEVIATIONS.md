# Deviations from the conventions

Known gaps between this repository and `docs/conventions/`. New code follows the conventions and the examples file;
the code listed here is left as is outside a task that asks to fix it. Remove a line when its gap is fixed.

| Rule | Where | Gap | Decision |
|---|---|---|---|
| PRAC-006 | `ReservationTools`, `MenuTools`, `EstablishmentTools`, `OpeningHoursTools`, `SendMessageController`, `ConversationAgentLlm` | `establishmentId` (all tools) and `channelUserId` (`ReservationTools`) are tool parameters filled by the LLM; the prompt tells the model to pass them; the HTTP client sends them unauthenticated | to fix (see EX-07) |
| LLMS-004 | build, existing tools | no `-parameters` compiler flag: tool parameters without `@P(name = …)` reach the model as `arg0`, `arg1` | to fix |
| PRAC-016 | `ReservationTools.createReservation`, `ReservationService` | creating a reservation is not idempotent: a retried tool call books twice | to fix |
| PRAC-010 | `HandleConversationService`, `ConversationSession` | the session is loaded and saved but never read; memory is keyed by `channelUserId` and `establishmentId` | to fix |
| PRAC-015, CODE-005 | `RequestedAvailability` | a `String` status plus nullable fields instead of a closed hierarchy | to fix |
| ARCH-007 | `EstablishmentTools`, `OpeningHoursTools` | serialize domain objects (`EstablishmentInfo`, `AvailabilitySnapshot`) for the LLM | to fix |
| CONS-005 | `MenuTools`, `PostgresEstablishmentRepository`, `EstablishmentService` | translation fallback logic written three times | to fix |
| CONS-006 | `MenuSearchQuery`, `MenuItemSearchQuery`, `MenuTools`, `ConversationAgentPort`, `Table` | raw `UUID` or `String` instead of `EstablishmentId`; `tableId` raw `UUID`; `channelUserId` raw `String` everywhere | to fix |
| CONS-001, CONS-002 | `MenuUseCase` and `domain/menu/` | query and result types live in the domain instead of being nested in the use case | to fix |
| CONS-002 | `ReservationUseCase.ReservationLookup`, `ConversationAgentAdapter` | `ReservationLookup` is neither a `…Query` nor a `…Command`; the agent adapter has no technology prefix | to fix |
| CONS-007 | `BusinessException`, `ConversationInputGuardrail` | `BusinessException` is never thrown; a guardrail rejection ends as HTTP 500 | to fix |
| CONS-007 | `GlobalExceptionHandlers` | `IllegalArgumentException` (invalid input) falls into the generic handler and becomes HTTP 500 instead of 400 | to fix |
| CONS-007, CODE-007 | `MenuTools`, `ReservationTools`, `EstablishmentTools`, `OpeningHoursTools` | each tool method catches `Exception` itself; no single tool error handler | to fix (see EX-07) |
| JAVA-002 | `ReservationPolicy` | `Optional<List<Table>>` instead of an empty list | to fix |
| CONS-008 | `ConversationModule`, `LlmModelConfig` | LLM config read inside the module, default API key `"xxx"` instead of failing fast | to fix |
| CONS-009, JAVA-007 | `Table`, `ExistingReservation`, `EstablishmentInfo`, `RequestedAvailability`, `ReservationConfig`, `ReservationRepositoryPort`, `ReservationPolicy` | booleans `active`, `reservable`, `openForDate`, `openForTime`, `allowTableMerging`, `lockForBooking`, `lock`, `allowMerging`, `withinHours`, `fitsOnlyWithMerging`, `referenceExists` | to fix |
| PRAC-003, JAVA-009 | `ConversationAgentAdapter`, `ConversationModule`, `MenuTools`, `PostgresRestaurantAvailabilityRepository` | `ZoneId.systemDefault()` and `Instant.now()` without the injected clock; no per-establishment time zone | to fix |
| PRAC-009, OPER-002, OPER-003 | `MenuTools`, `PostgresRestaurantAvailabilityRepository` | hand-written caches inside an inbound adapter and a repository, not port decorators; `ConcurrentHashMap` without maximum size | to fix |
| CODE-002 | `ReservationRepositoryPort.loadCapacitySnapshot` | boolean flag `lockForBooking` | to fix |
| OPER-001 | `ConversationModule` | the model client has no explicit timeout or retry policy; no resilience library | to fix |
| OPER-002 | `InMemoryConversationStateRepository`, `ConversationModule` | the session map and the per-key chat memories grow without bound | to fix |
| OPER-004 | logs | plain-text logs, no correlation identifier per request | to fix |
| LLMS-005 | `ConversationModule`, `SendMessageController` | no token cap per conversation, no rate limit per channel user | to fix |
| LLMS-006 | tests | no evaluation conversations for the agent | to fix |
| PRAC-007 | `ReservationTools`, `ConversationAgentAdapter`, `HandleConversationService` | logs `channelUserId` (a phone number), customer names and message contents | to fix |
| JAVA-005 | `MenuTools`, `PostgresMenuSearchRepository`, `GlobalExceptionHandlers`, `ReservationPolicy.availableTables` | accumulator loops where a stream fits | to fix |
| JAVA-008 | `HandleConversationService` | not `final` | to fix |
| JAVA-010 | build | no formatter in the build yet | to fix |
| TEST-010, JAVA-015 | build | no coverage report, no static analysis | to fix |
| CONS-017 | build | versions declared in each module's build file, no version catalog; no vulnerability scan | to fix |
| TEST-001 | `EstablishmentToolsTest`, `OpeningHoursToolsTest` | inbound adapter tests run on PostgreSQL instead of a fake use case | to fix |
| TEST-002, TEST-008 | `SendMessageControllerTest` | the controller is never called through a real HTTP request; the tests check record constructors | to fix |
| TEST-006 | `PostgresReservationRepositoryTest`, `PostgresReservationRepositoryTestSupport`, `OpeningHoursToolsTest` | `Thread.sleep` to observe the lock wait; `LocalDate.now(ZoneId.systemDefault())` and `Clock.system(...)` instead of a fixed clock | to fix |
| CONS-004 | `features/conversation/build.gradle.kts` | unused test dependency `langchain4j-ollama` | to fix |
