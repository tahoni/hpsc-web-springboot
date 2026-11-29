# HPSC Website Backend Improvement Plan

This document synthesises the goals and constraints stated across this repository's documentation and configuration into
a single set of prioritised improvement opportunities. Unlike [`README.md`](/README.md) and 
[`ARCHITECTURE.md`](/ARCHITECTURE.md), it is not evergreen — it reflects a point-in-time reading of the project and
should be revisited whenever a major gap it names is closed or a new one is identified.

## Table of Contents

- [🎯 Purpose & Scope](#-purpose--scope)
- [⚙️ Goals & Constraints (Synthesised)](#-goals--constraints-synthesised)
- [🔍 Gaps & Improvement Opportunities](#-gaps--improvement-opportunities)
- [🛤️ Roadmap](#-roadmap)
- [☑️ Success Criteria](#-success-criteria)
- [🔗 Related Documentation](#-related-documentation)

---

## 🎯 Purpose & Scope

This plan draws only on what the repository already states about itself — `README.md`, `ARCHITECTURE.md`, `AGENTS.md`,
`CLAUDE.md`, `CONTRIBUTING.md`, `HISTORY.md`'s Future Roadmap sections, `pom.xml`, `application*.properties` and
`.github/workflows` — rather than introducing new goals. Where the documentation and the configuration disagree, or
where a stated goal has no corresponding work item yet, that gap is called out below as an improvement opportunity.

It complements, rather than duplicates, `HISTORY.md`'s per-release "🛤️ Future Roadmap Implications" section: that
section tracks what changed release-to-release, while this document tracks the standing, cross-release gaps
between the project's stated intent and its current state.

Because the "⚙️ Goals & Constraints" table below is synthesised partly from `HISTORY.md`'s Future Roadmap
Implications sections, check whether that table needs a matching update whenever `HISTORY.md` changes — most
concretely, whenever a release is being prepped and `HISTORY.md` gains its new Historical Timeline entry, per
`AGENTS.md`'s Release Checklist.

---

## ⚙️ Goals & Constraints (Synthesised)

| Source                                              | Goal / constraint                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
|-----------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `README.md`, `ARCHITECTURE.md`                      | Rebuild the match/competitor domain's service and controller layer on top of the existing JPA entities and repositories — ✅ delivered in v8.0.0 as `IpscCompetitorService`/`IpscMatchService` and their controllers                                                                                                                                                                                                                                                                                                                                                                                                  |
| `README.md`, `ARCHITECTURE.md`, `CONTRIBUTING.md`   | Build the match/competitor **scoring** and shooter-log service/controller layer over the existing JPA entities, repositories and already-fixed request DTOs — ✅ delivered: `IpscMatchCompetitorService` and its controller in v9.1.0 (extended in v10.0.0), and the shooter log overall service and controller in v16.1.0; shooter log CRUD followed in the same release (Gap #42)                                                                                                                                                                                                                                   |
| `ARCHITECTURE.md` (Layered Architecture)            | Strict unidirectional layering: Controller → Service → Repository → Database; no layer may skip the one below it, and controllers must carry no business logic                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| `ARCHITECTURE.md` (Exception handling), `CLAUDE.md` | All exceptions extend `FatalException`, `NonFatalException` or `ValidationException`, handled centrally by `ControllerAdvice` — never caught and rethrown as generic `RuntimeException`                                                                                                                                                                                                                                                                                                                                                                                                                               |
| `ARCHITECTURE.md` (CI/CD & Quality Gates)           | Security analysis (CodeQL) and Build & Tests (`build.yml`, `./mvnw verify -Pcoverage`) are automatic gates on push/PR to `main`/`develop`; the latter also enforces a 97% JaCoCo line-coverage minimum, tightened to near the real baseline in v8.4.0 (Gap #4 closed; 98.77% line as of v8.9.0), and a matching 97% branch minimum since v8.11.1; Qodana static analysis was removed in v8.2.0 after never once succeeding in CI (see Gap #7), then returned in v8.12.0 as `code_quality.yml`, now passing with a `QODANA_TOKEN` secret (Gap #32); the `Dockerfile` has been built on push/PR since v8.11.1 (Gap #31) |
| `AGENTS.md` (Git Workflow, Release Checklist)       | GitFlow branching (`develop` → `release/vX.Y.Z` → `main`, `hotfix/*` and Dependabot security PRs direct to `main`), strict Semantic Versioning (classified from `[Unreleased]`, validated at release time) and a fixed, ordered release checklist covering `pom.xml`, `HpscWebApplication.java`, `CHANGELOG.md`, `HISTORY.md`, `RELEASE_NOTES.md` and archived per-version docs                                                                                                                                                                                                                                       |
| `AGENTS.md` (Documentation Conventions)             | British English spelling throughout prose and Javadoc; every heading carries a reused or deliberately new emoji; `README.md`/`ARCHITECTURE.md` stay version-agnostic (reverse-synced from release docs, not the other way round)                                                                                                                                                                                                                                                                                                                                                                                      |
| `AGENTS.md` (Test Conventions), `CLAUDE.md`         | Mockito-only controller tests (no Spring context), H2-backed service/repository integration tests, `<ClassName>Test` / `test<Scenario>_when<Condition>_then<Expectation>` naming, AssertJ unavailable (excluded in `pom.xml`)                                                                                                                                                                                                                                                                                                                                                                                         |
| `pom.xml`                                           | Track current Spring Boot / Java releases closely (Java 25, Spring Boot 4.1.2) — this currency itself creates a maintenance constraint, including a standing set of version pins (see Gap #26 and [Gaps](#-gaps--improvement-opportunities))                                                                                                                                                                                                                                                                                                                                                                          |
| `application.properties` (prod/dev/test)            | Flyway is the schema source of truth for MySQL (prod/dev), run at startup since v8.11.0 (Gap #30); the `test` profile bypasses it entirely via Hibernate `create-drop` against H2 — the two schema paths can silently diverge                                                                                                                                                                                                                                                                                                                                                                                         |
| `CONTRIBUTING.md`, `application.properties`         | Five runtime profiles (none, `prod`, `dev`, special-purpose `local`, `test`) with different database engines and DDL strategies must all stay usable without extra setup burden for new contributors (documented as configured since Gap #27); the OpenAPI document and Swagger UI are off by default and on only in `dev` (Gap #53)                                                                                                                                                                                                                                                                                  |

---

## 🔍 Gaps & Improvement Opportunities

Gaps are grouped by completion status — ✅ Completed, 🟡 Partially Completed, ⚪ Open — and numbered sequentially
across the whole document; a number is assigned once and never reused or resequenced, so it stays a gap's stable
identifier even after it moves between sections as its status changes (e.g. Open → Partially Completed → Completed).
Within each section, gaps stay in ascending number order.

Each gap looks for one of four things: a stated-but-unbuilt goal, a doc-vs-doc or doc-vs-code disagreement, a stale
number or a newly met precondition on an existing gap — see the `update-improvement-plan-gaps` skill.

### 🌳 At a Glance

- **✅ Completed (57):**
  - #1 Match/competitor service and controller layer — closed v8.0.0
  - #2 No automatic build/test gate on pull requests — closed v8.3.1
  - #3 Award/Image CSV pipelines never persist — closed v8.3.1 (confirmed deliberate, no persistence planned)
  - #4 Coverage measured but not enforced — closed v8.4.0 (JaCoCo floor raised 51% → 86% → 97%)
  - #5 `jackson-databind` version override is a standing manual constraint — closed v8.1.1
  - #7 Qodana static analysis is configured but never runs in CI — closed v8.2.0 (removed as not applicable)
  - #8 Match bulk CSV import remains removed pending a rebuild — closed v8.3.0
  - #9 `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER` is declared but never applied — closed v8.4.0
  - #10 `HISTORY.md`'s Phase/Milestone entries haven't been extended since v8.4.0 — closed v8.5.1
  - #11 `HISTORY.md`'s forward-looking Future Roadmap lists still name delivered or renamed work — closed v8.6.2
  - #12 Competitor/match "full CRUD" claims have no delete operation behind them — closed v8.8.0
  - #13 Claude Code GitHub Actions workflows are missing from the CI/CD & Quality Gates documentation — closed
    v8.9.0
  - #14 `flyway-migration-versioning.md`'s Current State table hasn't been extended since v8.4.0 — closed v8.9.0
  - #15 `ARCHITECTURE.md`'s Quality Attributes table contradicts its own Persistence Layer section on JPA
    cascade/`mappedBy` — closed v8.9.0
  - #16 `CONTRIBUTING.md`'s Running Tests example names a test method that no longer exists — closed v8.9.0
  - #17 `HISTORY.md`'s Future Roadmap Implications "Recently Completed" log hasn't been extended since v8.4.0 —
    closed v8.9.0
  - #18 Tech-stack docs advertise XML and Apache Commons support the code never uses — closed v8.9.0
  - #19 `ARCHITECTURE.md`'s "Strategy Pattern" rows describe converters that don't exist — closed v8.9.0
  - #20 `AGENTS.md`'s 3-tier service test rule hasn't caught up with `TransactionService` — closed v8.9.0
  - #21 `ARCHITECTURE.md`'s data-flow and repository descriptions predate `TransactionService` and the delete
    work — closed v8.9.0
  - #22 `AGENTS.md` names the club differently from every other source — closed v8.9.0
  - #23 The `Competitor.homeClub` backfill is a stated goal with no gap tracking it — closed v8.9.0 (not
    applicable)
  - #24 Entity and repository test coverage is claimed but doesn't exist — closed v8.9.0
  - #25 Entity-level unit tests are a stated goal with no gap tracking it — closed v8.10.0 (`IpscMatchTest` only)
  - #26 The `tomcat.version` override is an untracked standing manual constraint — closed v16.0.0 (dropped; Spring
    Boot 4.1.2 manages Tomcat `11.0.27`)
  - #27 Database-profile docs promise a setup the properties files don't provide — closed v8.10.0 (docs plus a
    new `prod` profile)
  - #28 `logback-spring.xml` configures a `staging` profile that exists nowhere else — closed v8.10.0 (block
    removed)
  - #29 Dependabot security-update PRs bypass the GitFlow rule that only `develop` and `hotfix/*` reach `main` —
    closed v8.10.1 (handled as hotfixes)
  - #30 Flyway is documented as managing the MySQL schema, but never runs at startup — closed v8.11.0
    (`spring-boot-starter-flyway`)
  - #31 CI never builds the Docker image, so a broken `Dockerfile` surfaces only at deployment — closed v8.11.1
    (`docker.yml`)
  - #32 Static analysis returned to CI in v8.12.0, but the plan still records it as removed — closed v8.12.0
    (`code_quality.yml`)
  - #33 `flyway-migration-versioning.md`'s Current State table stops at `V7_8_0`, sixteen migrations short — closed
    v10.0.0 (rows added; the Release Checklist now checks the table)
  - #34 `ARCHITECTURE.md` still describes the deleted `models/ipsc/scores/request/` DTOs as groundwork — closed
    v10.0.0 (tree and section corrected)
  - #35 `ARCHITECTURE.md`'s bulk CSV import flows still show `Content-Type: text/csv` — closed v11.0.0 (four
    diagrams corrected to `text/plain`)
  - #36 `EntityIpscCompetitorService` and the match competitor result models are built but not wired in — closed
    v12.0.0 (wired into `IpscMatchCompetitorServiceImpl`; the bulk import returns
    `MatchCompetitorBulkResponseHolder` per row)
  - #37 `IpscConstants`' four score-scale constants are declared but never used — closed v12.0.0 (constants removed)
  - #38 Eight utility and enum methods and `SystemConstants.DEFAULT_SCALE` are used only by tests — closed v14.0.0
    (seven methods and `DEFAULT_SCALE` removed with their tests)
  - #39 `ClubIdentifier.code` and `ClubIdentifier.fromCode` are used only by tests — closed v14.0.0 (kept for the club
    lookups by code; the `AGENTS.md` example heading corrected)
  - #40 Renaming every `Division` name left stored divisions with no data migration — closed v14.0.0 (`V11_7_0`
    renames the stored divisions)
  - #41 v15.0.0 reinstated four score-scale constants and `NumberUtil.calculateSum` with no production caller —
    closed in v16.1.0 (three scales, `DEFAULT_SCALE` and `calculateSum` removed with their tests)
  - #6 Match scoring / shooter-log service and controller layer are not yet built — closed in v16.1.0
    (`IpscShooterLogOverallService` and `/ipsc/shooter-log-overall-results` calculate and read a log's overall
    results; creating the logs themselves is Gap #42)
  - #42 Nothing creates a shooter log or links it to matches, so the shooter log overall endpoints have nothing
    to run on — closed in v16.1.0 (`IpscShooterLogService` and `/ipsc/shooter-logs`)
  - #43 Shooter results now count only verified competitors, but imports leave `isVerified` unset and no doc states
    the rule — closed in v16.1.1 (rules and the manual verification step documented)
  - #44 Javadoc and OpenAPI text still describes shooter results for every competitor, including those now
    excluded — closed in v16.1.1 (Javadoc and OpenAPI descriptions corrected, dead filter removed)
  - #45 A shooter log's dates were enforced only when the log was written, so a rescheduled match slipped outside
    them — closed in v16.1.2 (calculation and rescheduling now refuse it)
  - #46 Verifying competitors takes one request each, and a match competitor import gives no sign that a row is left
    out of results — closed in v16.2.0 (`POST /ipsc/competitors/verify` and a message on the import row)
  - #47 Shooter logs can only be created one at a time, unlike the other bulk-imported records — closed in v16.3.0
    (`POST /ipsc/shooter-logs/bulk`)
  - #48 Existing shooter logs can only be changed one at a time, and the competitor import cannot verify one that
    already exists — closed in v16.4.0 (`PUT` and `PATCH /ipsc/shooter-logs/bulk`; the competitor import updates and
    verifies a competitor by club number)
  - #49 A match outside a covering shooter log's dates is reported only when the log is calculated or the match moves
    day — closed in v16.4.0 (`MatchResponse.warnings` on read and on a same-day edit)
  - #50 `flyway-mysql` was pinned a major above `flyway-core` and the Maven plugin, mixing two Flyway majors — closed
    in v16.4.0 (pin dropped; all 38 migrations applied to MySQL 8.4 on Flyway `12.4.0`)
  - #51 The competitor and match bulk imports now save row by row, but `ARCHITECTURE.md` still describes them as
    all-or-nothing — closed in v17.0.0 (sentences and both flow diagrams rewritten)
  - #52 `TransactionService.saveMatches`, `saveMatchCompetitors` and `saveShooterResults` have no production caller —
    closed in v17.0.0 (three methods removed with their tests)
  - #53 The OpenAPI document and Swagger UI are now off by default, but three docs still present them as always
    available — closed in v18.0.0 (`README.md`, `AGENTS.md`, `ARCHITECTURE.md` and `CONTRIBUTING.md` say they are
    served only under `dev`)
  - #54 `ARCHITECTURE.md`'s entity table omits `ShooterLogOverall.matches`, and its relationship sentence is untrue
    for both many-to-many links — closed in v18.0.0 (entity table, relationship sentence and the service and
    response descriptions updated)
  - #55 The test clean-up left `AGENTS.md`'s 3-tier service rule and `ARCHITECTURE.md`'s test tree describing tests
    that no longer exist — closed in v18.0.0 (rule reworded, `exceptions/` removed from the test tree)
  - #56 `MatchResult` and its `/ipsc/match-results` endpoints are built, but `ARCHITECTURE.md`, `README.md` and the
    Flyway migration table don't mention them — closed in v18.1.0 (controller, service, entity, response models and
    migration documented)
  - #57 `ARCHITECTURE.md` and `README.md` still say shooter results and overall results are ranked per competitor
    category, which the ranking no longer does — closed in v18.2.0 (System Overview rows and feature bullet reworded)
  - #58 `ARCHITECTURE.md` still says shooter log overall results are calculated from shooter results — closed in
    v18.3.0 (System Overview row reworded)
- **🟡 Partially Completed (0):**
  - *No gaps are currently partially completed.*
- **⚪ Open (0):**
  - *No gaps are currently open.*

### ✅ Completed

#### 1. Match/competitor service and controller layer is the single largest stated gap — ✅ Closed in v8.0.0

**Evidence:** `README.md`, `ARCHITECTURE.md` and `CLAUDE.md` all independently flag that `IpscController` is an empty
stub, that `repositories/` currently has no service-layer caller and that the service/model/entity-service layers
described in earlier project versions were removed pending a rebuild.

**Why it matters:** Every other goal in this document (layering discipline, test conventions, exception handling) exists
to be applied to real code — right now the domain with the most entities (8 JPA entities, 6 converters) has no API
surface exercising it at all.

**Proposed improvement:** Treat this as the primary roadmap item, phased to match the existing `AwardService`/
`ImageService` pattern:

1. Introduce entity-level services (one per aggregate root — `Club`, `Competitor`, `IpscMatch`) following the existing
   interface + `impl/` split.
2. Add `IpscController` endpoints incrementally, each backed by `@SpringBootTest` integration tests per
   `scaffold-integration-tests` conventions.
3. Only then layer in cross-entity orchestration (match import, bulk competitor operations) — avoid rebuilding the
   removed `TransformationService`/`DomainService` abstraction until a concrete need reappears; the earlier version's
   complexity is exactly what was removed.

**Outcome:** Delivered in v8.0.0 as `IpscCompetitorService`/`IpscMatchService` (interface + `impl/` split) with full
CRUD controllers superseding the empty `IpscController` stub, each backed by Mockito controller tests and
`@SpringBootTest` integration tests. Club resolution stayed inline (`resolveHomeClub`/`resolveClub` against
`ClubRepository`) rather than via a dedicated `ClubService` — a simpler equivalent, not a gap. Cross-entity
orchestration was deliberately held off per step 3 above, until v8.1.0's competitor bulk CSV import reused the
existing single-`createCompetitor` logic per row instead of introducing new orchestration. See
[`improvement-plan-tasks.md`](improvement-plan-tasks.md#-completed) for the full checklist.

#### 2. No automatic build/test gate on pull requests — ✅ Closed in v8.3.1

**Evidence:** `ARCHITECTURE.md`'s own CI/CD & Quality Gates table states the `Build & Tests` gate runs "locally / by
reviewers before merge" — `.github/workflows` contains only `codeql.yml` and, as of Gap #7, `qodana.yml`; neither
runs `./mvnw test`. `AGENTS.md`'s Merging rules require "all tests pass" before a `release/*` branch merges, but
nothing enforces that automatically.

**Why it matters:** A GitFlow model with `feature/*` → `develop` and `release/*` → `develop` → `main` promotion depends
on tests being genuinely green at each merge; today that depends entirely on reviewer discipline.

**Proposed improvement:** Add a `build.yml` (or extend `codeql.yml`'s trigger set) that runs `./mvnw verify -Pcoverage`
on push/PR to `develop` and `main`, mirroring CodeQL's existing trigger branches. This closes a gap the project's own
architecture document already names.

**Outcome:** Delivered as `.github/workflows/build.yml`, triggered on push/PR to `main`/`develop`, mirroring
`codeql.yml`'s trigger branches exactly as proposed. It sets up JDK 25 via `actions/setup-java` (Maven-cached), then
runs `sh ./mvnw --batch-mode verify -Pcoverage` — `sh` rather than a direct `./mvnw` invocation, since `mvnw` isn't
tracked with the execute bit in git and would otherwise fail with "Permission denied" on the Ubuntu runner — and
uploads the JaCoCo HTML/XML report as a build artefact. `ARCHITECTURE.md`/`CONTRIBUTING.md`'s CI/CD & Quality Gates
tables updated to match, dropping the stale "locally / by reviewers"/"All PRs" language. The `-Pcoverage` run also now
enforces Gap #4's coverage-check rule, closing that gap's CI-wiring half in the same workflow. Delivered on a
`feature/ci-build-test-gate` branch off `develop`, not a `release/*` branch; this release-prep pass fills in the
closing version, v8.3.1.

#### 3. Award/Image CSV pipelines never persist — ✅ Closed in v8.3.1

**Evidence:** `ARCHITECTURE.md`'s data-flow diagram for the only implemented pipeline notes `AwardService.createAwards()`/
`ImageService.createImages()` "parses CSV via Jackson CsvMapper, maps to response records — **no persistence**".

**Why it matters:** `README.md` describes the platform as managing "IPSC match data, competitor tracking, club
operations, awards" — but the only working endpoints today are stateless transforms. It's unclear from the documentation
whether this is a deliberate interim design (a preview/validation step ahead of a future persistence layer) or an
oversight.

**Proposed improvement:** Not a code change by itself — clarify intent first. If CSV processing is meant to stay
stateless (e.g. a client-side preview step before a separate import), say so explicitly in `README.md`/
`ARCHITECTURE.md`. If persistence is intended, scope it as its own roadmap item once repository wiring exists (see #1).

**Progress:** With #1 closed, v8.1.0 delivered `IpscCompetitorController.createCompetitors` — a deliberately scoped,
persisting CSV import for the competitor domain — and `ARCHITECTURE.md` now contrasts it directly against the
Award/Image flow ("without persisting anything") in an adjacent data-flow section. That narrows the ambiguity for
readers, but the underlying question for `AwardService`/`ImageService` themselves — deliberate design or oversight —
is still unresolved and not yet stated explicitly in `README.md`/`ARCHITECTURE.md`.

**Outcome:** Confirmed as deliberate: `AwardService`/`ImageService` CSV processing is intentionally stateless, not
an unfinished persistence layer. `README.md`'s Award Ceremonies/Image Gallery bullets and `ARCHITECTURE.md`'s
Service Layer table/Award-Image CSV Processing Flow section now state this explicitly, resolving the ambiguity this
gap's Proposed improvement asked to clarify. No persistence is planned for these two pipelines.

#### 4. Coverage is measured but not enforced — ✅ Closed in v8.4.0

**Evidence:** `HISTORY.md` tracks line/branch coverage percentages release over release (97.3%/98.1% as of v7.2.0) via
the JaCoCo `coverage` Maven profile, but nothing fails a build when coverage regresses. That v7.2.0 figure was never
updated for v8.0.0 or v8.1.0, despite the suite growing from 492 to 746 tests — and running `./mvnw verify -Pcoverage`
against the current tree shows the real figure has since dropped to **92.9% line / 93.4% branch**; not merely gone
stale in the document but actively regressed from what `HISTORY.md` still states.

**Why it matters:** Manually re-reading a percentage in `HISTORY.md` each release is exactly the kind of drift the
project's own documentation conventions try to avoid elsewhere (e.g. the evergreen-documentation rule against
version-coupled narrative in `README.md`).

**Proposed improvement:** Add a JaCoCo coverage-check rule (e.g. `<rule>` with a line/branch minimum near the current
baseline) to the `coverage` profile, and wire it into the CI gate proposed in #2, so a regression fails the build rather
than only showing up in the next `HISTORY.md` entry.

**Progress:** The regression identified above is fixed — targeted tests for the exception hierarchy (previously 20%
covered, a real regression from a since-deleted test suite), the `models/ipsc/shared` scoring groundwork classes
(previously 0%) and every untested `patchCompetitor`/`patchMatch` field success-path brought the suite from
92.9%/93.4% to **98.34%/98.84%** (line/branch), 746 → 775 tests. The remaining ~1.6% is deliberately left uncovered:
three structurally-unreachable `IOException` catch blocks in the CSV `read*()` methods (`AwardServiceImpl`,
`ImageServiceImpl`, `IpscCompetitorServiceImpl` — reachable only by a real I/O failure, not a malformed `String`),
`ImageResponse.setMimeType`'s null-fallback branch (dead code — `mimeType` is field-initialised to `""` and can
never be null when checked), the still-unused `IpscConstants` class (no test-a-constants-class convention exists in
this codebase), and `HpscWebApplication.main()` (excluded as impractical/low-value — testing it would start a real
embedded server). `HISTORY.md`'s coverage figure still needs refreshing to this new baseline once #2's CI gate lands.

**Further progress:** A `check` execution was added to the `coverage` profile's `jacoco-maven-plugin` (`BUNDLE`-level,
`LINE`/`COVEREDRATIO` minimum `0.51`), wired into #2's new `build.yml` gate — a regression now fails the build rather
than only surfacing in the next `HISTORY.md` entry, closing the CI-enforcement half of this gap's proposed
improvement. The chosen 51% floor is deliberately a low regression backstop, not "near the current baseline"
(~98%) as originally proposed here; tightening it closer to the real baseline is left as a deliberate follow-up
once the gate has run cleanly for a few releases, rather than risking a strict threshold blocking merges on day
one. Not marked fully closed for that reason. This lands in v8.3.1; `HISTORY.md`'s coverage figure refresh for the
current baseline (measured at 98.16%/98.94% line/branch as of this release-prep pass, 836 tests) is tracked as
this release's own task in `improvement-plan-tasks.md` rather than assumed done here.

**Tightened again (same branch, before v8.3.1 ships):** The `LINE`/`COVEREDRATIO` minimum was raised a second time,
from `0.51` to `0.86` (86%), directly in `pom.xml` — sooner than the "once the gate has run cleanly for a few
releases" plan stated just above, so worth confirming that acceleration is deliberate rather than reverting it here.
Still not marked fully closed: 86% is meaningfully closer to the real baseline than 51% was, but still short of
"near" the 98.16%/98.94% figure, and this new threshold hasn't yet run in CI to confirm it holds cleanly.

**Outcome:** The 86% floor was confirmed holding cleanly in CI (`build.yml` succeeded on both the `develop` push and
the `main` promotion that shipped v8.3.1). With that confirmed, the `LINE`/`COVEREDRATIO` minimum was tightened a
third time, from `0.86` to `0.97` (97%) directly in `pom.xml` — deliberately just under the real baseline
(98.16%/98.94% line/branch, 836 tests as of that pass, confirmed unchanged by a fresh local
`./mvnw verify -Pcoverage` run) rather than pinned exactly to it, leaving a small margin so ordinary line-count
fluctuation doesn't trip the gate while still being genuinely "near" the baseline this gap's Proposed improvement
asked for. Verified locally that `./mvnw verify -Pcoverage` passes cleanly at the new threshold before landing it.
The suite continued to grow afterwards, within the same v8.4.0 branch (further `resolveClub`/`FatalException`
coverage and Javadoc/member-ordering passes); a final `./mvnw verify -Pcoverage` re-run at this release's prep time
measured 98.44%/98.98% line/branch, 868 tests — still comfortably above the 97% floor. The `BRANCH` counter is
still not separately enforced — only `LINE`, as established when this gate was first added
in v8.3.1 — which remains a deliberate, documented deviation from the original "line/branch minimum" wording rather
than an oversight.

**Follow-up (v8.11.1):** That deviation is gone. The `check` execution now carries a second limit, a 97% `BRANCH`
`COVEREDRATIO` minimum beside the `LINE` one, so the gate finally matches the "line/branch minimum" this gap's
Proposed improvement asked for; branch coverage stood at 99.09% when it landed.

#### 5. `jackson-databind` version override is a standing manual constraint — ✅ Closed in v8.1.1

**Evidence:** `pom.xml` explicitly pins `jackson-databind` to `2.21.5` with the comment: "Spring Boot 4.1.0 still
manages jackson-databind (2.x) one patch behind its fix version; override it explicitly until a Spring Boot release
picks up 2.21.5 by default."

**Why it matters:** This is a manually tracked, easy-to-forget override — nothing flags when the upstream Spring Boot
BOM catches up and the override becomes redundant (the same category of clean-up the v7.2.0 release already did for
`spring-framework.version`/`tomcat.version`/`commons.lang3.version`).

**Proposed improvement:** No code change needed now — only note it as a recurring release-checklist check: each release,
confirm whether the parent's managed `jackson-databind` version has caught up, and drop the override in the same pass
the version bump happens.

**Outcome:** Bumping the `spring-boot-starter-parent` to `4.1.1` picked up `jackson-databind` `2.21.5` by default, so
the manual override was dropped from `pom.xml`'s `dependencyManagement` in the same pass, exactly as this gap
proposed. A second manual override added later for `log4j-api` (CVE-2026-49844) was resolved by the parent bump the
same way and dropped alongside it. The recurring check itself then caught a third instance during v8.1.1's own
release prep: the `jackson-bom.version` property (pinned `3.1.5`) matched Boot 4.1.1's own managed default exactly
(confirmed via the parent POM directly, not just an echoed property), so it was redundant too and has been dropped.
This category of clean-up recurs — re-check remaining manual overrides at each future release per the Release
Checklist (this gap's Ongoing counterpart, #5's own recurring check, stays in force even though the specific
overrides it named are gone).

#### 7. Qodana static analysis is configured but never runs in CI — ✅ Closed as not applicable in v8.2.0

**Evidence:** `ARCHITECTURE.md`'s CI/CD & Quality Gates table states the `Static Analysis` (Qodana JVM) gate is "Run
locally / via IDE against `qodana.yaml` — no CI workflow wired up yet" — still true of `ARCHITECTURE.md` itself as
written, though see Progress below. `qodana.yaml` is fully configured (profile `qodana.starter`, `projectJDK: "25"`,
linter `jetbrains/qodana-jvm:2026.2`); at the time this gap was written, `.github/workflows/` contained only
`codeql.yml`, with no Qodana Scan action.

**Why it matters:** Distinct from Gap #2 (which is about the `./mvnw test`/build gate, not static analysis) — a
second, separately named quality gate the architecture document itself already flags as configured but not
automated, sitting unused since the config was written.

**Proposed improvement:** Add a `qodana.yml` workflow (JetBrains' `qodana-action`) triggered on push/PR to `develop`
and `main`, mirroring `codeql.yml`'s (and the proposed `build.yml`'s) trigger branches. Once live, update
`ARCHITECTURE.md`'s CI/CD & Quality Gates table to drop the "no CI workflow wired up yet" caveat on the `Static
Analysis` row — the same closing move Gap #2 proposes for `Build & Tests`.

**Progress:** `.github/workflows/qodana.yml` now exists, running `JetBrains/qodana-action` against the existing
`qodana.yaml` config on push/PR to `develop`/`main`, mirroring `codeql.yml`'s trigger branches exactly as proposed.
Not yet closed: `ARCHITECTURE.md`'s CI/CD & Quality Gates table still states "no CI workflow wired up yet" on the
`Static Analysis` row — that update is deliberately deferred until a real run is confirmed green, per this gap's own
"once live" wording. This is now confirmed further off than "merely unverified": every run since the workflow was
added (`gh run list --workflow=qodana.yml`, five most recent runs on `develop`/`main` as of this check) has failed
with the same two errors — `qodana scan failed with exit code 1` because release-line Qodana linters since 2023.2
require a `QODANA_TOKEN` (no such secret is configured in this repository), and a second, independent failure in the
same job, `Input required and not supplied: sarif_file`, because the `github/codeql-action/upload-sarif@v4` step
still runs even when the scan step produced no SARIF file to upload. Both need fixing — provisioning a
`QODANA_TOKEN` repository secret (or switching to a Community linter that doesn't require one) and conditioning the
SARIF upload step on the scan step's success — before this gap can close.

**Outcome:** Rather than fix the two issues Progress identified, `.github/workflows/qodana.yml` and `qodana.yaml`
were removed entirely in v8.2.0, along with every other reference to Qodana across `ARCHITECTURE.md`,
`CONTRIBUTING.md` and `AGENTS.md`'s CI/CD documentation. The gate had never once succeeded since it was added, so
there was no working baseline to preserve, and re-enabling it would still require provisioning a `QODANA_TOKEN`
secret this project doesn't currently have. This closes the gap as not applicable rather than as delivered — if
static analysis in CI is wanted again in the future, it should be scoped as a new gap rather than reopening this one.

#### 8. Match bulk CSV import remains removed pending a rebuild — ✅ Closed in v8.3.0

**Evidence:** `ARCHITECTURE.md`'s Feature Support and Service Layer tables described only competitor CRUD as having
"bulk CSV import", listing match CRUD without it; its Service Layer note stated explicitly, "the wider match domain's
bulk-import and entity-initialisation service layer remains removed pending a rebuild — competitor CRUD now also
supports bulk CSV import"; and its Data Flow section for the match/competitor bulk-import and CRUD flows "described
in earlier versions of this document" stated they "have been removed pending a rebuild", with the competitor bulk CSV
import flow "a new, unrelated implementation, not a restoration of that removed flow" — leaving the match domain's
equivalent undelivered and unmentioned as anything but historical.

**Why it matters:** The same shape of the gap that closed Gap #1 and is tracked as still-open for scoring/shooter-logs in
Gap #6 — a capability the project's own architecture documentation named as deliberately deferred, for the second of
the two domains (`IpscCompetitorController`/`IpscMatchController`) that share an otherwise-identical CRUD shape. Left
unclosed, the asymmetry between "competitor bulk import exists, match bulk import doesn't" has no roadmap entry
explaining whether it's intentional or simply not yet scheduled.

**Proposed improvement:** Apply the same mirrored pattern Gap #1's Outcome already used for the competitor domain:
introduce a `MatchRequestForCSV`/`MatchResponseHolder` pair alongside the existing `CompetitorRequestForCSV`/
`CompetitorBulkResponseHolder`, and an `IpscMatchController.createMatches`/`IpscMatchService.createMatches` pair that
persists each CSV row via the existing single-`createMatch` validation/club/firearm-type/category-resolution logic —
no new cross-entity orchestration, per the discipline Gap #1 established.

**Outcome:** Delivered in v8.3.0. `MatchRequestForCSV` (`models/ipsc/match/request/`) mirrors
`CompetitorRequestForCSV`'s `UpperCamelCase` CSV/JSON `@JsonCreator` pattern, with its stages represented as a single
semicolon-separated `<stageNumber>:<stageName>` cell rather than a nested list (CSV has no native nested-row
representation). `MatchResponseHolder` mirrors `CompetitorBulkResponseHolder`. `IpscMatchController.createMatches`
(`POST /ipsc/matches/bulk`, consumes `text/csv`) and `IpscMatchService`/`IpscMatchServiceImpl.createMatches` mirror
`IpscCompetitorController`/`IpscCompetitorServiceImpl`'s `createCompetitors` shape exactly: a `readMatches` CSV-parsing
helper, a `toRequest` row-to-`MatchRequest` mapper, and (new relative to the competitor flow, since matches have no
CSV-native nested-stage representation) a `parseStages` helper splitting the delimited `Stages` cell into
`MatchStageRequest`s. `ARCHITECTURE.md`'s stale "match bulk-import remains removed pending a rebuild" language and its
competitor-only endpoint/service/data-flow documentation are updated in the same release to reflect this.

#### 9. `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER` is declared but never applied — ✅ Closed in v8.4.0

**Evidence:** `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER = ClubIdentifier.ALL` exists (added alongside
`HOME_CLUB_IDENTIFIER` this branch) but is referenced nowhere else in `src/` — grepping the whole tree for
`DEFAULT_MATCH_CLUB_IDENTIFIER` finds only its own declaration. `ClubIdentifier.ALL`'s own Javadoc states it "is
used in the Match domain to indicate that a match is hosted jointly by the three real clubs (`SOSC`, `HPSC` and
`PMPSC`), rather than by a single one of them" — a real, seeded club (`V7_3_0__seed_club_data.sql` inserts
`"Eufees Clubs"` / `ALL`). `IpscMatch.club` and the `ipsc_match.club_id` schema column are both nullable
(`V7_0_0__create_schema.sql`, no `nullable = false` on `IpscMatch`'s `@JoinColumn`), yet
`IpscMatchServiceImpl.validateForCreate` unconditionally rejects a missing club — `if ((request.getClub() == null)
|| request.getClub().isBlank()) { throw new ValidationException("Club is required."); }` — so there is no code
path where a match's club could ever actually default to `ClubIdentifier.ALL`, or be left unset at all.

**Why it matters:** The nullable schema column and the new constant both signal an intended "default to `ALL` when
unspecified" behaviour for joint-club matches, but nothing wires them together yet. A caller who wants to record a
joint-club match today has no shorthand for it — they'd have to already know to pass the literal seeded club name
`"Eufees Clubs"` — so the constant currently only documents an intention rather than doing anything.

**Proposed improvement:** Either (a) wire it in: when `club` is omitted on `createMatch`, resolve it via
`clubRepository.findByIdentifier(IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER)` instead of throwing, mirroring how
`IpscCompetitorServiceImpl.resolveHomeClub`/`resolveClubNumber` already treat an absent optional field as "apply
the domain default" rather than an error; or (b) if joint-club matches are meant to always be created by explicitly
naming `"Eufees Clubs"`, remove the unused constant rather than leaving inert groundwork in `IpscConstants`.

**Outcome:** Delivered option (a). `IpscMatchServiceImpl.validateForCreate` no longer rejects a missing/blank
`club`; `resolveClub` now resolves it via `clubRepository.findByIdentifier(IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER)`
instead, mirroring `IpscCompetitorServiceImpl.resolveHomeClub`/`resolveClubNumber`'s "apply the domain default"
pattern, and throwing `NonFatalException` if even the default club is missing. `MatchRequest`/`MatchRequestForCSV`'s
`club` field Javadoc now documents the default explicitly.

#### 10. `HISTORY.md`'s Phase/Milestone entries haven't been extended since v8.4.0 — ✅ Closed in v8.5.1

**Evidence:** `HISTORY.md`'s "📅 Historical Timeline" section has an entry for every shipped release through v8.5.0
(the current version), but its "📖 Evolution Overview" (`### Phase N: ...`) and "🎯 Major Milestones"
(`### Milestone N: ...`) sections both stop at "Phase 25"/"Milestone 25: Club Domain Defaults, Optional Club
Numbers & Documentation Convention Hardening (v8.4.0)" — no Phase 26/27/28 or Milestone 26/27/28 exists for
v8.4.1 ("Documentation Cross-Reference Consolidation & Icon Registry Sync"), v8.4.2 ("Root Document Title
Standardisation & Source-of-Truth Clarification") or v8.5.0 ("Match Start/End Time Tracking"), even though each of
those three has its own Historical Timeline entry.

**Why it matters:** `AGENTS.md`'s Release Checklist step 6 states, unconditionally, "Add a Historical Timeline
entry, a Phase and a Milestone for the new version" — distinct from the following sentence's *conditional*
"if the release is significant enough" language, which applies only to threading the release through
Architectural Evolution, Feature Timeline, Key Learnings, Future Roadmap Implications and the Conclusion/footer.
Three consecutive releases skipped the mandatory Phase/Milestone step, including v8.5.0, which shipped a real
schema/API/service change (`IpscMatch.startTime`/`endTime`) comparable in scope to v8.4.0's, which did get a
Milestone. A reader following the Evolution Overview/Major Milestones narrative sees it jump straight from v8.4.0
to nothing, understating three releases' worth of actual change.

**Proposed improvement:** Add Phase 26/27/28 (Evolution Overview) and matching Milestone 26/27/28 (Major
Milestones) entries for v8.4.1, v8.4.2 and v8.5.0, at the same narrative depth and style as the existing entries,
summarising each release's already-written Historical Timeline content rather than researching it from scratch.
Then re-check whether this release (currently `release/v8.5.1`) needs its own Phase/Milestone once its scope is
final, per the Release Checklist's standing step 6.

**Outcome:** Delivered exactly as proposed. `HISTORY.md`'s "📖 Evolution Overview" gained "Phase 26: Documentation
Cross-Reference Consolidation & Icon Registry Sync (v8.4.1)", "Phase 27: Root Document Title Standardisation &
Source-of-Truth Clarification (v8.4.2)" and "Phase 28: Match Start/End Time Tracking (v8.5.0)"; "🎯 Major
Milestones" gained the matching Milestone 26/27/28 entries — all four summarising each release's already-written
Historical Timeline content, at the same narrative depth as the surrounding entries. This release
(`release/v8.5.1`) went on to need its own Phase/Milestone too: "Phase 29"/"Milestone 29" (HISTORY.md Phase/
Milestone Backfill & Release Re-Scoping to a Patch Version) landed during this release's own prep pass, closing the
Proposed improvement's second step. `HISTORY.md`'s "📖 Evolution Overview", "🎯 Major Milestones",
"🏛️ Architectural Evolution" and "🗺️ Future Roadmap Implications" sections were then reordered from
most-recent-first to ascending (oldest-first), matching "✨ Feature Timeline"/"💡 Project Philosophy Evolution"'s
existing convention — only "📅 Historical Timeline" keeps its most-recent-first order.

#### 11. `HISTORY.md`'s forward-looking Future Roadmap lists still name delivered or renamed work — ✅ Closed in v8.6.2

**Evidence:** `HISTORY.md`'s "🗺️ Future Roadmap Implications" section ends with three forward-looking lists —
"Short-term (Minor Releases)", "Medium-term (v7.x+)" and "Long-term (Future Major Versions)" — whose content was
last substantively updated in v8.0.0 (commit `fe72b9c` added the "`homeClub` now wired via `IpscCompetitorService`"
note); the "Medium-term (v7.x+)" heading and the club-seeding bullet date back to v7.0.0 (commit `a862701`). Three
of their claims no longer match the code:

- "Seed `Club.identifier` (HPSC, SOSC, PMPSC) and backfill `Competitor.homeClub`" is still listed as outstanding,
  yet `V7_3_0__seed_club_data.sql` (commit `a225eab`, shipped in v8.4.0) already seeds the `club` table with every
  named `ClubIdentifier` — `SOSC`, `HPSC`, `PMPSC`, `VISITOR` and `ALL` — and `HISTORY.md`'s own v8.4.0 Historical
  Timeline entry and "Recently Completed (v8.4.0)" list record that migration as delivered.
- "Wire service/controller/import support for `clubRanking`, `isVisitor`, `ShooterLog` and `ShooterLogEntry`" names
  `ShooterLogEntry`, which was renamed to `ShooterLogCompetitor` in v7.1.0 — no `ShooterLogEntry` class exists
  anywhere under `src/` (`domain/` holds `ShooterLog.java`/`ShooterLogCompetitor.java`), and the same file's own
  v7.1.0 entries record the rename.
- The "Medium-term (v7.x+)" heading still targets a major version the project has already moved past (current:
  v8.6.x), and its "Bulk match processing capabilities" bullet overlaps v8.3.0's delivered
  `IpscMatchController.createMatches` bulk CSV import (Gap #8), without saying whether something beyond it is meant.

**Why it matters:** This plan's own "🎯 Purpose & Scope" names `HISTORY.md`'s Future Roadmap sections as one of the
sources its "⚙️ Goals & Constraints" table is synthesised from, so stale items there can resurface as phantom goals
in any future re-synthesis. A reader of `HISTORY.md` also sees already-shipped work (club seeding) presented as still
outstanding, next to an entity name that no longer exists — the same kind of doc-vs-code drift Gap #10 closed for
the Phase/Milestone sections.

**Proposed improvement:** Refresh the three lists against what has actually shipped: drop (or mark delivered) the
club-seeding bullet — keeping the `Competitor.homeClub` backfill half only if it is still genuinely wanted — rename
`ShooterLogEntry` to `ShooterLogCompetitor`, relabel "Medium-term (v7.x+)" for the current major version, and
either drop "Bulk match processing capabilities" as delivered by Gap #8 or reword it to name what is still missing.
Items that overlap Gap #6 (the `ShooterLog` calculation service and scores-request wiring) can stay, since that gap
is still open. No code change is needed — this is a `HISTORY.md`-only pass, best done during a release-prep pass per
`AGENTS.md`'s Release Checklist.

**Outcome:** Delivered as proposed, in `HISTORY.md` only. The club-seeding bullet was reduced to its still-outstanding
half — "Backfill `Competitor.homeClub` for existing competitors", now noting that the `club` table itself was
already seeded in v8.4.0 via `V7_3_0__seed_club_data.sql` — since no migration or service backfills `homeClub` for
pre-existing competitors yet. `ShooterLogEntry` was renamed to `ShooterLogCompetitor` in the Short-term wiring
bullet, "Medium-term (v7.x+)" was relabelled "Medium-term (Later v8.x Releases)", and "Bulk match processing
capabilities" was dropped as delivered by Gap #8's v8.3.0 bulk CSV import. The items overlapping Gap #6 (the
`ShooterLogService` calculation service and scores-request wiring) were left in place, since that gap is still open.

#### 12. Competitor/match "full CRUD" claims have no delete operation behind them — ✅ Closed in v8.8.0

**Evidence:** `README.md` (lines 30–31 and 68) and `ARCHITECTURE.md` (the Feature Support table's "IPSC
Competitors & Matches" row, plus the Controllers and Services tables) describe `IpscCompetitorController`/
`IpscMatchController` and their services as "Full CRUD" / "CRUD" for competitors and matches (with stages), and
`documentation/recommendations/standard-rest-conventions.md`'s "🔍 Current State in This Codebase" calls
`IpscMatchController` "this codebase's clearest example of the full pattern". Yet neither controller declares a
`@DeleteMapping` handler, and neither `IpscCompetitorService` nor `IpscMatchService` declares a `delete*` method —
grepping `controllers/` and `services/` for `DeleteMapping`/`delete` finds nothing. The only deletion anywhere is
`IpscMatchServiceImpl.replaceStages` removing a match's existing stages as part of a `PUT`/`PATCH`. The same
recommendations section also lists only `createMatch`/`updateMatch`/`patchMatch`/`getMatch`, leaving out the
existing `getAllMatches` collection endpoint and not mentioning `IpscCompetitorController`, which (as of
`getAllCompetitors`) now follows the same pattern.

**Why it matters:** A client reading `README.md` or `ARCHITECTURE.md` expects to be able to remove a competitor
or match created by mistake, for example, a bad bulk CSV import row, and there is no API path to do so short of
editing the database directly. The REST conventions document is meant to be the worked
example for new controllers, so an incomplete "full pattern" there spreads to whatever controller is built next
(Gap #6's scoring/shooter-log layer).

**Proposed improvement:** Either (a) add `deleteCompetitor`/`deleteMatch` (`DELETE /{competitorId}`,
`DELETE /{matchId}`) through the service layer, deciding up front how deletion interacts with dependent rows
(`MatchCompetitor` and `ShooterLog` referencing a competitor; `IpscMatchStage`, `MatchCompetitor` and
`ShooterLogCompetitor` referencing a match), rejecting or cascading explicitly rather than surfacing a raw
foreign-key violation; or (b) if records are intentionally never deleted through the API, reword the "CRUD"
claims in `README.md`/`ARCHITECTURE.md` to "create, read and update" and say so. Either way, refresh
`standard-rest-conventions.md`'s current-state examples to name `getAllMatches`/`getAllCompetitors` and
`IpscCompetitorController`.

**Outcome:** Delivered option (a). `IpscCompetitorService.deleteCompetitor`/`IpscMatchService.deleteMatch` back new
`DELETE /ipsc/competitors/{competitorId}` and `DELETE /ipsc/matches/{matchId}` endpoints
(`IpscCompetitorController.deleteCompetitor`/`IpscMatchController.deleteMatch`), each returning `204 No Content`.
Dependent rows are handled by rejecting, not cascading: a competitor still referenced by `MatchCompetitor` or
`ShooterLog` rows, or a match still referenced by `MatchCompetitor`, `MatchStageCompetitor` or
`ShooterLogCompetitor` rows, is refused with a `ValidationException` (`400`) via new `existsBy…` repository
queries, so scoring history is never silently destroyed. What a record owns goes with it — a competitor's
`competitor_email` rows through its `@ElementCollection`, a match's `IpscMatchStage` rows removed as managed
entities before the match itself. Covered at all three test tiers, including H2-backed integration tests for the
reject and delete paths. The "CRUD" wording in `README.md`/`ARCHITECTURE.md` is therefore now accurate and was
left as is; `ARCHITECTURE.md` gained a note on the reject-not-cascade rule, and
`standard-rest-conventions.md`'s current-state examples now cover both controllers' full `getAll`/`get`/`create`/
`update`/`patch`/`delete` sets.

#### 13. Claude Code GitHub Actions workflows are missing from the CI/CD & Quality Gates documentation — ✅ Closed in v8.9.0

**Evidence:** `.github/workflows/` holds four workflows — `build.yml`, `codeql.yml`, `claude.yml` and
`claude-code-review.yml` — but `ARCHITECTURE.md`'s "🔬 CI/CD & Quality Gates" table lists only CodeQL (Security
Analysis) and `build.yml` (Build & Tests, plus the JaCoCo check it enforces), and `CONTRIBUTING.md`'s own CI/CD
section summarises that table's scope as "CodeQL security analysis, Maven build and tests, JaCoCo coverage".
`claude-code-review.yml` (added in commit `33de202`) runs `anthropics/claude-code-action` on every pull request
(`opened`, `synchronize`, `ready_for_review`, `reopened`), and `claude.yml` (commit `e62888b`) responds to `@claude`
mentions in issues, PR comments and reviews; both authenticate with a `CLAUDE_CODE_OAUTH_TOKEN` repository secret.
Unlike the Qodana gate Gap #7 removed, both are live — `gh run list --workflow=claude-code-review.yml` shows every
recent release PR's review run succeeding. `ARCHITECTURE.md`'s Project Structure tree still describes
`.github/workflows/` as "GitHub Actions — CI/CD, CodeQL".

**Why it matters:** A contributor reading `ARCHITECTURE.md`/`CONTRIBUTING.md` doesn't learn that every pull request
gets an automated AI review, that `@claude` can be invoked on issues and PRs or that both depend on a repository
secret that must stay provisioned — the same kind of doc-vs-code drift Gap #2 and Gap #7 closed for the build and
static-analysis gates. The review workflow's commented-out `paths:` filter also still names TypeScript/JavaScript
globs from its template, a hint it was added as-is rather than tailored to this Java project.

**Proposed improvement:** Add the two workflows to `ARCHITECTURE.md`'s CI/CD & Quality Gates table — e.g. an
"Automated Code Review" row for `claude-code-review.yml` (every PR, advisory rather than merge-blocking) and an
"AI Assistant" row for `claude.yml` (on `@claude` mention) — noting the `CLAUDE_CODE_OAUTH_TOKEN` secret they rely
on, and widen the Project Structure tree's `.github/workflows/` comment generically (e.g. "GitHub Actions — CI/CD,
security analysis and automated review"). `CONTRIBUTING.md`'s summary line then only needs its parenthetical scope
list extended to match. Optionally drop or tailor the review workflow's leftover template `paths:` comment.

**Outcome:** Delivered as proposed. `ARCHITECTURE.md`'s CI/CD & Quality Gates table gained an "Automated Code
Review" row for `claude-code-review.yml` (every PR, advisory only) and an "AI Assistant" row for `claude.yml` (on an
`@claude` mention), with a note beneath it on the `CLAUDE_CODE_OAUTH_TOKEN` secret both depend on; its Project
Structure tree now describes `.github/workflows/` as "CI/CD, security analysis and automated review".
`CONTRIBUTING.md`'s summary line and `AGENTS.md`'s pointer to the table were extended to match. The review
workflow's leftover TypeScript/JavaScript `paths:` template comment was tailored to Java globs rather than dropped,
keeping the opt-in filter available. Shipped in v8.9.0.

#### 14. `flyway-migration-versioning.md`'s Current State table hasn't been extended since v8.4.0 — ✅ Closed in v8.9.0

**Evidence:** `documentation/recommendations/flyway-migration-versioning.md`'s "🔍 Current State in This Codebase"
table lists only `V7_0_0__create_schema.sql` through `V7_3_0__seed_club_data.sql`. `src/main/resources/db/migration/`
now holds five more: `V7_4_0__make_club_number_nullable.sql` (shipped v8.4.0),
`V7_5_0__add_ipsc_match_start_end_time.sql` (v8.5.0), `V7_6_0__add_ipsc_match_url.sql` and
`V7_7_0__change_ipsc_match_start_end_time_to_time.sql` (both v8.6.0), and
`V7_8_0__add_competitor_paid_up_flags.sql` (this branch, still under `CHANGELOG.md`'s `### 🧪 [Unreleased]`).

**Why it matters:** This is the document that explains and demonstrates the project's Flyway-versioning convention —
referenced from `AGENTS.md`'s Tech Stack section and `CONTRIBUTING.md`'s Database Profiles section — so a table that
stops five migrations short of the real history undersells its own "the two counters diverge" argument, missing
exactly the rows a reader would want to check against.

**Proposed improvement:** Add a row per missing migration (`V7_4_0` through `V7_8_0`), following the existing
table's "Shipped in app version"/"Notes" shape — most need no more than the version and a `—`, the way `V7_1_0`'s
row already does for a schema-only change. Fold this refresh into a recurring release-prep check (alongside
`AGENTS.md`'s Release Checklist step verifying `ARCHITECTURE.md`'s Project Structure tree), so it doesn't drift
five versions behind again.

**Outcome:** Delivered differently from the exact proposal: rather than relying on a Release Checklist step, a new
step 5 was added directly to this document's own "🔢 Choosing the Next Version" section, instructing whoever adds
the next migration to also add its row to the Current State table — the table drifted five migrations behind
precisely because no step told an author to update it. The five missing rows (`V7_4_0` through `V7_8_0`) were added
now, with `V7_8_0__add_competitor_paid_up_flags.sql`'s row updated to v8.9.0 at release-prep time. Shipped in
v8.9.0.

#### 15. `ARCHITECTURE.md`'s Quality Attributes table contradicts its own Persistence Layer section on JPA cascade/`mappedBy` — ✅ Closed in v8.9.0

**Evidence:** `ARCHITECTURE.md:387`'s Quality Attributes table states, under "Data Integrity": "JPA cascade rules,
bidirectional `mappedBy` declarations, `@Transactional` service methods, custom attribute converters." Two
subsections earlier, `ARCHITECTURE.md:201` states the opposite, explicitly: "No entity declares a back-referencing
`@OneToMany` collection, so there is no `mappedBy` anywhere in the domain model." `grep -rn
"cascade\|mappedBy\|OneToMany" src/main/java/za/co/hpsc/web/domain/` returns zero matches, confirming line 201 is
the accurate one. Separately, `ARCHITECTURE.md:405` attributes "database profiles" documentation to `README.md`
("See README.md's ... section ... commands, database profiles and coding standards"), but `README.md` itself only
links out to `CONTRIBUTING.md`'s "🗄️ Database Profiles" section (confirmed at `CONTRIBUTING.md:73`) rather than
documenting it directly.

**Why it matters:** The same document contradicts itself on a fairly fundamental persistence-layer claim — a reader
who reads the Quality Attributes table first would expect cascade/`mappedBy` behaviour the domain model doesn't
have, which matters more now that Gap #12 added explicit reject-not-cascade delete logic precisely because there's
no cascade to lean on. The `README.md` misattribution is a smaller instance of the same "which doc actually owns
this" drift.

**Proposed improvement:** Correct line 387 to match line 201's accurate description (e.g. "explicit `@ManyToOne`-only
associations, no cascade or `mappedBy`, `@Transactional` service methods, custom attribute converters"), and correct
line 405's cross-reference to point at `CONTRIBUTING.md` for database profiles rather than `README.md`.

**Outcome:** Delivered differently from the exact proposal: rather than rewording line 387 down to line 201's "no
cascade or `mappedBy`", the domain model was changed so the Quality Attributes table's claim holds where it makes
sense. `IpscMatch` gained a `stages` collection —
`@OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)` — since a stage can't exist
without its match; `IpscMatchServiceImpl.deleteMatch` now relies on that cascade instead of deleting stages itself,
and `replaceStages`/`upsertStages` keep the collection in step with the stages they persist. Every other relationship
stays unidirectional and uncascaded, keeping Gap #12's reject-not-cascade rule for records still referenced by
results or shooter logs. `ARCHITECTURE.md`'s Persistence Layer paragraph, entity table and "Data Integrity" row now
all describe exactly that, and its Development Guidelines paragraph points at `CONTRIBUTING.md` for database
profiles. No Flyway migration was needed, since `mappedBy` adds no column. Shipped in v8.9.0.

#### 16. `CONTRIBUTING.md`'s Running Tests example names a test method that no longer exists — ✅ Closed in v8.9.0

**Evidence:** `CONTRIBUTING.md:101`'s single-test example reads
`./mvnw test -Dtest=AwardControllerTest#testProcessCsv_whenValidCsvData_thenReturns200`. `AwardControllerTest.java`
has no `testProcessCsv_*` method — every method was renamed to `testCreateAwards_*` (e.g.
`testCreateAwards_whenValidCsvData_thenReturns200`) when `AwardService.processCsv`/`AwardController` were renamed to
`createAwards`. A repo-wide grep for `testProcessCsv_whenValidCsvData_thenReturns200` finds only this one line.

**Why it matters:** This is `CONTRIBUTING.md`'s worked example for running a single test — a new contributor
copy-pasting it gets a "no tests found" failure, undermining the exact onboarding step it's meant to demonstrate.

**Proposed improvement:** Update the example to name an existing test, e.g.
`AwardControllerTest#testCreateAwards_whenValidCsvData_thenReturns200`.

**Outcome:** Delivered as proposed: the single-test example now reads
`./mvnw test -Dtest=AwardControllerTest#testCreateAwards_whenValidCsvData_thenReturns200`, confirmed to run the one
existing test. Shipped in v8.9.0.

#### 17. `HISTORY.md`'s Future Roadmap Implications "Recently Completed" log hasn't been extended since v8.4.0 — ✅ Closed in v8.9.0

**Evidence:** `HISTORY.md:2007`'s "🛤️ Future Roadmap Implications" section opens "Based on the evolution to v8.4.0,
the following areas are identified for future enhancement," and its rolling per-release `### Previously Completed
(vX.Y.Z)` / `### Recently Completed (vX.Y.Z)` log stops at `### Recently Completed (v8.4.0)`. Nine shipped releases
are missing from this log: v8.4.1, v8.4.2, v8.5.0, v8.5.1, v8.6.0, v8.6.1, v8.6.2, v8.7.0 and v8.8.0. This is
distinct from Gap #10 (which extended the separate "📖 Evolution Overview"/"🎯 Major Milestones" sections, and does
correctly reach "Milestone 34: ... (v8.8.0)") and from Gap #11 (which only reworded three stale bullets inside the
Short-term/Medium-term/Long-term forward-looking lists that follow this log, not the log itself or its intro
sentence).

**Why it matters:** The same category of drift Gap #10 closed for Evolution Overview/Major Milestones, now found in
a different subsection under the same "🛤️ Future Roadmap Implications" heading — a reader following this log
specifically sees it stop at v8.4.0 even though four Milestones and nine point releases have shipped since.

**Proposed improvement:** Rename the current final entry to `### Previously Completed (v8.4.0)` and add a
`### Recently Completed (vX.Y.Z)` entry for each of the nine missing releases, summarising each release's
already-written Historical Timeline/`CHANGELOG.md` content at the same depth as the existing entries, and update
the section's opening sentence from "Based on the evolution to v8.4.0" to the current version. Apply this as a
recurring Release Checklist check alongside Gap #10's Phase/Milestone step, so this subsection doesn't fall behind
again.

**Outcome:** Delivered as proposed. `### Recently Completed (v8.4.0)` became `### Previously Completed (v8.4.0)`,
new entries were added for v8.4.1 through v8.7.0 (as Previously Completed) and v8.8.0 (as Recently Completed), each
summarising that release's Historical Timeline entry, and the opening sentence now reads "Based on the evolution to
v8.8.0". Rather than a separate Release Checklist step, the root cause was fixed in place: `AGENTS.md`'s Release
Checklist step 6 and the `prep-version-release` skill's matching step had listed the Future Roadmap among the
sections to update only "if the release is significant enough", so both now make this log update unconditional.
Shipped in v8.9.0.

#### 18. Tech-stack docs advertise XML and Apache Commons support the code never uses — ✅ Closed in v8.9.0

**Evidence:** `README.md:57` and `ARCHITECTURE.md:41` list "Jackson (JSON, CSV, XML), Apache Commons Lang3" in the
tech stack, and `AGENTS.md:45` lists "Jackson (JSON/CSV/XML)". `pom.xml` (lines 128–141) declares
`jackson-dataformat-xml`, `commons-lang3` and `commons-text` — the last hand-pinned to `1.15.0`, added on the
v8.9.0 branch (commit `8b1d57c`). A grep of `src/` for `org.apache.commons` or `XmlMapper` finds nothing: no class
imports any of the three.

**Why it matters:** Three unused dependencies widen the attack surface and dependency-update load for nothing — and
`commons-text`'s manual version pin is exactly the kind of standing override Gap #5 cleared out — while the docs
describe XML handling and Commons utilities the code doesn't have. `jackson-dataformat-xml` also silently enables
Spring MVC's XML content negotiation, an undocumented side effect of a dependency nothing uses deliberately.

**Proposed improvement:** Either drop the three dependencies and correct the three tech-stack lines, or — if
`commons-text` is groundwork for upcoming work — record why each is kept so the next audit doesn't re-flag it.

**Outcome:** Delivered as proposed, dropping all three: `jackson-dataformat-xml`, `commons-lang3` and
`commons-text` (with its `1.15.0` pin) are gone from `pom.xml`, and the tech-stack lines in `README.md`,
`ARCHITECTURE.md` and `AGENTS.md` now list Jackson for JSON/CSV only. Nothing in `src/` produced or consumed XML, so
dropping `jackson-dataformat-xml` removes only the unused XML content negotiation.

#### 19. `ARCHITECTURE.md`'s "Strategy Pattern" rows describe converters that don't exist — ✅ Closed in v8.9.0

**Evidence:** `ARCHITECTURE.md:312`'s Key Design Patterns table reads "Strategy Pattern | CSV/XML converters
(`converters/` package) handle format variants behind a common interface", and the Quality Attributes table's
Extensibility row (`:395`) credits "strategy-pattern converters". But the same file's Project Structure tree (`:69`)
and Custom JPA Attribute Converters table — and the code — show `converters/` holds only seven enum
`AttributeConverter<…, String>` classes (e.g. `ClubIdentifierConverter`); no CSV/XML converter exists.

**Why it matters:** A reader looking for the "common interface" behind CSV/XML format variants won't find one, and
the claim contradicts the Custom JPA Converters row directly beneath it, which already describes the package
accurately.

**Proposed improvement:** Remove the Strategy Pattern row (or reword it to something real) and replace
"strategy-pattern converters" in the Extensibility row with an accurate description.

**Outcome:** Delivered by replacement rather than rewording: the Key Design Patterns table's "Strategy Pattern"
row is now a "Transaction Boundary" row describing `TransactionService` — a pattern the code really has — and the
Extensibility row credits the enum `AttributeConverter`s and their `fromX` lookups instead of "strategy-pattern
converters".

#### 20. `AGENTS.md`'s 3-tier service test rule hasn't caught up with `TransactionService` — ✅ Closed in v8.9.0

**Evidence:** `AGENTS.md:415`'s Test Conventions state "All four services (`AwardService`, `ImageService`,
`IpscCompetitorService`, `IpscMatchService`) follow this split; a new service should too." v8.9.0 added a fifth,
`TransactionService`, tested only by `TransactionServiceImplTest` — there is no `TransactionServiceTest` or
`TransactionServiceIntegrationTest`, though the IPSC services' integration tests (including new tests run without a
surrounding transaction) exercise it end to end.

**Why it matters:** The rule's own count is now wrong, and it leaves unclear whether `TransactionService` is a
deliberate exception or an unfinished split — the next service author can't tell which to follow.

**Proposed improvement:** Either add the missing tiers, or record `TransactionService` as a deliberate exception (a
commit-only service whose contract is covered through the IPSC services' integration tests) and correct the count.

**Outcome:** Delivered by adding the missing tiers: the public-contract tests moved out of
`TransactionServiceImplTest` into a new `TransactionServiceTest` (exercised through the interface), leaving the impl
test with the protected `loadAssociations`/`replaceStages`/`upsertStages` helpers, and a new
`TransactionServiceIntegrationTest` commits and rolls back against real H2. That integration test is deliberately not
`@Transactional` — a surrounding test transaction would hide whether `TransactionService` really commits — and cleans
up its committed data after each test. `AGENTS.md`'s rule now names all five services and records that exception.

#### 21. `ARCHITECTURE.md`'s data-flow and repository descriptions predate `TransactionService` and the delete work — ✅ Closed in v8.9.0

**Evidence:** The Competitor/Match Bulk CSV Import flows (`ARCHITECTURE.md:357–358`, `372–374`) still say each row
is persisted "via the same `createCompetitor`/`createMatch` logic", although the Service Layer note (`:172–174`)
and the code (`IpscCompetitorServiceImpl.createCompetitors`, `IpscMatchServiceImpl.createMatches`) now build every
row first and save them all in one `TransactionService` call. The System Overview (`:121–127`) and Typical
Request-Response Flow (`:322–331`) diagrams have no `TransactionService` step, although `AGENTS.md`/
`CONTRIBUTING.md`'s layer diagrams do. The note at `:380–383` still says the CRUD flows "have been removed pending a
rebuild", though CRUD shipped in v8.0.0. The Project Structure tree (`:84`) says repositories are "IPSC ones wired
to services, the rest not yet wired", but all eight are now injected — the scoring/shooter-log ones for the
`existsBy…` delete checks — and the Repositories section's examples (`:230`) name `findAllByClubId`/
`findAllByCompetitorIdAndFirearmTypeAndPowerFactor`, which nothing calls, rather than the fetch-join queries the
services depend on.

**Why it matters:** These are the diagrams a new contributor reads to learn how a write reaches the database, and
they now describe a per-row, service-level persistence path that no longer exists. Gap #6's own Evidence quotes the
"not yet wired" comment as proof of that gap, so it has drifted too.

**Proposed improvement:** Redraw the overview and request flows through `TransactionService`, reword the bulk-import
flows to "builds each row, then saves all rows in one transaction", drop the stale removed-flows note, describe the
current repository wiring with the fetch-join and `existsBy…` queries as examples and refresh Gap #6's Evidence to
match.

**Outcome:** Delivered as proposed. `ARCHITECTURE.md`'s overview and Typical Request-Response Flow diagrams now
route writes through `TransactionService` (reads go straight to repositories); both bulk-import flows describe
building every row and then saving them in one `saveCompetitors`/`saveMatches` transaction; the stale
"removed pending a rebuild" note is gone; the Project Structure tree's `repositories/` comment reads "one per
entity"; and the Repositories section's examples are now the fetch-join and `existsBy…` queries the services rely
on. Gap #6's Evidence gained a note that its quoted "not yet wired" comment has changed, without altering the gap
itself.

#### 22. `AGENTS.md` names the club differently from every other source — ✅ Closed in v8.9.0

**Evidence:** `AGENTS.md:28` introduces the project as serving the "Handgun and Practical Shooting Club (HPSC)",
while `README.md` (lines 3 and 24), `ARCHITECTURE.md:3`, `LICENSE.md:3` and `ClubIdentifier`'s own Javadoc all say
"Hartbeespoortdam Practical Shooting Club".

**Why it matters:** `AGENTS.md` declares itself the project's ultimate source of truth, so its one factual error
about what "HPSC" stands for is the version AI agents are most likely to repeat.

**Proposed improvement:** Correct `AGENTS.md:28` to "Hartbeespoortdam Practical Shooting Club".

**Outcome:** Delivered as proposed: `AGENTS.md`'s Project Overview now expands HPSC as the "Hartbeespoortdam
Practical Shooting Club".

#### 23. The `Competitor.homeClub` backfill is a stated goal with no gap tracking it — ✅ Closed as not applicable in v8.9.0

**Evidence:** `HISTORY.md`'s Future Roadmap Implications Short-term list includes "Backfill `Competitor.homeClub` for
existing competitors — the `club` table itself is already seeded (v8.4.0, `V7_3_0__seed_club_data.sql`)", and Gap
#11's Outcome confirms "no migration or service backfills `homeClub`". None of `V7_0_0` through `V7_8_0` does so.

**Why it matters:** Competitors imported before `homeClub` existed carry no home club, and since v8.4.0 a competitor's
club number is only kept when their home club is HPSC — so those records can't be classified correctly until the
backfill happens, yet nothing here tracks it.

**Proposed improvement:** Decide whether the backfill is still wanted. If so, add a data migration (or a one-off
service operation) that derives `home_club_id` from existing data; if not, drop the bullet from `HISTORY.md`.

**Outcome:** Closed as not applicable. No existing column reliably identifies a competitor's home club — a
club number is only kept for HPSC members — so a backfill would have to guess. Home clubs are instead set through
the competitor update/patch endpoints or a CSV re-import, and the backfill bullet was removed from `HISTORY.md`'s
Short-term roadmap.

#### 24. Entity and repository test coverage is claimed but doesn't exist — ✅ Closed in v8.9.0

**Evidence:** `README.md`'s Testing section claims unit tests for "Domain entities" (line 145), "Domain entities and
JPA relationships" (line 151) and "Repository operations" (line 155), and `HISTORY.md`'s Short-term list still
plans to "Add entity, repository and integration test coverage for the promoted/extended domain model". There is no
`src/test/java/za/co/hpsc/web/domain/` or `repositories/` directory: repositories are exercised only indirectly,
through the IPSC services' integration tests.

**Why it matters:** The README overstates what the suite verifies. The persistence behaviour v8.9.0 made load-bearing
— `IpscMatch.stages`' cascade and orphan removal, and the fetch-join queries the read endpoints now depend on to avoid
`LazyInitializationException` — is only tested as a side effect of service tests.

**Proposed improvement:** Add `@DataJpaTest`-style repository/entity tests for the cascade, the fetch-join queries
and the `existsBy…` checks, or reword `README.md`'s Testing section to describe the coverage that actually exists.

**Outcome:** Delivered both halves. New Spring-context integration tests under `src/test/.../repositories/`
cover `IpscMatchRepository`'s and `CompetitorRepository`'s fetch-join queries (moved there from the service
integration tests), `IpscMatch.stages`' cascade persist, orphan removal and cascade delete, the email element
collection's delete, and every `existsBy…` query behind the reject-not-cascade deletes, with a small
`ScoringFixtures` helper for the scoring/shooter-log records. `README.md`'s Testing section now describes the suite
as it is, without claiming domain-entity unit tests, and `HISTORY.md`'s Short-term roadmap narrows the remaining
work to entity-level unit tests.

#### 25. Entity-level unit tests are a stated goal with no gap tracking it — ✅ Closed in v8.10.0

**Evidence:** `HISTORY.md:2370`'s Short-term list plans to "Add entity-level unit tests for the promoted/extended
domain model", and `documentation/archive/v8-v9/v8/RELEASE_NOTES_v8.9.0.md` carries the same item under both Known
Issues ("The domain model has repository integration tests but no entity-level unit tests") and Future Enhancements. Gap
#24 closed only the repository half of the original claim, and its Outcome records that `HISTORY.md` merely "narrows the
remaining work to entity-level unit tests" — nothing here tracks that remainder. There is still no
`src/test/java/za/co/hpsc/web/domain/` directory. The eight entities under `src/main/java/za/co/hpsc/web/domain/` are
Lombok field holders with no handwritten methods of their own; their cascade, orphan-removal and element-collection
behaviour is already exercised by the repository integration tests Gap #24 added.

**Why it matters:** A stated-but-unbuilt goal repeated in two places, yet untracked here, so it will keep being
carried forward from release to release with nobody deciding whether it's wanted. With no behaviour on the entities
beyond what Lombok generates and what the repository tests already cover, unit tests may add nothing but maintenance
load — but that is a decision to record, not an assumption to leave implicit.

**Proposed improvement:** Decide whether entity-level unit tests are still wanted. If so, add them for whatever
entity behaviour warrants it (e.g. collection defaults such as `IpscMatch.stages`/`Competitor.emailAddresses` being
initialised to an empty list). If not, drop the bullet from `HISTORY.md`'s Short-term list and the item from the next
release's Known Issues/Future Enhancements, as Gap #23 did for the `homeClub` backfill.

**Outcome:** Decided per entity rather than all or nothing, following `AGENTS.md`'s rule against testing
Lombok-generated behaviour. Only `IpscMatch` has behaviour of its own worth a unit test: its `stages` list is
excluded from Lombok's `toString`/`equals`/`hashCode` because `IpscMatchStage.match` points straight back, and
dropping either exclusion makes both methods recurse into a `StackOverflowError`. A new `IpscMatchTest` covers that
(`toString`/`hashCode` on a match with a linked stage, and `equals` ignoring `stages`) plus the `stages` list being
initialised empty and mutable; removing the exclusions was confirmed to fail three of its four tests. The other
seven entities have no handwritten behaviour and are left to the repository integration tests from Gap #24. The
bullet was dropped from `HISTORY.md`'s Short-term list, `ARCHITECTURE.md`'s test tree gained a `domain/` entry
and `README.md`'s unit-test categories now include entities.

#### 26. The `tomcat.version` override is an untracked standing manual constraint — ✅ Closed in v16.0.0

**Evidence:** `pom.xml` (lines 46–48) pins `tomcat.version` to `11.0.25` with the comment "Override
spring-boot-starter-parent 4.1.1's pinned 11.0.24, which carries three critical CVEs (GHSA-h3x4-894j-xpx5,
GHSA-9xv2-5v5q-p794, GHSA-gcx9-497g-6cp6), all fixed in 11.0.25" — added in v8.3.1 (commit `28af4d1`). Boot 4.1.1 is
still the latest 4.1.x release on Maven Central, and its `spring-boot-dependencies` POM still manages `tomcat.version`
at `11.0.24`, so the override is still needed. Yet this plan's "🛤️ Roadmap" Ongoing row says "#5's overrides are
gone as of v8.1.1", and the "⚙️ Goals & Constraints" `pom.xml` row mentions no override at all.

**Why it matters:** This is exactly the shape of Gap #5 — a manually tracked, easy-to-forget pin that nothing flags
once the upstream BOM catches up — but the plan currently reads as though no such override remains, so the Ongoing
check has nothing concrete pointing it at this one.

**Proposed improvement:** No code change needed now. Record the override in the Ongoing roadmap row and the
Goals & Constraints table, and at each release check whether the parent's managed `tomcat.version` has reached
`11.0.25` or later; drop the override in the same pass the parent is bumped, as Gap #5 did for `jackson-databind`.

**Progress:** The tracking half is done. The plan now records the override in its Ongoing roadmap row and
Goals & Constraints table, and the root cause behind it being missed is fixed: the Ongoing row said overrides were
re-checked "per the Release Checklist", but no checklist step actually did so. `AGENTS.md`'s Release Checklist
step 2 and the `prep-version-release` skill's matching step now re-check every manual `pom.xml` override against
the version the parent's own `spring-boot-dependencies` POM manages, and drop any the parent has caught up with.
The override itself has to stay for now: Spring Boot 4.1.1 is still the latest GA release (4.2.0-M2 is only a
milestone) and still manages Tomcat `11.0.24`; v9.0.0 raised it to `11.0.26` and added matching pins for Logback,
Jackson and Flyway, which the same release-time check should also revisit. The gap closes once a Spring Boot GA
release manages `11.0.26` or later and the override is dropped (the threshold was `11.0.25` until v9.0.0 raised the
pin). v15.0.0 adds an `asm.version` pin (9.11) in `pom.xml`, which the same release-time check should also
revisit: Spring Boot does not manage `asm`, so it only goes once `json-smart` stops resolving a vulnerable version.

**Outcome:** Closed in v16.0.0. Dependabot bumped the `spring-boot-starter-parent` to `4.1.2`, whose
`spring-boot-dependencies` POM manages Tomcat `11.0.27`, above the `11.0.26` the override pinned, so the
`tomcat.version` property and its comment are removed from `pom.xml` and the parent's managed version applies. The
other pins stay: `logback.version`, `jackson-2-bom.version` and `jackson-bom.version` are still above what 4.1.2 manages
(`1.5.38`, `2.21.7` and `3.1.7`); the Release Checklist's override check covers them.

#### 27. Database-profile docs promise a setup the properties files don't provide — ✅ Closed in v8.10.0

**Evidence:** `AGENTS.md:72`'s Build & Run Commands say the no-profile run "uses application.properties; requires
MYSQL_USER and MYSQL_PASSWORD env vars", and `CONTRIBUTING.md:77`'s Database Profiles table gives the `(none / prod)`
profile as "MySQL — env vars `MYSQL_USER` / `MYSQL_PASSWORD`". But `application.properties` sets no
`spring.datasource.url` at all, so a run with no profile can't connect unless a URL is supplied some other way (e.g.
`SPRING_DATASOURCE_URL`), which no doc mentions. `CHANGELOG.md`'s 8.4.0 entry already recorded this ("has no
`spring.datasource.url` outside a profile"), but only fixed `README.md`'s steps by switching them to `dev`. Separately,
`README.md:98` and `CONTRIBUTING.md:48` say credentials come from `MYSQL_USER`/`MYSQL_PASSWORD` "regardless of
profile", yet `application-local.properties` hard-codes `spring.datasource.username=hpsc_dev` and reads
`${MYSQL_LOCAL_PASSWORD}` instead. `CONTRIBUTING.md:67`'s note acknowledges the `local` profile but not its different
credentials, and the Database Profiles table has no `local` row.

