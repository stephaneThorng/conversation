# Changelog

## 0.2.0 — 2026-12-13

- The conventions are project norms only: every reference to personal skills is removed; process expectations are
  stated on the result (TEST-005 test-first, CONS-010 the diff contains only what the task requires).
- New rules: ARCH-010 (ADRs), CONS-011 to CONS-015 (third occurrence, migrate then delete, comments, change size,
  glossary), PRAC-015 to PRAC-017 (illegal states, idempotence, root cause), TEST-008 and TEST-009 (behavior through
  public interfaces, proof on the real artifact), JAVA-010 (formatter in the build).
- Changed: CONS-005, CONS-009 and JAVA-007 (`shouldXxx`), PRAC-008, PRAC-010 (a test fake counts as a second
  implementation), ARCH-002, ARCH-004 and PRAC-012 (*Checked by* states what tools really check), ARCH-009 (naming
  rules), CONS-002 (read outputs `<Concept>Summary`), CONS-003 and the consistency intro (order of what to follow:
  conventions, examples, existing code), PRAC-014 (what a capability is).
- New core files: `code-design.md` (CODE-001 to CODE-007: composition over inheritance, flag parameters,
  command-query separation, short functions, magic values, money, exceptions) and `operations.md` (OPER-001 to
  OPER-004: timeouts and retries, bounded memory, caches, structured logs). Optional `llm.md` (LLMS-001 to LLMS-006).
- More new rules: ARCH-011 (versioned HTTP APIs, Problem Details), ARCH-012 (migrations), CONS-016 (commits),
  CONS-017 (pinned and scanned dependencies), PRAC-018 (parameterized queries, least privilege), TEST-010 (coverage
  and static analysis), JAVA-011 to JAVA-015 (Lombok, `var`, `Optional.get`, unmodifiable collections, JaCoCo and
  Sonar), and a *Default libraries* table in `languages/java.md`.
- New: `languages/java-examples.md` (EX-01 to EX-10); templates `DEVIATIONS.md`, `GLOSSARY.md`, `ADR.md`;
  `templates/CLAUDE.md` renamed `CLAUDE.md.template`; README section *Evolving the conventions*.
- `AGENTS.md` template: *How to work* replaced by *Definition of done*; deviations move to `docs/DEVIATIONS.md`;
  *Commands* gives a validation ladder.

## 0.1.0 — 2026-12-13

Initial core: 40 rules (ARCH-001…009, CONS-001…010, PRAC-001…014, TEST-001…007) and Java rules (JAVA-001…009).