**Why it matters:** The no-profile row is the one that describes production, and following it as written produces a
startup failure rather than a running app. The "regardless of profile" claim is harmless for `dev`, but a contributor
who does need `local` will set the wrong variables.

**Proposed improvement:** State in `AGENTS.md`'s run command and `CONTRIBUTING.md`'s `(none / prod)` row that the
datasource URL must be supplied externally (e.g. `SPRING_DATASOURCE_URL`), or add a `${MYSQL_URL}`-style placeholder to
`application.properties` and document that variable instead. Qualify the "regardless of profile" wording in
`README.md`/`CONTRIBUTING.md` (except `test` and `local`), and either add a `local` row to the Database Profiles table
or mention its `hpsc_dev` user and `MYSQL_LOCAL_PASSWORD` variable in the existing note.

**Outcome:** Fixed in the docs, plus a new `prod` profile. Adding a required `${MYSQL_URL}` placeholder to
`application.properties` would change what an existing no-profile deployment must supply — a breaking configuration
change under `AGENTS.md`'s Semantic Versioning rules — so the no-profile run keeps taking its URL from outside
(e.g. `SPRING_DATASOURCE_URL`), and `AGENTS.md`'s run command now says so. Alongside it, a new
`application-prod.properties` gives production its own profile (`localhost:3306/hpsc_prod`, still reading
`MYSQL_USER`/`MYSQL_PASSWORD`), with a matching run command in `AGENTS.md` and `ARCHITECTURE.md`'s Database (prod) row
now naming it. `CONTRIBUTING.md`'s Database Profiles table lists every profile's connection settings, splitting
`(none / prod)` into `(none)` and `prod` rows and adding a `local` row (user `hpsc_dev`, `MYSQL_LOCAL_PASSWORD`), which
its `local` note repeats. `README.md`'s and `CONTRIBUTING.md`'s credentials wording now excludes `local` as well as
`test`.

#### 28. `logback-spring.xml` configures a `staging` profile that exists nowhere else — ✅ Closed in v8.10.0

**Evidence:** `src/main/resources/logback-spring.xml` (lines 82–105) has a `<springProfile name="staging">` block
writing to `logs/application-staging.log`, present since the file's early history. No
`application-staging.properties` exists, and no doc mentions a `staging` profile: `CONTRIBUTING.md`'s Database
Profiles table (as corrected by Gap #27) lists only `(none)`, `prod`, `dev`, `local` and `test`, and `README.md`,
`ARCHITECTURE.md` and `AGENTS.md` name no `staging` either. The other five logback blocks (`default`, `dev`,
`local`, `prod`, `test`) each match a documented profile.

**Why it matters:** The same category of drift Gap #27 just closed for the properties files, one file over. A
contributor reading `logback-spring.xml` would reasonably expect a staging environment exists, but activating
`staging` gives no datasource URL — the same startup failure Gap #27 documented for the no-profile run — so the
block is either dead configuration or an environment nobody has documented.

**Proposed improvement:** Decide whether a staging environment is wanted. If not, remove the `staging` block from
`logback-spring.xml`. If so, add an `application-staging.properties` alongside `application-prod.properties` and a
`staging` row to `CONTRIBUTING.md`'s Database Profiles table, and mention it wherever `prod` is documented.

**Outcome:** Resolved by removal: no staging environment is wanted, so the `staging` `<springProfile>` block (and
its `logs/application-staging.log` appender) is gone from `logback-spring.xml`. Its remaining blocks — `default`,
`dev`, `local`, `prod` and `test` — now each match a profile documented in `CONTRIBUTING.md`'s Database Profiles
table (`default` being the no-profile run), so no properties file or doc change was needed.

#### 29. Dependabot security-update PRs bypass the GitFlow rule that only `develop` and `hotfix/*` reach `main` — ✅ Closed in v8.10.1

**Evidence:** `AGENTS.md:475` says `main` "is only ever updated by promoting `develop` after a `release/vX.Y.Z`
branch has merged into it, or directly from a `hotfix/*` branch — never any other source", and `AGENTS.md:486`
repeats that every branch goes to `develop` first, with `hotfix/*` "the sole, deliberate exception". But the
repository has Dependabot security updates enabled (`security_and_analysis.dependabot_security_updates` is
`enabled`), and those PRs open against the default branch — `main`. The new `.github/dependabot.yml` sets
`target-branch: "develop"`, but that only governs version updates; GitHub ignores it for security updates, as the
file's own header comment notes. No doc says how a Dependabot security PR should be handled.

**Why it matters:** The first security advisory against a dependency will produce a PR straight into `main` from a
`dependabot/*` branch — exactly the source `AGENTS.md` forbids — and nothing tells a reviewer (or an AI agent
following `AGENTS.md`) whether to merge it there, retarget it, or treat it as a hotfix. Merged into `main` alone,
the fix is also lost from `develop` at the next release, the failure mode `CONTRIBUTING.md`'s hotfix merge rule
exists to prevent.

**Proposed improvement:** Decide how Dependabot security PRs fit the branching model, then document it in
`AGENTS.md`'s Branching Model and `CONTRIBUTING.md`'s Merging section. Either treat them as hotfixes — merge into
`main`, then carry the same change into `develop`, as for `hotfix/*` — and name `dependabot/*` as a second
exception; or retarget each one to `develop` before merging; or make `develop` the repository's default branch so
security PRs target it directly (which also changes where Dependabot reads its configuration from).

**Outcome:** Dependabot security-update PRs are now handled as hotfixes. `AGENTS.md`'s Branching Model names
them, alongside `hotfix/*`, as the only sources besides `develop` that may update `main`, and a new `dependabot/*`
bullet separates version-update PRs (target `develop`, treated like `feature/*`) from security-update PRs (target
`main`, merged there so the fix ships at once, then carried into `develop`). Because Dependabot deletes its branch
once the PR merges, `CONTRIBUTING.md`'s new Merging rule carries the fix across by merging `main` back into
`develop`, rather than by a second PR from the Dependabot branch as for `hotfix/*`. `CONTRIBUTING.md`'s Branching
Model summary and `.github/dependabot.yml`'s header comment point at the same rule. Neither of the other options was
taken: retargeting each PR to `develop` would delay security fixes to the next release, and making `develop` the
default branch would also move where Dependabot reads its configuration from.

#### 30. Flyway is documented as managing the MySQL schema, but never runs at startup — ✅ Closed in v8.11.0

**Evidence:** `CONTRIBUTING.md:79–85`'s Database Profiles table gives every MySQL profile's DDL strategy as
"`none` (Flyway migrations)" and says schema changes "are managed by Flyway ... for every profile except `test`";
`application.properties` sets `spring.flyway.enabled=true`, and `application-local.properties` configures
`baseline-on-migrate`. But `pom.xml` depended only on `org.flywaydb:flyway-core`, and Spring Boot 4 moved Flyway's
autoconfiguration out of `spring-boot-autoconfigure` into its own `spring-boot-flyway` module. With that module
absent, nothing runs Flyway at startup and every `spring.flyway.*` property is silently ignored, in every profile —
existing databases were only ever migrated by hand through `flyway-maven-plugin` (`flyway:migrate`). It surfaced when
the new Docker Compose setup's empty MySQL database came up with no tables.

**Why it matters:** Every doc — and this plan's own "⚙️ Goals & Constraints" row — treats Flyway as the schema
source of truth for MySQL, yet a fresh database was never created, and a new migration never applied, unless someone
remembered to run the Maven plugin by hand. `ddl-auto=none` means Hibernate doesn't fill the gap either, so the
application starts against a missing or stale schema and fails only at the first query.

**Proposed improvement:** Replace `flyway-core` with `spring-boot-starter-flyway`, so Boot's autoconfiguration runs
the migrations at startup. Check the one database that already exists without Flyway's history — production, built
by hand before Flyway ran — and give the `prod` profile the same `baseline-on-migrate` at `7.0.0` that `local`
already has, so its first start doesn't fail on the existing tables.

**Outcome:** Done as proposed. `pom.xml` now depends on `spring-boot-starter-flyway` in place of `flyway-core`, with a
comment explaining why, so migrations run at startup in every MySQL profile. `application-prod.properties`
baselines a non-empty schema without Flyway's history at `7.0.0`, so the first start applies `V7_1_0` onwards; an
empty database (such as the Docker Compose one) is still built in full from `V7_0_0`. `CONTRIBUTING.md`'s Database
Profiles table and `AGENTS.md`'s Flyway note name the new `prod` baseline.

#### 31. CI never builds the Docker image, so a broken `Dockerfile` surfaces only at deployment — ✅ Closed in v8.11.1

**Evidence:** v8.11.0 added a `Dockerfile` and `docker-compose.yml`, and `README.md`'s "🐳 Running with Docker"
section and `ARCHITECTURE.md`'s Technology Stack table present both as supported ways to run the application. But none
of the workflows in `.github/workflows/` (`build.yml`, `codeql.yml`, `dependency-submission.yml`,
`claude-code-review.yml`, `claude.yml`) builds the image, and `ARCHITECTURE.md`'s CI/CD & Quality Gates table has no row
for it. `documentation/archive/v8-v9/v8/RELEASE_NOTES_v8.11.0.md` records exactly this as a Known Issue — "CI doesn't
build the Docker image, so a change that breaks the `Dockerfile` isn't caught until someone builds it" — and carries
"Consider building the Docker image in CI" as a Future Enhancement, yet no gap here tracks it.

**Why it matters:** The `Dockerfile` runs its own Maven build, separately from `build.yml`'s, so a dependency, plugin
or packaging change can pass every existing gate and still break the image. Nobody finds out until the next manual
`docker build` or deployment, which undercuts the automatic-gate goal `ARCHITECTURE.md`'s CI/CD table sets.

**Proposed improvement:** Add a workflow that builds the `Dockerfile` on push/PR to `main`/`develop`, build only
and never pushed, since publishing an image isn't a stated goal. Tests already run in `build.yml`, so the image build
doesn't need to repeat them. List the new gate in `ARCHITECTURE.md`'s CI/CD & Quality Gates table and
`CONTRIBUTING.md`'s summary of it.

**Outcome:** Done as proposed. `.github/workflows/docker.yml` (commit `69125c9`) builds the `Dockerfile` with
`docker/build-push-action` on every push and PR to `main`/`develop`, with `push: false`, so the image is checked but
never published; a comment in the workflow notes that tests stay in `build.yml` and the `Dockerfile` skips them. It
reuses layers through the GitHub Actions cache, so unchanged dependency layers aren't rebuilt on each run.
`ARCHITECTURE.md`'s CI/CD & Quality Gates table gains a "Docker Image" row, and `CONTRIBUTING.md`'s summary of that
table names the Docker image build.

#### 32. Static analysis returned to CI in v8.12.0, but the plan still records it as removed — ✅ Closed in v8.12.0

**Evidence:** Gap #7's Outcome removed Qodana in v8.2.0 and said that if static analysis in CI were wanted again it
"should be scoped as a new gap rather than reopening" it — but v8.12.0's `.github/workflows/code_quality.yml` (commits
`d0c8421`, `7e2e358`) runs `JetBrains/qodana-action` on every push to `main`, `release/*`, `feature/*`, `bugfix/*` and
`hotfix/*`, and on PRs into `main`/`develop`, and nothing here tracks it. This plan therefore disagreed with the
repository in three places: the "⚙️ Goals & Constraints" `ARCHITECTURE.md` (CI/CD & Quality Gates) row still said
Qodana "was removed in v8.2.0 after never once succeeding in CI", the "☑️ Success Criteria" entry for Gap #7 said
the `Static Analysis` row is "gone … entirely", and `ARCHITECTURE.md`'s CI/CD & Quality Gates table had no row for
the workflow at all. Gap #7's original blocker is gone too: a `QODANA_TOKEN` repository secret now exists (created
2026-09-29), and `gh run list --workflow=code_quality.yml` shows the two runs on `release/v8.12.0` succeeding, where
every run before v8.2.0 failed. There is still no `qodana.yaml`, so the scan uses Qodana's default configuration.

**Why it matters:** The plan is meant to reflect the repository's real quality gates, and its Ongoing check for stale
overrides doesn't cover a gate that came back after being written off as not applicable; left alone, its Goals table
and Success Criteria would keep telling readers there is no static analysis in CI.

**Proposed improvement:** List the workflow in `ARCHITECTURE.md`'s CI/CD & Quality Gates table (and
`CONTRIBUTING.md`'s summary of it), correct this plan's Goals & Constraints row and Success Criteria to say Qodana
returned in v8.12.0, and record the `QODANA_TOKEN` dependency so a missing secret is recognised as the cause if the
gate ever fails again. Adding a `qodana.yaml` is optional and left for whenever the default profile proves too noisy.

**Outcome:** Done as proposed in v8.12.0. `ARCHITECTURE.md`'s CI/CD & Quality Gates table gained a "Static Analysis"
row for `code_quality.yml` and `CONTRIBUTING.md`'s summary names Qodana. The Goals & Constraints row and Success
Criteria now describe Qodana as returned in v8.12.0 (Gap #7 stays closed as not applicable for the v8.2.0 removal it
describes). The workflow's `QODANA_TOKEN` secret is provisioned and its runs on the release branch pass.

#### 33. `flyway-migration-versioning.md`'s Current State table stops at `V7_8_0`, sixteen migrations short — ✅ Closed in v10.0.0

**Evidence:** `documentation/recommendations/flyway-migration-versioning.md`'s "🔍 Current State in This Codebase"
table ends at `V7_8_0__add_competitor_paid_up_flags.sql`, yet `src/main/resources/db/migration/` now holds sixteen
more: `V7_9_0__drop_ipsc_match_stage.sql`, `V8_0_0` to `V8_9_0` (eleven files, `V8_0_1` among them) and
`V10_0_0` to `V10_3_0` (four files). This is the drift Gap #14 closed in v8.9.0 — and the new step 5 in the
document's own "🔢 Choosing the Next Version" section, which tells whoever adds a migration to add its row, was not
followed for any of the sixteen.

**Why it matters:** The table exists to show that migration versions and app versions diverge, and it now omits the
`V8_x` and `V10_x` files that make that argument most plainly (the `V10_x` migrations ship alongside app v10.0.0
but number independently of it); a step that is documented but unenforced has already failed once.

**Proposed improvement:** Add a row per missing migration, in the existing "Shipped in app version"/"Notes" shape, and
fold a check of the table against `db/migration/` into the Release Checklist (alongside its `ARCHITECTURE.md` Project
Structure check), so the gap is caught at release time rather than relying on each author remembering step 5.

**Outcome:** Done as proposed in v10.0.0. `flyway-migration-versioning.md`'s Current State table gained a row for
each of the sixteen missing migrations (`V7_9_0`, `V8_0_0` to `V8_9_0` and `V10_0_0` to `V10_3_0`), and `AGENTS.md`'s
Release Checklist step 9 and the `prep-version-release` skill now cross-check the table against `db/migration/` at
every release, alongside the `ARCHITECTURE.md` Project Structure check.

#### 34. `ARCHITECTURE.md` still describes the deleted `models/ipsc/scores/request/` DTOs as groundwork — ✅ Closed in v10.0.0

**Evidence:** v10.0.0 deleted the `ipsc.scores.request` package (`MatchOverallScoresRequest`,
`MatchOverallScoresRequestForCSV`, `MatchStageScoresRequest`, `MatchStageScoresRequestForCSV`) and its tests, so
`src/main/java/za/co/hpsc/web/models/ipsc/` now holds only `competitor`, `match`, `matchcompetitor` and `shared`. But
`ARCHITECTURE.md`'s Project Structure tree still lists `scores/request/` ("IPSC competitor scores request DTOs
(groundwork)"), and its `models/ipsc/…` section heading and body still name the package and say
`MatchOverallScoresRequest`/`MatchStageScoresRequest` are "still groundwork only — not yet consumed by any
controller". The overall-score fields now live on `MatchCompetitorRequest`, `MatchCompetitorPatchRequest` and
`MatchCompetitorResponse`.

**Why it matters:** `ARCHITECTURE.md` is the evergreen design reference, and it now documents classes that no longer
exist — the same doc-vs-code disagreement as Gaps #15, #19 and #21 — and points readers at a "groundwork"
package that Gap #6's remaining work no longer depends on.

**Proposed improvement:** Remove the `scores/request/` line from the Project Structure tree and the package from the
`models/ipsc/…` section heading, replace the "groundwork only" sentence with a note that `MatchCompetitor`'s
overall-score fields travel on the match competitor request/response DTOs, and keep the `shared/` description. No
code change is needed.

**Outcome:** Done as proposed in v10.0.0. `ARCHITECTURE.md`'s Project Structure tree no longer lists
`scores/request/`, the `models/ipsc/…` section heading drops the package, and the "groundwork only" sentence is gone;
the `shared/` description is unchanged. No code change was needed. The `prep-version-release` skill now also
cross-checks that tree at release time, as `AGENTS.md`'s Release Checklist already did.

#### 35. `ARCHITECTURE.md`'s bulk CSV import flows still show `Content-Type: text/csv` — ✅ Closed in v11.0.0

**Evidence:** v11.0.0 changed every `POST /bulk` endpoint — `AwardController`, `ImageController`,
`IpscCompetitorController`, `IpscMatchController` and `IpscMatchCompetitorController` — from
`consumes = "text/csv"` to `consumes = "text/plain"` (commits `f83f30c`, `96c699f`; flagged as breaking in
`CHANGELOG.md`'s `[Unreleased]` section). But `ARCHITECTURE.md` still opens four data-flow diagrams with
`Client uploads CSV (Content-Type: text/csv)`: the Award / Image CSV Processing Flow, the Competitor Bulk CSV Import
Flow, the Match Bulk CSV Import Flow and the Match Competitor Bulk CSV Import Flow. `grep -rn "consumes"
src/main/java` finds no `text/csv` left.

**Why it matters:** `ARCHITECTURE.md` is the evergreen design reference, and a client built from its diagrams would send
`text/csv` and receive `415 Unsupported Media Type` from every bulk endpoint — the same doc-vs-code disagreement as
Gaps #15, #19, #21 and #34, here caused by a deliberately breaking change.

**Proposed improvement:** Change the four diagrams to `Content-Type: text/plain`, adding a short note that the body is
CSV text sent as plain text (and why, per the `CHANGELOG.md` entry). Check `README.md` and `CONTRIBUTING.md` for any
`text/csv` mention at the same time (a search found none).

**Outcome:** Done as proposed in v11.0.0. `ARCHITECTURE.md`'s four bulk CSV import flow diagrams now open with
`Client uploads CSV (Content-Type: text/plain)`, and the Award / Image CSV Processing Flow gained a sentence saying
every bulk CSV flow sends the CSV text as the request body with `Content-Type: text/plain`. A search of `README.md`
and `CONTRIBUTING.md` found no `text/csv` mention to correct. No code change was needed.

#### 36. `EntityIpscCompetitorService` and the match competitor result models are built but not wired in — ✅ Closed in v12.0.0

**Evidence:** v11.0.0 adds `EntityIpscCompetitorService`/`EntityIpscCompetitorServiceImpl` (`findCompetitor(fullName,
competitorNumber)`, matching by number, then by full name or nickname) and the `MatchCompetitorResult`/
`MatchCompetitorResultHolder` response models. The interface carries the marker `// TODO: wire this into
MatchCompetitorServiceImpl` (`services/EntityIpscCompetitorService.java:32`), and `grep` finds no caller of
`findCompetitor` and no use of either result model anywhere under `src/main` — `IpscMatchCompetitorServiceImpl` still
resolves competitors through its own `CompetitorRepository` finders. `CHANGELOG.md` records the models as the response
for a bulk match competitor import, which does not yet return them.

**Why it matters:** Both are inert groundwork — the same shape as Gap #9's unused `DEFAULT_MATCH_CLUB_IDENTIFIER` —
so the lookup logic is tested in isolation but changes nothing for a client, and the three-tier tests it carries
cover a path no request reaches. Left unwired, the duplicated resolution logic in the match competitor service
and the new service can drift apart, and Gap #6's match competitor half does not get the number-or-name matching this
service was written to provide.

**Proposed improvement:** Wire `EntityIpscCompetitorService.findCompetitor` into `IpscMatchCompetitorServiceImpl`'s
competitor resolution and return `MatchCompetitorResultHolder` from the bulk match competitor import, reporting each
row's success or failure rather than failing the whole import — or, if that is no longer wanted, remove the unused
classes rather than leaving them in place. Resolve the `TODO` either way, and cover the wiring at all three test tiers
per `AGENTS.md`'s Test Conventions.

**Outcome:** Done as proposed in v12.0.0, taking the wire-it-in option. `IpscMatchCompetitorServiceImpl` now takes an
`EntityIpscCompetitorService` and resolves a competitor given by number and name through it, and
`EntityIpscCompetitorService.findCompetitor` was reworked on the way — the competitor number is a `String` that may
also be an ID number, the lookup tries the competitor number, then the ID number, then the full name, and an unmatched or
ambiguous lookup throws a `NonFatalException` or `ValidationException` (commits `5bba113f`, `2d97e6c5`, `ef88c759`). The
bulk match competitor import returns `MatchCompetitorBulkResponseHolder`, the renamed `MatchCompetitorResultHolder`, and
is now a partial import that reports each row's success or failure (commits `a0781aea`, `1e7959fe`, `d5f27236`). The
`TODO` marker is gone, and the wiring is covered by unit, mocked-repository and `@SpringBootTest` integration tests.
`CHANGELOG.md`'s `[Unreleased]` section flags the `resolveCompetitor` matching and bulk import changes as breaking.

#### 37. `IpscConstants`' four score-scale constants are declared but never used — ✅ Closed in v12.0.0

**Evidence:** `IpscConstants` declares `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE`, `TIME_SCALE` and `PERCENTAGE_SCALE`
(`constants/IpscConstants.java`), the decimal places for rounding score figures. Grepping `src/` for each name finds
only its own declaration — no main or test code uses any of them — and the Javadoc added to them in this release
says so ("Not currently referenced by any code"). `CHANGELOG.md` records an earlier sweep that removed unused
constants of the same kind (`STAGE_POINTS_SCALE` among them) as "nothing references" them, so these four are what is
left of that groundwork. No scoring or shooter-log service exists yet to apply them (Gap #6).

**Why it matters:** The same shape as Gap #9's unused `DEFAULT_MATCH_CLUB_IDENTIFIER`: inert groundwork that signals a
rounding rule nothing enforces. A reader of `IpscConstants` assumes score figures are rounded to these scales, while
`MatchCompetitor`'s score columns and `MatchCompetitorResponse` carry the figures as supplied, so the constants
document an intention rather than doing anything, and could drift from the scales the scoring layer eventually needs.

**Proposed improvement:** Either apply the scales when the scoring layer lands (Gap #6) — rounding the points, hit
factor, time and percentage figures on the match competitor request/response — or, if that layer will set its own
scales, remove the four constants rather than leaving them in place. Decide with Gap #6 and resolve the "Not currently
referenced" Javadoc either way.

**Outcome:** Done as proposed, taking the remove option, in v12.0.0. `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE`,
`TIME_SCALE` and `PERCENTAGE_SCALE` are deleted from `constants/IpscConstants.java`, so there is no "Not currently
referenced by any code" wording left to resolve, and nothing else needed to change because nothing referenced them.
If the scoring layer (Gap #6) needs rounding scales it can introduce its own, together with the code that applies
them. The `IpscConstants` Javadoc no longer lists them.


#### 40. Renaming every `Division` name left stored divisions with no data migration — ✅ Closed in v14.0.0

**Evidence:** The `feature/match-competitor` branch drops the trailing " Division" from every `Division` name
(`enums/Division.java`: `"Open Division"` becomes `"Open"`, `"Shotgun Semi Division"` becomes `"Shotgun Semi"`, and so
on) and renames `PCC_OPTICS` and `PCC_IRON` to `"PCC Optics"` and `"PCC Irons"`. `DivisionConverter` stores that name
in the `division` column of `match_competitor`, `shooter_log_competitor` and `shooter_log_overall` (all `nullable = false`) and reads it back with `Division.fromName(dbData).orElse(null)`, so a row still holding
the old name reads back as `null`. No file under `db/migration/` is added or changed on the branch, although the two earlier renames each
shipped with one: `V11_4_0__make_non_handgun_division_names_unique.sql` rewrote the stored division names, and
`V11_5_0__rename_lady_senior_competitor_category.sql` rewrote the `Lady, Senior` category in the same three tables.
`CHANGELOG.md`'s `[Unreleased]` section flags the `Division` renames as breaking for callers but says nothing about
stored rows, and v13.3.0's Known Issues already records the same symptom for the `Manual Action Contemporary Division`
and `Manual Action Bolt Division` values ("not migrated and read back as `null`").

**Why it matters:** Every existing match competitor, shooter-log competitor and overall row would carry an unreadable
division after the upgrade. Because `MatchCompetitor.division` is now `@NotNull`,
`IpscMatchCompetitorServiceImpl.toResponse` rejects such a row with a `ValidationException`, so reading, patching or
listing existing entries fails rather than degrading quietly. The earlier renames show the project treats this as a
migration it ships with the rename, not a manual clean-up.

**Proposed improvement:** Add a Flyway migration (the next `V14_x_0` version, per
`documentation/recommendations/flyway-migration-versioning.md`) that strips the trailing " Division" from the stored
`division` in the three tables and maps `PCC Optic Division` and `PCC Iron Division` to `PCC Optics` and `PCC Irons`;
`Shotgun Semi Division` becomes `Shotgun Semi`. Add the row to that document's Current State table and a
`CHANGELOG.md` `Database` entry. If the rename is deliberately shipped without one, record that in the Known Issues
instead of leaving it implicit.

**Outcome:** Done as proposed in v14.0.0. `V11_7_0__drop_division_suffix_from_division_names.sql` rewrites the stored
`division` in `match_competitor`, `shooter_log_competitor` and `shooter_log_overall`: `PCC Optic Division` and
`PCC Iron Division` become `PCC Optics` and `PCC Irons`, and any other value ending in " Division" loses the suffix
(so `Shotgun Semi Division` becomes `Shotgun Semi`). A value starting with `Manual Action`, a division that no longer
exists, is left as it was. The migration is listed in `flyway-migration-versioning.md`'s Current State table and in
`CHANGELOG.md`'s `[Unreleased]` `Database` entries. It has not been run against a copy of production data.

#### 39. `ClubIdentifier.code` and `ClubIdentifier.fromCode` are used only by tests — ✅ Closed in v14.0.0

**Evidence:** Grepping `src/main` for `fromCode` and `getCode` finds `ClubIdentifier.fromCode` only at its own
declaration (`ClubIdentifier.java:111`), and its only caller is `ClubIdentifierTest` (nine tests). The `code` field it
searches (`"C SOSC"`, `"B HPSC"`, `"A PMPSC"`, `"U VISITOR"`) is read nowhere else. The `feature/qodana` branch removed
the same pattern from `Division`, `CompetitorCategory`, `FirearmType` and `PowerFactor` (see Gap #38's Progress), which
leaves `ClubIdentifier` as the one enum that still carries it; `fromAbbreviation`, in contrast, is used by
`IpscConstants`, `ClubIdentifierConverter` and `MatchCompetitorMapper`. `AGENTS.md`'s Test Conventions also give
`// fromCode()` as an example test-group heading, "matching the style already used in `FirearmTypeTest`", although
`FirearmTypeTest` no longer has one. The scan was name-based, so confirm with the IDE's find-usages before deleting.

**Why it matters:** The same shape as Gaps #37 and #38: inert code a reader assumes is part of the production
behaviour, kept alive only by tests that exercise it, and with a public API to maintain. The four codes were also
changed on this branch, so someone is evidently maintaining values that nothing reads.

**Proposed improvement:** Decide whether a caller for the code is coming. If not, remove `ClubIdentifier.code` and
`fromCode` together with their tests, and change `AGENTS.md`'s example heading to one that still exists (for example
`// fromName()`); if so, record the planned caller here.

**Progress:** `ClubIdentifier.fromCode` now has production callers, so the first half of the Proposed improvement —
recording a planned caller — is met by keeping it. The `feature/match-competitor` branch resolves a club by its
identifier code in three places: `IpscEntityClubServiceImpl.findByCodeOrAbbreviation` (and so `MatchMapper.resolveClub`
and `CompetitorMapper.resolveHomeClub`, through `findByCodeOrAbbreviationWithDefault`) and
`MatchCompetitorMapper.resolveMatchClub`/`populateResolvableFields`. `AGENTS.md`'s Test Conventions example heading is
still `// fromCode()`, "matching the style already used in `FirearmTypeTest`", and `FirearmTypeTest` still has no such
group (`ClubIdentifierTest` does). The gap closes once that example names a heading that exists in the cited test
classes.

**Outcome:** Done as proposed in v14.0.0, taking the keep option. `ClubIdentifier.code` and `fromCode` stay, because
the club lookups by identifier code are their caller (see Progress above), and `ClubIdentifierTest` keeps its
`fromCode` tests. `AGENTS.md`'s Test Conventions example heading is now `// fromName()`, which `FirearmTypeTest`,
`CompetitorCategoryTest` and the other enum tests do use.

#### 38. Eight utility and enum methods and `SystemConstants.DEFAULT_SCALE` are used only by tests — ✅ Closed in v14.0.0

**Evidence:** Grepping `src/main` for each name finds only its own declaration, while each has a test class exercising
it: `NumberUtil.calculatePercentage`, `NumberUtil.calculateSum` and `NumberUtil.formatBigDecimal`,
`DateUtil.formatDate` and `DateUtil.formatDateTime`, `StringUtil.formatStringWithNamedParameters`,
`ValueUtil.nullAsZeroBigDecimal` and `Division.fromAbbreviationOrName`. `SystemConstants.DEFAULT_SCALE` is in the same
position: the `feature/qodana` branch gave `NumberUtil.calculatePercentage` and `calculateSum` a `scale` parameter, so
nothing in `src/main` reads the constant any more, yet its Javadoc still says it is the scale "`NumberUtil`'s
calculations round/format to by default". `ARCHITECTURE.md` (the `utils/` table) describes `NumberUtil` as "Numeric
parsing and formatting helpers", though it has no parsing method. The scan was name-based, so each result should be
confirmed with the IDE's find-usages before anything is deleted.

**Why it matters:** The same shape as Gaps #9 and #37: inert code that a reader assumes is part of the production
behaviour. Passing coverage hides it, because the tests keep these methods "used", and each one is a public API that
has to be kept working and documented without delivering any behaviour. The stale `DEFAULT_SCALE` Javadoc already
misdescribes the code.

**Proposed improvement:** Decide per method whether a caller is coming (the scoring layer in Gap #6 would use the
percentage and sum helpers) or whether it should be removed together with its tests. Delete what has no planned
caller, correct the `DEFAULT_SCALE` Javadoc (or remove the constant) either way, and correct `ARCHITECTURE.md`'s
`NumberUtil` description to match whatever remains.

**Progress:** `Division.fromAbbreviationOrName` is gone: the `feature/qodana` branch removed it together with its unit
tests when it removed `Division`'s `abbreviation` and `code` fields, and with it `Division.fromAbbreviation` and
`fromCode`, `CompetitorCategory.fromCode`, `FirearmType.fromCode` and `PowerFactor.fromAbbreviation`, which only tests
called as well. So one of the eight methods listed in the Evidence is resolved. The other seven (`NumberUtil`'s three,
`DateUtil`'s two, `StringUtil.formatStringWithNamedParameters` and `ValueUtil.nullAsZeroBigDecimal`) are still called
only by tests, `SystemConstants.DEFAULT_SCALE` is still unread in `src/main`, and `ARCHITECTURE.md`'s `NumberUtil`
description is unchanged. The gap closes once each remaining method is either given a production caller or removed
with its tests, the `DEFAULT_SCALE` Javadoc is corrected (or the constant removed) and the `NumberUtil` description
matches the class.

**Outcome:** Done as proposed in v14.0.0, removing all seven methods rather than waiting on a caller. `NumberUtil` and
`DateUtil` had nothing left once their five methods went, so both classes are deleted with `NumberUtilTest` and
`DateUtilTest`. `StringUtil.formatStringWithNamedParameters` and `ValueUtil.nullAsZeroBigDecimal` are removed with
their tests, and `SystemConstants.DEFAULT_SCALE` is removed with its Javadoc reference to `NumberUtil`.
`ARCHITECTURE.md`'s `utils/` table no longer lists the two deleted classes, and `AGENTS.md`'s example of a `final`
utility class now names `ValueUtil`. If the scoring layer (Gap #6) needs percentage or sum helpers it can add them with their first caller.

#### 41. v15.0.0 reinstated four score-scale constants and `NumberUtil.calculateSum` with no production caller — ✅ Closed in v16.1.0

**Evidence:** `constants/IpscConstants.java` again declares `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE` and `TIME_SCALE`
(lines 59–63), and its Javadoc says they are "not currently referenced by any code"; grepping `src/` finds only their
declarations. `SystemConstants.DEFAULT_SCALE` (line 23) is read only by `NumberUtilTest`, and
`NumberUtil.calculateSum` (`utils/NumberUtil.java:66`) is called only by its own tests — the production callers use
`calculatePercentage` (`IpscShooterResultServiceImpl`) and `formatBigDecimal` (`ShooterResultResponse`) alone.
`CHANGELOG.md` records v15.0.0 reinstating `NumberUtil` and `DEFAULT_SCALE`, and adding the scale constants, after
Gaps #37 and #38 removed exactly these as inert; only `PERCENTAGE_SCALE` has a caller this time.

**Why it matters:** The same shape as Gaps #9, #37 and #38: inert groundwork that signals a rounding rule nothing
applies, kept "used" by tests that hide it from the coverage gate. The two gaps closed these by removal, so
reinstating them without callers repeats the drift, and `DEFAULT_SCALE` is not even the scale the callers pass.

**Proposed improvement:** Either give each a production caller (the scoring layer in Gap #6 is the likely one, using
`calculateSum` and the three scales) or remove `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE`, `TIME_SCALE`, `DEFAULT_SCALE`
and `calculateSum` with its tests, as Gaps #37 and #38 did, resolving the "Not currently referenced" Javadoc either
way.

**Outcome:** Done as proposed, by removal rather than waiting on a caller — the choice Gaps #37 and #38 made. `IpscConstants.MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE` and `TIME_SCALE` are removed, along with the "not currently referenced" Javadoc on the first, so `PERCENTAGE_SCALE`, the one scale with a caller, is the only one left. `SystemConstants.DEFAULT_SCALE` and `NumberUtil.calculateSum` are removed with the `calculateSum` tests, and `NumberUtilTest`'s `calculatePercentage` tests now use a local scale. `NumberUtil` keeps `calculatePercentage` and `formatBigDecimal`, which production code calls. If the scoring layer (Gap #6) needs a sum helper or another scale it can add one with its first caller.

#### 6. Match scoring / shooter-log service and controller layer are not yet built — ✅ Closed in v16.1.0

**Evidence:** `ARCHITECTURE.md`'s Feature Support table states, "JPA entities and repositories exist for
match/competitor scoring and shooter logs, but the service/controller layer that operates on them is still being
built"; its `repositories/` package comment marks `MatchCompetitor`/`MatchStageCompetitor`/`ShooterLog*` as "not yet
wired"; its Model Layer note calls `MatchOverallScoresRequest`/`MatchStageScoresRequest` "groundwork only — not yet
consumed by any controller". `README.md` and `CONTRIBUTING.md` independently restate the same gap, and
`documentation/history/RELEASE_NOTES_v8.1.0.md`'s Known Issues/Future Enhancements carry it forward from v8.0.0,
explicitly noting that the request DTOs' `@JsonCreator`/required-field fix (closed alongside Gap #1) leaves them
"ready" for wiring. (As of v8.9.0 that `repositories/` comment no longer says "not yet wired": since v8.8.0 the
scoring/shooter-log repositories are injected for the delete-time `existsBy…` checks, but still no service or
controller operates on them, so the gap itself stands. As of v9.0.0 the stage-level half of that list is gone:
`IpscMatchStage`, `MatchStageCompetitor` and their repositories were removed, so the scoring layer now sits on
`MatchCompetitor` and the `ShooterLog*` repositories alone, and the gap still stands.)

**Why it matters:** This is the same shape of gap that closed Gap #1 — JPA/repository layer exists, service/
controller layer doesn't — but for the scoring/shooter-log domain specifically, and it is now the most-repeated
"known gap" across the project's own documentation, yet was not separately tracked here.

**Proposed improvement:** Apply the same phased pattern that closed Gap #1: introduce `MatchScoreService`/
`ShooterLogService` (interface + `impl/` split) over the existing repositories, add controller endpoints backed by
`@SpringBootTest` integration tests, and only then consider cross-entity orchestration (e.g. importing a full
Practiscore results export) once a concrete need reappears. The request DTOs' required-field enforcement is already
fixed (see Gap #1's Outcome), so this gap is scoped to the service/controller layer alone.

**Progress:** The match-competitor half of the scoring layer is built. `IpscMatchCompetitorService` (interface +
`impl/` split, standing in for the proposed `MatchScoreService`) and `IpscMatchCompetitorController` now expose
`/ipsc/match-competitors` endpoints to create, bulk-import from CSV, replace, patch, get and delete a competitor's
entry in a match, over `MatchCompetitorRepository` and the new `TransactionService` match competitor writes, with
Mockito controller tests, mocked-repository service tests and `@SpringBootTest` integration tests. The shooter-log half
is not: `ShooterLog`, `ShooterLogCompetitor` and the new `ShooterLogOverall` entities and their repositories were
reworked, but no `ShooterLogService` or controller operates on them yet. v10.0.0 deepens the match-competitor half
without finishing the gap: a request can identify its competitor by number or name (through new
`CompetitorRepository` finders), `MatchCompetitor` carries the PractiScore-style overall-score columns
(`V10_1_0__add_match_competitor_overall_scores.sql`) and its CSV headers follow a PractiScore export, and the unused
`MatchOverallScoresRequest`/`MatchStageScoresRequest` DTOs quoted in the Evidence above are deleted, so the overall
scores now live on `MatchCompetitor` itself. v15.0.0 adds a calculate-and-read side over a new `ShooterResult`
entity (`V11_10_0__create_shooter_result.sql`, mirroring `ShooterLogCompetitor` but linked to a match):
`IpscShooterResultService` (interface + `impl/` split) and `IpscShooterResultController` expose
`GET /ipsc/shooter-results/matches/{matchId}` and `GET /ipsc/shooter-results`, returning each match with its
results (competitor, category, division and rank and percentage in the log, the percentage formatted as a display
string), over the new `ShooterResultRepository` and `IpscMatchRepository`, with Mockito controller and service tests
and `@SpringBootTest` integration tests. `POST /ipsc/shooter-results/matches/{matchId}`
calculates a match's `ShooterResult` rows through `calculateMatchShooterResult`, ranking its competitors by match
points within their firearm type, division and competitor category (none being a group of its own) and setting each percentage relative to the group winner, and saves
them in one transaction through the new `TransactionService.saveShooterResults`. It recalculates only when the
results are out of date — a competitor has no result yet, or the match or a competitor was updated at least five
minutes after the oldest result was calculated — and otherwise returns the current results. v15.0.0 also drops
`overallRanking` and `clubRanking` from `MatchCompetitor` (`V11_8_0`) and renames the shooter-log `points` to
`percentageInLog` (`V11_9_0`). It still does not add a shooter-log service or controller. The gap closes once a
shooter-log service and controller exist, and the docs drop their "still being built" language.

The work on `feature/drop-shooter-log-competitor` narrows the shooter-log half further without finishing it:
`ShooterLogCompetitor`, its repository and the `shooter_log_competitor` table (`V11_12_0`) are removed, since
`ShooterResult` now carries each competitor's rank and percentage, so the shooter-log layer a future service would
operate on is `ShooterLog` and `ShooterLogOverall` alone, and the two delete-time `existsBy…` checks that used it are
gone. Still no shooter-log service or controller exists, so the gap stands.

**Outcome:** Done differently from the proposal: the shooter-log half is `IpscShooterLogOverallService` (interface +
`impl/` split) and `IpscShooterLogOverallController`, not a general `ShooterLogService`.
`/ipsc/shooter-log-overall-results` calculates a shooter log's overall results (`POST /logs/{shooterLogId}`) and reads
them for one log or for every log, over `ShooterLogRepository`, `ShooterLogOverallRepository` and
`ShooterResultRepository`, with Mockito controller and service tests and `@SpringBootTest` integration tests. A
competitor's overall percentage is the average of their best `IpscConstants.SHOOTER_LOG_BEST_MATCHES` (four) match
percentages in the log, ranked within their division and competitor category. `ARCHITECTURE.md`, `README.md` and
`CONTRIBUTING.md` no longer say the layer is still being built. What remains is creating the shooter logs themselves
through the API, which Gap #42 tracks.

#### 42. Nothing creates a shooter log or links it to matches, so the shooter log overall endpoints have nothing to run on — ✅ Closed in v16.1.0

**Evidence:** `ShooterLogRepository` is only read: `IpscShooterLogOverallServiceImpl` calls `findByIdWithMatches` and
`findAllWithMatches`, and `IpscMatchServiceImpl.deleteMatch` calls `existsByMatchesId`. A search of `src/main` finds
no `new ShooterLog()` and no `ShooterLogRepository.save`, and no controller or service writes a `ShooterLog`, its
`startDate`/`endDate` or its `shooter_log_match` links. `IpscShooterLogOverallController`
(`/ipsc/shooter-log-overall-results`) calculates and reads overall results only for logs that already exist, so those
rows can currently be inserted only by hand in the database.

**Why it matters:** The same shape as Gap #1 and Gap #6 — an entity and repository exist, and an endpoint operates on
them, but nothing creates the data. A calculate endpoint whose input can't be created through the API is half a
feature, and `deleteMatch`'s "referenced by shooter logs" check guards links nothing can make.

**Proposed improvement:** Apply the pattern that closed Gap #1: introduce `IpscShooterLogService` (interface + `impl/`
split) and `IpscShooterLogController` under `/ipsc/shooter-logs` to create, replace, patch, get and delete a shooter
log, with its start and end dates and the matches it covers set by match ID, writing through `TransactionService` and
backed by Mockito controller and service tests and `@SpringBootTest` integration tests. Deleting a log must decide
what happens to its overall results, rejecting or cascading explicitly rather than surfacing a raw constraint error,
as Gap #12 did for matches and competitors.

**Outcome:** Done as proposed. `IpscShooterLogService` (interface + `impl/` split) and `IpscShooterLogController`
under `/ipsc/shooter-logs` create, replace, patch, get and delete a shooter log, with its start and end dates and the
matches it covers set by match ID, writing through `TransactionService.saveShooterLog` and `deleteShooterLog`, with
Mockito controller and service tests and `@SpringBootTest` integration tests. A request naming a match that does not
exist is refused with a `404`, and deleting a shooter log that has overall results is refused with a `400` rather than
surfacing a raw constraint error, as Gap #12 did for matches and competitors.

#### 43. Shooter results now count only verified competitors, but imports leave `isVerified` unset and no doc states the rule — ✅ Closed in v16.1.1

**Evidence:** `IpscShooterResultServiceImpl.calculateMatchShooterResult` keeps a match competitor only when
`Competitor.isVerified` is `true` and its points are above zero, and `IpscShooterLogOverallServiceImpl` drops results
of unverified competitors the same way (`CHANGELOG.md`'s `[Unreleased]` section records both rules). Nothing sets
`isVerified` for a new competitor: `CompetitorRequest` documents it as "stored as `null` when omitted",
`CompetitorMapper` copies it as given, and the CSV import passes `csvRow.getIsVerified()` through
(`IpscCompetitorServiceImpl`). `V8_7_0__add_competitor_is_verified.sql` marked only the competitors that already
existed as verified, so every competitor created since, without an explicit `isVerified`, is excluded from results
without any message. `README.md`'s IPSC Shooter Results and Shooter Log Overall Results bullets and
`ARCHITECTURE.md`'s Feature Support rows and service table describe ranking "each competitor", and no document
mentions that unverified competitors, and those without points, are left out.

**Why it matters:** The same shape as Gaps #9 and #12: behaviour the code enforces that the documentation doesn't
state, with a data path that cannot satisfy it by default. A newly imported competitor who shot a match has no result
and no error, and the only way to learn why is to read the service. A contributor reading `README.md` or
`ARCHITECTURE.md` would expect every scored competitor to be ranked.

**Proposed improvement:** State the eligibility rules (verified, and points above zero) in `README.md`'s and
`ARCHITECTURE.md`'s shooter result and overall result descriptions. Decide how a competitor becomes verified — a
documented manual step through `PATCH /ipsc/competitors/{id}`, a default on import, or a CSV column the importer
requires — and record the decision in `CONTRIBUTING.md` or `ARCHITECTURE.md`, adding a migration only if existing
unverified competitors should be backfilled as `V8_7_0` did.

**Outcome:** Done as proposed, documenting the rule and the existing manual step rather than changing behaviour:
verification stays a deliberate, never-defaulted flag. `README.md`'s shooter result and overall result bullets and
`ARCHITECTURE.md`'s Feature Support row and service table rows now say that only verified competitors (and, for match
results, those with points above zero) are included. `README.md` and `ARCHITECTURE.md`'s Competitor Bulk CSV Import
Flow record how a competitor becomes verified: by setting `isVerified` (the `IsVerified` CSV column) when it is
created, or through `PUT` or `PATCH /ipsc/competitors/{competitorId}` afterwards, since the bulk import only creates
competitors and cannot verify an existing one. The match competitor import still imports an entry for an unverified
competitor, and both docs say it is only included in results once the competitor is verified and that neither it nor the
match import verifies anyone. No migration was added, so competitors created since `V8_7_0` without `isVerified` stay
excluded until they are marked verified.

#### 44. Javadoc and OpenAPI text still describes shooter results for every competitor, including those now excluded — ✅ Closed in v16.1.1

**Evidence:** `IpscShooterResultServiceImpl.calculateMatchShooterResult` now keeps only verified competitors with
points above zero, and deletes the result of one who no longer qualifies, but the text describing it was not updated.
`IpscShooterResultService` (lines 9, 17 and 24) says it creates or updates a result "for each of the match's
competitors" and that "a competitor without match points gets neither a rank nor a percentage", when such a competitor
now gets no result at all; its recalculation paragraph also omits the new trigger, a stale result.
`IpscShooterResultController` (lines 29, 54, 81 and 104) and `IpscShooterLogOverallController` (lines 56, 84 and 108)
describe "every competitor's" result, and `IpscShooterLogOverallService` (line 18) lists "each competitor with a
shooter result" without the verified condition. These are the descriptions Swagger UI shows to API callers.
Separately, the `A competitor without points is not ranked` note on `IpscShooterResultServiceImpl.rank` (line 234) and
its `getPoints() != null` filter can no longer apply, since the caller already drops those competitors; the filter is
the one branch of that class the tests miss.

**Why it matters:** The same shape as Gap #43, at the API-contract level: behaviour the code enforces that its
published description contradicts. A caller reading the OpenAPI text, or a contributor reading the service interface,
expects a result for every competitor in the match and cannot tell why one is missing. The Javadoc is also now wrong
about a case, a competitor without points, that has a dedicated test.

**Proposed improvement:** Update the Javadoc on `IpscShooterResultService` and `IpscShooterLogOverallService`, and the
`@Operation` descriptions on `IpscShooterResultController` and `IpscShooterLogOverallController`, to say that only
verified competitors, and for match results only those with points above zero, are included, and that a result is
removed when its competitor stops qualifying. Remove the now-unreachable points filter and the "not ranked" note from
`IpscShooterResultServiceImpl.rank`, or keep them with a comment explaining why they stay as a guard.

**Outcome:** Done as proposed. The Javadoc on `IpscShooterResultService` and `IpscShooterLogOverallService` and the
`@Operation` descriptions on `IpscShooterResultController` and `IpscShooterLogOverallController` now say that only
verified competitors, and for match results only those with points above zero, are included, that a result is removed
when its competitor stops qualifying, and that a stale result forces a recalculation; the read endpoints now describe
the calculated or verified competitors' results rather than every competitor's. The unreachable points filter and "not
ranked" note are removed from `IpscShooterResultServiceImpl.rank`, and the winner's points use `orElseThrow` instead
of a null fallback, since `hasPoints` has already excluded competitors without points; `IpscShooterResultServiceImpl`
now has no missed branches.

#### 45. A shooter log's dates were enforced only when the log was written, so a rescheduled match slipped outside them — ✅ Closed in v16.1.2

**Evidence:** `IpscShooterLogServiceImpl.validateMatchesWithinDates` refused a match outside a shooter log's start and
end dates, but only while the log itself was created, replaced or patched. Nothing re-checked it afterwards:
`IpscMatchServiceImpl.updateMatch` and `patchMatch` moved a match to any date, and
`IpscShooterLogOverallServiceImpl.calculateShooterLogOverall` counted every match the log covered whatever its date. A
match rescheduled after it was added to a log was therefore still counted in that log's overall results, which no
document describes as allowed. `isUpToDate` also ignored a match's own `dateUpdated`, so moving a match within the log
could change which of a competitor's matches is the most recent without the overall results being recalculated.

**Why it matters:** The same shape as Gap #43: a rule the code enforces on one path and the documentation presents as
always holding. A log's dates are the one thing that defines which matches belong to it, and a match could be moved
out of step with them without any error, leaving overall results that covered matches outside the log's period.

**Proposed improvement:** Apply the same date rule everywhere it matters: refuse a calculation for a log with a match
outside its dates, refuse rescheduling a match outside the dates of a log that covers it, and treat a match updated
after the overall results were calculated as making them out of date. Share one helper between the three checks so
they cannot drift, and state the rule in `README.md`, `ARCHITECTURE.md` and the OpenAPI descriptions.

**Outcome:** Done as proposed. `ShooterLogHelpers.validateMatchesWithinDates` and `isWithinDates` hold the rule once,
used by `IpscShooterLogServiceImpl` when a log is written, by
`IpscShooterLogOverallServiceImpl.calculateShooterLogOverall`, which now throws a `400` for a log with a match outside
its dates, and by `IpscMatchServiceImpl.updateMatch` and `patchMatch`, which refuse moving a match to another day
outside the dates of a log that covers it, found through the new `ShooterLogRepository.findAllByMatchesId`. A log already out of step does not block edits that leave its match on
the same day. A match updated after the overall results were calculated now marks them out of date. `README.md`,
`ARCHITECTURE.md` and the service, controller and OpenAPI text describe the rule and its `400` responses.

#### 46. Verifying competitors takes one request each, and a match competitor import gives no sign that a row is left out of results — ✅ Closed in v16.2.0

**Evidence:** Gap #43 documented that only verified competitors count in shooter results and shooter log overall
results, and that the only way to verify one is `PUT` or `PATCH /ipsc/competitors/{competitorId}`. That is one request
per competitor, so verifying the competitors of an imported match or of a whole club meant as many calls as there were
competitors, each its own transaction. The match competitor import still imported a row for an unverified competitor
with an empty `message`, the same as a row that would be counted, so `MatchCompetitorBulkResponse` gave no sign that
the entry would be left out of results until the competitor was verified; `README.md` and `ARCHITECTURE.md` could only
say so in prose.

**Why it matters:** The same shape as Gap #43, one step on: the rule is documented, but the workflow it forces is
awkward and its consequence is still silent at the moment it happens. A caller importing a match's competitors sees
every row succeed and finds out only from the results that some are missing.

**Proposed improvement:** Add an endpoint that verifies several competitors from a list of their IDs in one
transaction, reporting an unknown ID in its own result instead of failing the others, and give the match competitor
import row a message when its competitor is not verified, keeping the row imported. Describe both in `README.md`,
`ARCHITECTURE.md` and the OpenAPI text.

**Outcome:** Done as proposed. `POST /ipsc/competitors/verify` (`IpscCompetitorController.verifyCompetitors`) takes a
`CompetitorVerifyRequest` of competitor IDs and `IpscCompetitorService.verifyCompetitors` verifies every competitor
that exists in a single transaction through `TransactionService.saveCompetitors`, leaving one that is already verified
as it is, and returns one `CompetitorVerifyResponse` per distinct ID, with an unknown ID reported in its own result.
`CompetitorRepository.findAllByIdInWithHomeClubAndEmailAddresses` loads them in one query. A match competitor import
row whose competitor is not verified is still imported, but its result now carries a message saying the entry is left
out of shooter results until the competitor is verified. `README.md`, `ARCHITECTURE.md` and the controller OpenAPI
text describe both, and the match competitor and match imports still never verify anyone.

#### 47. Shooter logs can only be created one at a time, unlike the other bulk-imported records — ✅ Closed in v16.3.0

**Evidence:** Competitors, matches and match competitors each have a `POST /bulk` CSV import that reports every row on
its own, but `IpscShooterLogController` had only `POST /ipsc/shooter-logs`, which creates one log. The v16.1.2 and
v16.2.0 `RELEASE_NOTES.md` Known Issues both say "Shooter logs can only be created one at a time; there is no bulk
import for them", and their Future Enhancements propose one "if creating them one by one proves slow". No gap tracked
it, so the goal was stated twice and had no number.

**Why it matters:** The same shape as Gap #8: a bulk-import pattern the other domains share, missing from the
one that was built last. Loading a season's logs meant one request per log, each carrying its match IDs, with no
per-row report of what failed.

**Proposed improvement:** Add `POST /ipsc/shooter-logs/bulk`, taking `text/plain` CSV with `StartDate`, `EndDate` and
`MatchIds` columns, and create each row through the existing `createShooterLog` so it gets the same checks as a single
log. Report a failed row with the values it supplied and the reason, still create the rest, and answer `422` only when
every row failed. Document it in `README.md` and `ARCHITECTURE.md`.

**Outcome:** Done as proposed. `IpscShooterLogController.createShooterLogs` serves `POST /ipsc/shooter-logs/bulk` and
`IpscShooterLogService.createShooterLogs` reads the CSV through `ShooterLogRequestCsvMixIn` and creates each row through
`createShooterLog`, each in its own transaction, so a row needs both dates, an end not before the start and existing
matches scheduled within its dates. A failed row comes back as a `ShooterLogBulkResponse` carrying a `ShooterLogRow` of
the values it supplied, in a `ShooterLogBulkResponseHolder`; the endpoint answers `201` if any row was created and `422`
if every row failed. `ShooterLogRequest.validate` now rejects a null match ID with a `400` rather than letting it reach
the repository. `README.md` and `ARCHITECTURE.md` describe the import and show its flow, with Mockito controller and
service tests, a request mix-in test and `@SpringBootTest` integration tests.

#### 48. Existing shooter logs can only be changed one at a time, and the competitor import cannot verify one that already exists — ✅ Closed in v16.4.0

**Evidence:** Gap #47 added `POST /ipsc/shooter-logs/bulk`, but an existing log could still be replaced or patched
only through `PUT` and `PATCH /ipsc/shooter-logs/{shooterLogId}`, one request per log. The v16.3.0 `RELEASE_NOTES.md`
Known Issues say "The shooter log import only creates logs; there is no way to add matches to, or update, an existing
log in bulk", and its Future Enhancements propose updating existing logs from CSV "if loading a season by hand proves
slow". The same Known Issues say the bulk competitor import "only creates competitors, so it cannot verify one that
already exists". A competitor row whose club number was already stored hit the unique `club_number` column instead. No
gap tracked either limit, so both were stated and had no number.

**Why it matters:** The same shape as Gap #47, one step on: the bulk import creates records, but correcting them
afterwards, a log's dates or matches or a competitor loaded earlier, meant one request per record or a re-import that
the database rejected. A season's logs could be loaded in one request and not fixed in one.

**Proposed improvement:** Add `PUT` and `PATCH /ipsc/shooter-logs/bulk`, taking `text/plain` CSV with a `ShooterLogId`
column beside the create columns, and apply each row through `updateShooterLog` or `patchShooterLog`, reporting a
failed row with the values it supplied and answering `422` only when every row failed. Let a bulk competitor row whose
club number is an existing competitor's update and verify that competitor instead of creating another, and report each
row.

**Outcome:** Done, with two differences from the proposal. `IpscShooterLogController.updateShooterLogs` and
`patchShooterLogs` serve `PUT` and `PATCH /ipsc/shooter-logs/bulk`, reading each row as a `ShooterLogBulkRequest`
through `ShooterLogBulkRequestCsvMixIn` and applying it through `updateShooterLog` or `patchShooterLog` in its own
transaction; a row without a `ShooterLogId`, or naming an unknown log, is reported with the values it supplied, and
the endpoints answer `200`, or `422` if every row failed. In a bulk `PATCH` an empty column leaves that field
unchanged, so a non-empty `MatchIds` replaces the log's matches, `AddMatchIds` and `RemoveMatchIds` add and remove
matches without restating the rest (as `addMatchIds` and `removeMatchIds` do on `ShooterLogPatchRequest`), and
clearing them all takes a bulk `PUT`. `IpscCompetitorServiceImpl.createCompetitors` now matches a row only on its club
number, the one unique identifier, through `CompetitorRepository.findByClubNumber`: neither an ID number nor a full
name can tell two people apart, so a row without a club number always creates a competitor. A matched competitor takes
the row's data and is marked verified, and `CompetitorBulkResponseHolder.results` carries a `CompetitorBulkResponse` for
every row. `ARCHITECTURE.md` describes both, with Mockito controller tests, a mix-in test and `@SpringBootTest`
integration tests.

#### 49. A match outside a covering shooter log's dates is reported only when the log is calculated or the match moves day — ✅ Closed in v16.4.0

**Evidence:** Gap #45 made `IpscShooterLogOverallServiceImpl.calculateShooterLogOverall` refuse a log with a match
outside its dates, and `IpscMatchServiceImpl.updateMatch` and `patchMatch` refuse moving a match to another day
outside them. A match already out of step, and edited without changing its day, was reported nowhere, and reading it
through `GET /ipsc/matches` gave no sign of the conflict. The v16.3.0 `RELEASE_NOTES.md` Known Issues say such a log
"is only caught when its overall results are calculated, or when the match moves to another day; it is not reported
when either date is left alone", and its Future Enhancements propose reporting it "when it is read, not only when the
log is calculated". No gap tracked it.

**Why it matters:** The same shape as Gaps #45 and #46: a rule the code enforces on some paths, whose violation stays
silent where people look. A match could sit outside a log's dates for as long as nobody calculated that log, and the
calculation then failed with a `400` the match's own endpoints had given no warning of.

**Proposed improvement:** Report the conflict in the match's own response when it is read and when it is edited
without changing its day, without refusing either, so the match stays readable and fixable and an unrelated edit is
not blocked. Reuse the date check the calculation and the reschedule already share, so the three cannot drift.

**Outcome:** Done as proposed. `MatchResponse.warnings` lists the problems found with a match and is left out of the
JSON when empty. `IpscMatchServiceImpl.getMatch` fills it from `ShooterLogRepository.findAllByMatchesId`, and
`getAllMatches` from one `findAllWithMatches` query rather than one per match; `updateMatch` and `patchMatch` fill it
when the match stays on the same day, and still refuse a move to another day outside a covering log's dates.
`ShooterLogHelpers.describeOutsideDates` builds the message from the same `isWithinDates` check, with Mockito service
tests. `README.md`, `ARCHITECTURE.md` and the match controller and service OpenAPI text and Javadoc describe the
warnings.

#### 50. `flyway-mysql` was pinned a major above `flyway-core` and the Maven plugin, mixing two Flyway majors — ✅ Closed in v16.4.0

**Evidence:** `pom.xml` pinned the runtime dependency `org.flywaydb:flyway-mysql` to `13.7.0`, while Spring Boot 4.1.2
manages `flyway.version` at `12.4.0` and so forces `flyway-core`, which `spring-boot-starter-flyway` brings in, to
`12.4.0`. The `flyway-maven-plugin`'s own `flyway-mysql` dependency already used `${flyway.version}`, with a comment
saying "A hand-pinned version drifts: Dependabot bumped it to 13.7.0 against the 12.4.0 plugin, mixing two Flyway
majors", yet the runtime dependency kept the hand-pinned `13.7.0` that the comment warns against. The v16.3.0
`RELEASE_NOTES.md` Known Issues list the pin only as one of several overrides "set above Spring Boot's managed
versions", and the Ongoing roadmap row asks for them to be re-checked each release, so nothing tracked the mismatch
itself.

**Why it matters:** The same shape as Gaps #5 and #26: a hand-set pin that nothing flags. Flyway's modules are
released together, so a MySQL module from one major beside a core from another can disagree on internal APIs. The
`test` profile bypasses Flyway on H2, so the one path that runs the MySQL migrations is the one no test exercises, and
a break there would only show at deployment.

**Proposed improvement:** Drop the `flyway-mysql` version so it takes the one Spring Boot manages, as the Maven
plugin's copy already does, confirm with `dependency:tree` that core, the MySQL module and the plugin share one
version, and run the migrations once against a MySQL database before release.

**Outcome:** Done as proposed. `flyway-mysql` no longer carries a `<version>`, so it takes the `12.4.0` Spring Boot
manages, and `dependency:tree` shows it and `flyway-core` both at `12.4.0`, the same as the Maven plugin. A temporary
`@SpringBootTest` with Flyway enabled, run through the application's own classpath against a throwaway `mysql:8.4`
container (8.4.11), applied all 38 migrations from `7.0.0` to `11.12.0` with none pending or failed, on `flyway-core`
and `flyway-mysql` `12.4.0`; the test and the container were removed afterwards, so at that point nothing in the
repository ran the migrations against MySQL; the `migrations` job in `build.yml` and `FlywayMysqlMigrationTest` now
run them against MySQL 8.4 on every push and pull request, while the `test` profile still bypasses Flyway on H2.

#### 51. The competitor and match bulk imports now save row by row, but `ARCHITECTURE.md` still describes them as all-or-nothing — ✅ Closed in v17.0.0

**Evidence:** `IpscCompetitorServiceImpl.createCompetitors` and `IpscMatchServiceImpl.createMatches` now build and save
each CSV row on its own, through `TransactionService.saveCompetitor` and `saveMatch`, and report a row that is missing
a field, names an unknown club or conflicts with an existing record as `success: false` while the other rows are still
imported (`CHANGELOG.md`'s `[Unreleased]` entries "bulk competitor import reports failed rows" and "bulk match import
reports failed rows"). `ARCHITECTURE.md` still says the opposite in four places: line 205 ("saving all rows in one
transaction so a bad row leaves none persisted"), lines 422–423 and 452–453, where the Competitor and Match flow
diagrams show `TransactionService.saveCompetitors` and `saveMatches` "saves every row in one transaction — a bad row
fails before anything is saved", and line 211, which says `TransactionService` commits "each bulk import as a whole".
The Competitor flow's last step on line 424 also still names `CompetitorResponseHolder`, now
`CompetitorBulkResponseHolder`, and neither flow says the response carries a result for every row, as the Match
Competitor and Shooter Log flows do.

**Why it matters:** The same shape as Gaps #21 and #35: data-flow documentation that predates the code it describes.
A contributor who reads it expects a bad row to roll the whole import back, and a client built from it would treat a
`201` as "every row was saved" when it now only means the CSV was read. With the change, all four bulk flows report per
row, so the page that is meant to show their shared shape now shows two of them wrongly.

**Proposed improvement:** Rewrite the sentence on line 205 and the one on line 211, and change both diagrams to show
each row saved through `TransactionService.saveCompetitor` and `saveMatch` with a failed row reported and skipped, and
to end in `CompetitorBulkResponseHolder (one CompetitorBulkResponse per row)` and `MatchBulkResponseHolder (one
MatchBulkResponse per row)`, as the other two flows already do.

**Outcome:** Done as proposed. `ARCHITECTURE.md`'s sentence on the two bulk imports now says each row is saved in its
own transaction and a row that fails is reported with the values it supplied and skipped while the others are still
saved, and the `TransactionService` sentence says it commits "each row of a bulk import" in its own transaction. The
Competitor and Match Bulk CSV Import Flow diagrams now run `for each row, on its own` through
`TransactionService.saveCompetitor` and `saveMatch`, the Competitor one noting that a club number an earlier row of the
file already imported is refused, and end in `CompetitorBulkResponseHolder (one CompetitorBulkResponse per row)` and
`MatchBulkResponseHolder (one MatchBulkResponse per row)`, as the Match Competitor and Shooter Log flows do.

#### 52. `TransactionService.saveMatches`, `saveMatchCompetitors` and `saveShooterResults` have no production caller — ✅ Closed in v17.0.0

**Evidence:** Grepping `src/main` for each name finds only its declaration in `TransactionService` and its
implementation in `TransactionServiceImpl`. `saveMatches` lost its last caller when `IpscMatchServiceImpl.createMatches`
moved to saving each row through `saveMatch`; `saveMatchCompetitors` and `saveShooterResults` have none either, as
`IpscMatchCompetitorServiceImpl` saves each row through `saveMatchCompetitor` and `IpscShooterResultServiceImpl`
replaces a match's results through `replaceShooterResults`. Only tests call them: `TransactionServiceTest` for all three
and `TransactionServiceIntegrationTest` for `saveMatches`. `CHANGELOG.md` records `saveShooterResults` as new in
v16.1.0 and describes it in its own Javadoc as the way a calculation saves its results, which `replaceShooterResults`
now does. `saveCompetitors` is not affected, as `IpscCompetitorServiceImpl.verifyCompetitors` still calls it.

**Why it matters:** The same shape as Gaps #38, #39 and #41: public methods that only tests call, so the coverage gate
reports them as exercised while nothing in the application can reach them. Each is also a documented guarantee ("either
every one is saved or none") that no code relies on, and `TransactionService` is the interface the `AGENTS.md` test
tiers treat as the one place every write is committed.

**Proposed improvement:** Remove the three methods from `TransactionService` and `TransactionServiceImpl`, with their
tests in `TransactionServiceTest` and `TransactionServiceIntegrationTest`, and correct the `TransactionService` row of
`ARCHITECTURE.md`'s service table if it still lists them. If a bulk import returns to all-or-nothing, restore the
matching batch method with its first caller instead.

**Outcome:** Done as proposed, by removal. `saveMatches`, `saveMatchCompetitors` and `saveShooterResults` are removed
from `TransactionService` and `TransactionServiceImpl`, with their six tests in `TransactionServiceTest` and
`TransactionServiceIntegrationTest`; `saveMatch`, `saveMatchCompetitor`, `saveCompetitors` and `replaceShooterResults`,
which production code calls, stay. A search of `src` finds no reference to the three names, `ARCHITECTURE.md` had
already stopped naming `saveMatches` when Gap #51 was closed, and a coverage build passes with 1,601 tests, 99.23% line
and 100% branch coverage. If a bulk import returns to all-or-nothing, it can add the matching batch method with its
first caller.

#### 53. The OpenAPI document and Swagger UI are now off by default, but three docs still present them as always available — ✅ Closed in v18.0.0

**Evidence:** `application.properties` now sets `springdoc.api-docs.enabled=false` and
`springdoc.swagger-ui.enabled=false`, `application-dev.properties` sets both back to `true`, and
`application-prod.properties` sets neither, so it inherits `false` (`CHANGELOG.md`'s `[Unreleased]` Configuration
entry). Three docs say the opposite without naming a profile: `README.md`'s "🌐 API Documentation" section says the
documentation "is automatically generated using SpringDoc OpenAPI and can be accessed at" the Swagger UI and
`/v3/api-docs` URLs; `AGENTS.md`'s Project Overview lists "API docs: Swagger UI at
`http://localhost:8080/hpsc-web/swagger-ui/index.html`"; and `ARCHITECTURE.md`'s tech-stack table gives "Swagger UI at
`/hpsc-web/swagger-ui/index.html`". `CONTRIBUTING.md` is accurate, as it reaches the docs only after starting the `dev`
profile, but it does not say that no other profile serves them.

**Why it matters:** The same shape as Gaps #27 and #30: documentation promises a setup that the properties files no
longer provide. A contributor who runs the application with no profile, or anyone pointed at a `prod` deployment,
gets a `404` from the URLs the README names, and `RELEASE_NOTES.md` tells clients to regenerate from the OpenAPI
document, which only a `dev` instance now serves.

**Proposed improvement:** In `README.md`, `AGENTS.md` and `ARCHITECTURE.md`, say that the OpenAPI document and Swagger
UI are served only under the `dev` profile, are off by default and in `prod`, and are turned on elsewhere by setting
the two `springdoc` properties to `true`. Add the same sentence to `CONTRIBUTING.md`'s step that starts the `dev`
profile.

**Outcome:** Done as proposed. `README.md`'s API Documentation section, `AGENTS.md`'s Project Overview "API docs"
line and `ARCHITECTURE.md`'s tech-stack row now say the OpenAPI document and Swagger UI are served only under the
`dev` profile, and off by default and under `prod`; `README.md` says how to serve them under another profile, by
setting `springdoc.api-docs.enabled` and `springdoc.swagger-ui.enabled` to `true`, and `CONTRIBUTING.md`'s step that
starts the `dev` profile says the other profiles leave them off unless those properties are set.

#### 54. `ARCHITECTURE.md`'s entity table omits `ShooterLogOverall.matches`, and its relationship sentence is untrue for both many-to-many links — ✅ Closed in v18.0.0

**Evidence:** `ShooterLogOverall` now has a `matches` list, a `@ManyToMany` kept in the `shooter_log_overall_match` join
table (`V11_13_0__create_shooter_log_overall_match.sql`; `CHANGELOG.md`'s `[Unreleased]` entries), recording the best
matches each overall was calculated from, and `ShooterLogOverallResponse` returns them as `matchIds`.
`ARCHITECTURE.md`'s Domain Entities table still lists `ShooterLogOverall` as "Many-to-one → `ShooterLog`,
`Competitor`", and the sentence below it says "Every relationship's owning (child) side declares a
`@ManyToOne`/`@JoinColumn`", which was already untrue for `ShooterLog.matches` (a `@ManyToMany` with a `@JoinTable`)
and now is for two entities. The `IpscShooterLogOverallService` row, and the sentence naming
`ShooterLogOverallResponse`, describe the results without the matches they were calculated from.

**Why it matters:** The same shape as Gaps #21 and #34: architecture documentation that predates the code it describes.
A contributor reading the table would not look for a join table behind an overall, and one deleting a match would not
expect it to be referenced by `shooter_log_overall_match` as well as `shooter_log_match`.

**Proposed improvement:** Add "Many-to-many → `IpscMatch` (through `shooter_log_overall_match`)" to the
`ShooterLogOverall` row, reword the sentence below the table to cover the two `@ManyToMany`/`@JoinTable` links, and
say in the `IpscShooterLogOverallService` row and the `ShooterLogOverallResponse` sentence that an overall records the
matches it was calculated from as `matchIds`.

**Outcome:** Done as proposed. `ARCHITECTURE.md`'s `ShooterLogOverall` row now lists the many-to-many link to
`IpscMatch` through `shooter_log_overall_match`, the sentence below the table says an owning side declares a
`@ManyToOne`/`@JoinColumn` except `ShooterLog.matches` and `ShooterLogOverall.matches`, which are `@ManyToMany` links
kept in the `shooter_log_match` and `shooter_log_overall_match` join tables, the `IpscShooterLogOverallService` row
says the best matches each overall was calculated from are recorded, and the `ShooterLogOverallResponse` sentence
says each overall lists its `matchIds`.

#### 55. The test clean-up left `AGENTS.md`'s 3-tier service rule and `ARCHITECTURE.md`'s test tree describing tests that no longer exist — ✅ Closed in v18.0.0

**Evidence:** `AGENTS.md:437`'s Test Conventions say "All five services (`AwardService`, `ImageService`,
`IpscCompetitorService`, `IpscMatchService`, `TransactionService`) follow this split", the split being an interface
test, a `<Service>ImplTest` for the impl's own helper methods and an integration test. `services/` now declares eleven
service interfaces and `services/impl/` holds eight `ImplTest` classes: `TransactionServiceImplTest` is removed in the
`[Unreleased]` test clean-up (`CHANGELOG.md`'s "Brittle service tests removed" entry), and `IpscShooterLogOverallService`
and `IpscShooterResultService` never had one, so `TransactionService`, which the sentence names, no longer follows it.
`ARCHITECTURE.md:110`'s test tree still lists `exceptions/ # Exception hierarchy unit tests`, but the
`FatalException`, `NonFatalException` and `ValidationException` tests were deleted in the same clean-up as `super(...)`
pass-through, so `src/test/java/za/co/hpsc/web/exceptions/` no longer exists.

**Why it matters:** The same shape as Gaps #20 and #34: test documentation that predates the tests it describes. A
contributor adding a service reads the rule as "every service gets an `ImplTest`" and writes one with nothing to test,
or reads the tree and looks for exception tests. Gap #20 closed when the sentence named every service then in
existence, and it has since fallen behind by six.

**Proposed improvement:** Reword the `AGENTS.md` sentence to say every service has a `<Service>Test` and a
`<Service>IntegrationTest`, and a `<Service>ImplTest` only when its impl has protected or private helper methods, not
declared on the interface, that are worth testing directly; drop the list of five services. Remove the `exceptions/`
line from `ARCHITECTURE.md`'s test tree.

**Outcome:** Done as proposed. `AGENTS.md`'s Test Conventions now say every service has the interface test and the
integration test, and an `ImplTest` only where its impl has helper methods worth testing directly, name
`TransactionService` as one that has none, and no longer list five services; `ARCHITECTURE.md`'s test tree no longer
lists `exceptions/`.

#### 56. `MatchResult` and its `/ipsc/match-results` endpoints are built, but `ARCHITECTURE.md`, `README.md` and the Flyway migration table don't mention them — ✅ Closed in v18.1.0

**Evidence:** The `[Unreleased]` section of `CHANGELOG.md` records the `MatchResult` entity, the
`V11_14_0__create_match_result.sql` migration, `IpscMatchResultController` (`/ipsc/match-results`),
`IpscMatchResultService`, `MatchResultRepository`, `TransactionService.replaceMatchResults` and the
`MatchResultResponse`, `MatchResultMatchResponse` and `MatchResultResponseHolder` response classes, all present under
`src/`. `ARCHITECTURE.md` still lists seven controllers (the table at line 166 stops at
`IpscShooterLogOverallController`), seven entities (the Domain Entities table at line 234 stops at `ShooterResult`) and
six domains in its System Overview, and its `models/ipsc/shooterresult/response/` subsection has no `matchresult`
counterpart. `README.md`'s feature list (line 38) has no match result entry, and
`documentation/recommendations/flyway-migration-versioning.md`'s Current State table stops at
`V11_13_0__create_shooter_log_overall_match.sql`.

**Why it matters:** The same shape as Gaps #34, #51 and #54: the documentation describes the system as it was before
the latest work. A contributor looking for where a match-wide ranking lives, or choosing the next migration number,
reads `ShooterResult` and `V11_13_0` as the latest, and one deleting a match would not know `match_result` now
references it. The release checklist reverse-syncs these files only when a release is cut, so the drift stays until then
unless it is tracked.

**Proposed improvement:** Add `IpscMatchResultController` to `ARCHITECTURE.md`'s controller table, `MatchResult` to
its Domain Entities table (many-to-one → `IpscMatch`, `Competitor`, `MatchCompetitor`, as `ShooterResult`), an
**IPSC Match Results** row to the System Overview, a `models/ipsc/matchresult/response/` subsection and the service and
repository descriptions; add a match result bullet to `README.md`'s feature list; and add the
`V11_14_0__create_match_result.sql` row to the Flyway Current State table once the version it ships in is known.

**Outcome:** Done as proposed. `ARCHITECTURE.md` lists `IpscMatchResultController` and `IpscMatchResultService`, the
`MatchResult` entity, an **IPSC Match Results** domain row and a `models/ipsc/matchresult/response/` subsection, and
names match results among the writes `TransactionService` commits; `README.md`'s feature list has a match result
entry; and the Flyway Current State table lists `V11_14_0__create_match_result.sql` as v18.1.0, the version the
`@since` tags give the new classes.

#### 57. `ARCHITECTURE.md` and `README.md` still say shooter results and overall results are ranked per competitor category, which the ranking no longer does — ✅ Closed in v18.2.0

**Evidence:** `IpscShooterResultServiceImpl` now ranks a match's competitors within their firearm type and division,
and `IpscShooterLogOverallServiceImpl` ranks a shooter log's competitors within their division, both regardless of
competitor category; the `[Unreleased]` section of `CHANGELOG.md` records the change and the Javadoc and OpenAPI text
of both services and controllers were updated with it. `ARCHITECTURE.md` still describes the ranking by category: the
**IPSC Shooter Results** row of its System Overview (line 134) says "ranked results per firearm type, division and
competitor category", and its **Shooter Logs** row (line 136) says "overall rank and percentage per division and
competitor category". `README.md`'s **IPSC Shooter Log Overall Results** bullet (lines 46–47) says "within their
division and competitor category". The category is still stored on every `ShooterResult` and `ShooterLogOverall`, so
a reader has no sign that these sentences are out of date.

**Why it matters:** The same shape as Gaps #34, #51, #54 and #56: the evergreen docs describe the system as it was
before the latest work. A contributor, or a client reading a league table, would expect a junior and a senior in one
division to be ranked separately, when they now share one ranking. The release checklist reverse-syncs these files
only when a release is cut, so the drift stays until then unless it is tracked.

**Proposed improvement:** Reword the two `ARCHITECTURE.md` rows to say shooter results are ranked per firearm type and
division, and overall results per division, and note that competitor category is stored but does not split the
rankings; reword `README.md`'s bullet the same way. Leave `HISTORY.md` and the per-version release notes as they are,
since they record what each version did at the time. Check the Release Checklist's reverse-sync picks the wording up
when the version that ships this change is cut.

**Outcome:** Done as proposed. `ARCHITECTURE.md`'s **IPSC Shooter Results** row says a match's results are ranked per
firearm type and division, its **Shooter Logs** row says overall results are ranked per division, and `README.md`'s
**IPSC Shooter Log Overall Results** bullet says the same, in terms of "any" or "whatever their" competitor category;
none says the category is still stored, which the proposal had also asked for. `HISTORY.md` and the per-version
release notes are unchanged, as they record what each version did at the time.

#### 58. `ARCHITECTURE.md` still says shooter log overall results are calculated from shooter results — ✅ Closed in v18.3.0

**Evidence:** `IpscShooterLogOverallServiceImpl` now calculates a competitor's overall from the `match_competitor` rows
of the log's matches, averaging `MatchCompetitor.percentage`, and no longer reads `shooter_result` or calculates each
match's shooter results first; it recalculates when a match competitor, a match or the log was updated at least five
minutes after the oldest overall was calculated, and counts every competitor with points above zero whether or not they
are verified. The **Shooter Logs** row of `ARCHITECTURE.md`'s System Overview (line 136) still said the overall rank and
percentage are calculated "from the log's matches' shooter results". Its service table (line 198), the Javadoc and
OpenAPI text of the service and controller, and the `[Unreleased]` section of `CHANGELOG.md` already described the new
behaviour.

**Why it matters:** The same shape as Gaps #34, #51, #54, #56 and #57: an evergreen doc describing the system as it was
before the latest work. A contributor would expect a log's overall to need up-to-date shooter results, and would look
in the wrong table when a percentage looks wrong. The release checklist reverse-syncs `ARCHITECTURE.md` only when a
release is cut, so the drift stays until then unless it is tracked.

**Proposed improvement:** Reword the **Shooter Logs** row to say overall results are calculated from the log's matches'
match competitors, not their shooter results. Check `README.md`'s **IPSC Shooter Log Overall Results** bullet and the
Release Checklist's reverse-sync pick the wording up when the version that ships this change is cut.

**Progress:** `ARCHITECTURE.md`'s **Shooter Logs** row now says overall rank and percentage are calculated from the
log's matches' match competitors, and `README.md`'s **IPSC Shooter Log Overall Results** bullet, which names no source,
still reads correctly. Still open: confirm the Release Checklist's reverse-sync carries the wording into the release's
documentation when the version that ships this change is cut, and close the gap in that version.

**Outcome:** Done as proposed in v18.3.0. `ARCHITECTURE.md`'s **Shooter Logs** row says overall results are calculated
from the log's matches' match competitors, not their shooter results, `README.md`'s **IPSC Shooter Log Overall
Results** bullet names no source and needed no change, and the release's reverse-sync found nothing else describing the
overall as built from shooter results.

### 🟡 Partially Completed

A gap moves here when it has at least one **Progress** paragraph (per
`update-improvement-plan-gaps`'/`sync-improvement-plan-gaps`' "— 🟡 Partially completed in vX.Y.Z" header suffix)
but hasn't yet reached a final **Outcome** — it moves on to ✅ Completed once it does.

*No gaps are currently partially completed.*

### ⚪ Open

*No gaps are currently open.*

---

## 🛤️ Roadmap

| Phase       | Focus                                                                                                                                                                                                                                                                                                                                                                                                      |
|-------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Now**     | No items currently scoped — #58 closed in v18.3.0, #57 closed in v18.2.0, #56 closed in v18.1.0, #53, #54 and #55 closed in v18.0.0, #51 and #52 closed in v17.0.0, #48, #49 and #50 closed in v16.4.0, #47 in v16.3.0, #46 in v16.2.0, #45 in v16.1.2, #43 and #44 in v16.1.1, #6 and #42 in v16.1.0 after the match competitor half shipped in v9.1.0 and grew in v10.0.0 and v15.0.0                                                                                         |
| **Next**    | No items currently scoped — #36 and #37 closed in v12.0.0, #38, #39 and #40 in v14.0.0, #41 in v16.1.0                                                                                                                                                                                                                                                                                                     |
| **Later**   | No items currently scoped — #23 (not applicable) and #24 closed in v8.9.0                                                                                                                                                                                                                                                                                                                                  |
| **Ongoing** | #5's overrides are gone as of v8.1.1, but `tomcat.version` was pinned from v8.3.1 until v16.0.0 (#26, closed) and is pinned again from v18.2.0 for a vulnerability in the version Spring Boot manages, and `asm.version` from v15.0.0 until `json-smart` was excluded from the test classpath, and `flyway-mysql` until v16.4.0 (#50, closed), and `logback.version` is set above the 1.6.6 Spring Boot 4.2.0 manages, while `h2.version` and the pinned `mysql-connector-j` version were dropped in v18.3.0 once the parent managed the versions they pinned; re-check each release whether the parent's managed version has caught up, and drop any override that has become redundant per the Release Checklist |

---

## ☑️ Success Criteria

- ✅ Met in v8.0.0: `IpscCompetitorController`/`IpscMatchController` expose real, tested endpoints backed by the
  existing entity/repository layer, closing the gap named identically in `README.md`, `ARCHITECTURE.md` and
  `CLAUDE.md`.
- ✅ Met in v8.3.1: `.github/workflows/build.yml` runs `./mvnw verify -Pcoverage` automatically on push/PR to
  `develop`/`main`; `ARCHITECTURE.md`'s CI/CD & Quality Gates table has dropped the "locally / by reviewers" caveat
  on the `Build & Tests` row.
- ✅ Met in v8.4.0: a 97%-minimum JaCoCo `check` rule (raised from 51% to 86% in v8.3.1, then to 97% here, once the
  86% floor was confirmed holding cleanly in CI) fails CI on a real regression, and the floor now sits genuinely
  near the ~98.16%/98.94% actual baseline rather than merely below it.
- ✅ Met in v8.2.0 (as not applicable): the `Static Analysis` row is gone from `ARCHITECTURE.md`'s CI/CD & Quality
  Gates table entirely — Qodana was removed rather than made to run automatically, closing Gap #7 the other way
  (superseded in v8.12.0, when Qodana returned as `code_quality.yml` — see Gap #32).
- ✅ Met in v8.3.1: `AwardService`/`ImageService` CSV processing is confirmed intentionally stateless, and
  `README.md`/`ARCHITECTURE.md` now say so explicitly, closing Gap #3's ambiguity between deliberate design and
  oversight.
- ✅ Met in v8.3.0: `IpscMatchController.createMatches`/`IpscMatchService.createMatches` mirror the competitor bulk
  CSV import pattern, closing Gap #8 and removing the last asymmetry between the two CRUD domains' bulk-import
  support.
- ✅ Met in v8.4.0: `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER` is now applied by `IpscMatchServiceImpl.resolveClub`
  when a match's `club` is omitted, closing Gap #9's inert-groundwork-constant gap.
- ✅ Met in v8.5.1: `HISTORY.md`'s "📖 Evolution Overview"/"🎯 Major Milestones" sections now carry a Phase and
  Milestone entry (26/27/28) for every shipped release through v8.5.0, closing Gap #10's backlog.
- ✅ Met in v8.6.2: `HISTORY.md`'s Short-term/Medium-term Future Roadmap lists name only genuinely outstanding work
  under current entity names and version labels, closing Gap #11's drift.
- ✅ Met in v8.8.0: `IpscCompetitorController`/`IpscMatchController` expose tested `DELETE` endpoints that
  refuse records still referenced by scoring or shooter-log rows, making the "CRUD" claims in
  `README.md`/`ARCHITECTURE.md` accurate and closing Gap #12.
- ✅ Met in v8.9.0: `ARCHITECTURE.md`'s CI/CD & Quality Gates table (and `CONTRIBUTING.md`'s summary of
  it) lists every workflow in `.github/workflows/`, including the Claude Code review and assistant workflows,
  closing Gap #13.
- ✅ Met in v8.9.0: `flyway-migration-versioning.md`'s Current State table lists every migration through
  `V7_8_0`, and a new step in "🔢 Choosing the Next Version" keeps it from drifting again, closing Gap #14.
- ✅ Met in v8.9.0: `ARCHITECTURE.md`'s Quality Attributes table and its Persistence Layer section agree on
  cascade/`mappedBy` — both now describe `IpscMatch.stages` as the one cascaded, bidirectional relationship — and its
  database-profiles cross-reference points at `CONTRIBUTING.md`, closing Gap #15.
- ✅ Met in v8.9.0: `CONTRIBUTING.md`'s Running Tests example names a real, existing test method, closing
  Gap #16.
- ✅ Met in v8.9.0: `HISTORY.md`'s Future Roadmap Implications "Recently Completed" log has an entry for
  every shipped release, and the Release Checklist now updates it unconditionally, closing Gap #17.
- ✅ Met in v8.9.0: the tech stack in `README.md`/`ARCHITECTURE.md`/`AGENTS.md` matches the dependencies the code
  actually uses, with no unused dependency left pinned in `pom.xml`, closing Gap #18.
- ✅ Met in v8.9.0: `ARCHITECTURE.md` describes the `converters/` package only as the enum `AttributeConverter`s it
  holds, closing Gap #19.
- ✅ Met in v8.9.0: `AGENTS.md`'s 3-tier test rule names every service, or records `TransactionService` as a deliberate
  exception, closing Gap #20.
- ✅ Met in v8.9.0: `ARCHITECTURE.md`'s data-flow diagrams and repository descriptions show writes committed through
  `TransactionService` and the repositories' real wiring, closing Gap #21.
- ✅ Met in v8.9.0: `AGENTS.md` expands "HPSC" the same way as every other source, closing Gap #22.
- ✅ Met in v8.9.0: existing competitors' `homeClub` is backfilled, or the backfill is explicitly dropped from
  `HISTORY.md`'s roadmap, closing Gap #23.
- ✅ Met in v8.9.0: the domain model's cascade, fetch-join queries and `existsBy…` checks have direct repository/entity
  tests, or `README.md` no longer claims them, closing Gap #24.
- ✅ Met in v8.10.0: entity-level unit tests exist for the domain model's own behaviour (`IpscMatchTest`), and the
  goal is dropped from `HISTORY.md`'s roadmap, closing Gap #25.
- ✅ Met in v8.10.0: `AGENTS.md`, `README.md` and `CONTRIBUTING.md` describe every database profile's connection
  settings as the properties files actually configure them, so the documented no-profile run starts, closing
  Gap #27.
- ✅ Met in v8.10.0: every `<springProfile>` in `logback-spring.xml` matches a documented profile — `staging`
  either removed or backed by its own properties file and `CONTRIBUTING.md` row, closing Gap #28.
- ✅ Met in v8.10.1: `AGENTS.md` and `CONTRIBUTING.md` say how Dependabot security-update PRs are merged, and
  following that keeps every fix on both `main` and `develop`, closing Gap #29.
- ✅ Met in v8.11.0: Flyway runs the migrations at startup in every MySQL profile, as the docs describe, and an
  existing production schema without Flyway's history is baselined rather than rejected, closing Gap #30.
- ✅ Met in v8.11.1: a CI workflow builds the `Dockerfile` on every push/PR to `main`/`develop`, and
  `ARCHITECTURE.md`'s CI/CD & Quality Gates table lists it, closing Gap #31.
- ✅ Met in v8.12.0: `.github/workflows/code_quality.yml` runs Qodana on every GitFlow branch and on PRs into
  `main`/`develop` with a provisioned `QODANA_TOKEN`, `ARCHITECTURE.md`'s CI/CD & Quality Gates table lists it, and this
  plan no longer describes Qodana as removed, closing Gap #32.
- ✅ Met in v16.0.0: `pom.xml` carries no `tomcat.version` override because the Spring Boot parent manages `11.0.26` or
  later itself (4.1.2 manages `11.0.27`), closing Gap #26.
- ✅ Met in v10.0.0: `flyway-migration-versioning.md`'s Current State table has a row for every file in
  `db/migration/`, and the Release Checklist checks it, closing Gap #33.
- ✅ Met in v10.0.0: `ARCHITECTURE.md` no longer names the deleted `models/ipsc/scores/request/` package or calls its
  DTOs groundwork, closing Gap #34.
- ✅ Met in v11.0.0: `ARCHITECTURE.md`'s four bulk CSV import diagrams show `Content-Type: text/plain`, matching
  every `POST /bulk` endpoint, closing Gap #35.
- ✅ Met in v12.0.0: `EntityIpscCompetitorService.findCompetitor` is called by the match competitor service and the
  bulk match competitor import returns `MatchCompetitorBulkResponseHolder` (the renamed `MatchCompetitorResultHolder`),
  closing Gap #36.
- ✅ Met in v12.0.0: `IpscConstants`' `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE`, `TIME_SCALE` and `PERCENTAGE_SCALE`
  are removed rather than left unused, closing Gap #37.
- ✅ Met in v14.0.0: `NumberUtil`, `DateUtil` and the other test-only utility methods, with
  `SystemConstants.DEFAULT_SCALE`, are removed with their tests, and `ARCHITECTURE.md`'s `utils/` table matches the
  classes that remain, closing Gap #38.
- ✅ Met in v14.0.0: `ClubIdentifier.fromCode` is kept for its production callers (the club lookups by code), and
  `AGENTS.md`'s `// fromCode()` example heading is replaced by `// fromName()`, closing Gap #39.
- ✅ Met in v14.0.0: `V11_7_0__drop_division_suffix_from_division_names.sql` rewrites the stored `division` values in
  `match_competitor`, `shooter_log_competitor` and `shooter_log_overall` to the renamed `Division` names, so existing
  rows read back as a division, closing Gap #40.
- ✅ Met in v16.1.0: `IpscConstants`' `MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE` and `TIME_SCALE`,
  `SystemConstants.DEFAULT_SCALE` and `NumberUtil.calculateSum` are removed rather than left unused, closing Gap #41.
- ✅ Met in v16.1.0: `IpscShooterLogOverallController` and `IpscShooterLogOverallService` calculate and
  read a shooter log's overall results, and `ARCHITECTURE.md`, `README.md` and `CONTRIBUTING.md` drop their "still
  being built" language, closing Gap #6.
- ✅ Met in v16.1.0: `IpscShooterLogController` and `IpscShooterLogService` create, replace, patch,
  get and delete shooter logs with the matches they cover, closing Gap #42.
- ✅ Met in v16.1.1: `README.md` and `ARCHITECTURE.md` state that shooter results and overall results include only
  verified competitors with points, and record how a newly created competitor becomes verified, closing Gap #43.
- ✅ Met in v16.1.1: the Javadoc on `IpscShooterResultService` and `IpscShooterLogOverallService` and the `@Operation`
  descriptions on `IpscShooterResultController` and `IpscShooterLogOverallController` state which competitors are
  included in results, closing Gap #44.
- ✅ Met in v16.1.2: a shooter log's calculation refuses a match outside the log's dates, and rescheduling a match
  outside the dates of a log that covers it is refused, closing Gap #45.
- ✅ Met in v16.2.0: `POST /ipsc/competitors/verify` verifies several competitors in one transaction, and a match
  competitor import row for an unverified competitor carries a message saying it is left out of results, closing
  Gap #46.
- ✅ Met in v16.3.0: `POST /ipsc/shooter-logs/bulk` creates shooter logs from CSV, each row on its own and checked as a
  single log is, reporting a failed row with the values it supplied, closing Gap #47.
- ✅ Met in v16.4.0: `PUT` and `PATCH /ipsc/shooter-logs/bulk` replace and update existing shooter logs from CSV, each
  row on its own, and a bulk competitor row whose club number is an existing competitor's updates and verifies it,
  closing Gap #48.
- ✅ Met in v16.4.0: a match outside the dates of a shooter log that covers it is reported in its `warnings` when it is
  read, and when it is edited without changing day, closing Gap #49.
- ✅ Met in v16.4.0: `flyway-mysql` takes the Flyway version Spring Boot manages, so `flyway-core`, the MySQL module
  and the Maven plugin share one version, and all 38 migrations apply to MySQL 8.4 on it, closing Gap #50.
- ✅ Met in v17.0.0: `ARCHITECTURE.md`'s Competitor and Match bulk CSV import flows, and the surrounding sentences,
  describe each row being saved on its own and a failed row being reported, as the code does, closing Gap #51.
- ✅ Met in v17.0.0: `TransactionService` declares no batch save that production code never calls: `saveMatches`,
  `saveMatchCompetitors` and `saveShooterResults` are removed with their tests, closing Gap #52.
- ✅ Met in v18.0.0: `README.md`, `AGENTS.md`, `ARCHITECTURE.md` and `CONTRIBUTING.md` say the OpenAPI document and
  Swagger UI are served only under the `dev` profile, as `application.properties` and `application-dev.properties`
  configure them, closing Gap #53.
- ✅ Met in v18.0.0: `ARCHITECTURE.md`'s Domain Entities table and the sentence below it describe
  `ShooterLogOverall.matches` and the two `@ManyToMany` links, and the service and response descriptions mention an
  overall's `matchIds`, closing Gap #54.
- ✅ Met in v18.0.0: `AGENTS.md`'s 3-tier service test rule matches the `ImplTest` classes that exist, and
  `ARCHITECTURE.md`'s test tree lists only directories that exist, closing Gap #55.
- ✅ Met in v18.1.0: `ARCHITECTURE.md`, `README.md` and `flyway-migration-versioning.md` describe `MatchResult`, its
  `/ipsc/match-results` endpoints and the `V11_14_0` migration, as the code has them, closing Gap #56.
- ✅ Met in v18.2.0: `ARCHITECTURE.md` and `README.md` say shooter results are ranked per firearm type and division,
  and shooter log overall results per division, regardless of competitor category, as the services rank them, closing
  Gap #57.
- ✅ Met in v18.3.0: `ARCHITECTURE.md`'s Shooter Logs row says shooter log overall results are calculated from the
  log's matches' match competitors, as `IpscShooterLogOverallServiceImpl` does, closing Gap #58.
- This document's Gaps section shrinks over time as items close — closed items should move into `HISTORY.md`'s
  Future Roadmap Implications section (or its Historical Timeline entries) rather than being deleted silently from
  here.

---

## 🔗 Related Documentation

See `README.md`'s [📚 Documentation](/README.md#-documentation) section for the full documentation map. Most relevant to
this plan:

- [`ARCHITECTURE.md`](/ARCHITECTURE.md) — the CI/CD & Quality Gates table and layered-architecture rules this plan
  builds on
- [`AGENTS.md`](/AGENTS.md) — the Git Workflow, Release Checklist and Roadmap Planning conventions referenced
  throughout
- [`HISTORY.md`](/HISTORY.md) — the "🛤️ Future Roadmap Implications" section this plan complements
- [`CONTRIBUTING.md`](/CONTRIBUTING.md) — contributor-facing setup and pull request checklist
- [`improvement-plan-tasks.md`](improvement-plan-tasks.md) — the checkbox-level task breakdown derived from this
  plan's gaps

