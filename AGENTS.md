# AGENTS.md

Conventions for any AI coding agent working in this repository — project overview, build/run commands, architecture,
documentation and git workflow conventions, test conventions and the release checklist.
[`CLAUDE.md`](CLAUDE.md) is a thin pointer to this file, kept only because Claude Code discovers that filename by
convention; no Claude-Code-specific content is split out from it.

## Table of Contents

- [📖 Project Overview](#-project-overview)
- [⚙️ Tech Stack](#-tech-stack)
- [🚀 Build & Run Commands](#-build--run-commands)
- [🏛️ Architecture](#-architecture)
- [✍️ Documentation Conventions](#-documentation-conventions)
- [🗺️ Documentation File Map](#-documentation-file-map)
- [🛤️ Roadmap Planning](#-roadmap-planning)
- [🧩 Claude Code Skills](#-claude-code-skills)
- [🧪 Test Conventions](#-test-conventions)
- [📁 Directory Tree Maintenance](#-directory-tree-maintenance)
- [🔀 Git Workflow](#-git-workflow)
- [🚢 Release Checklist](#-release-checklist)
- [🌲 Evergreen Documentation](#-evergreen-documentation-readmemd--architecturemd)

---

## 📖 Project Overview

HPSC Web is a Spring Boot REST API backend for the Hartbeespoortdam Practical Shooting Club (HPSC) platform. It
manages IPSC match data, competitor tracking, club operations, awards and image gallery. There is no frontend — this
is a pure API server.

- **Port / context path:** `8080` / `/hpsc-web`
- **API docs:** Swagger UI at `http://localhost:8080/hpsc-web/swagger-ui/index.html`, served only under the `dev`
  profile — it and the OpenAPI document are off by default and under `prod`

---

## ⚙️ Tech Stack

- **Language:** Java
- **Framework:** Spring Boot / Spring Framework
- **Build:** Maven, via the `./mvnw` wrapper
- **Persistence:** Spring Data JPA, Hibernate
- **Databases:** MySQL (production/dev), H2 in-memory (test)
- **Schema migrations:** Flyway
- **Data processing:** Jackson (JSON/CSV)
- **API documentation:** SpringDoc OpenAPI (Swagger UI)
- **Validation:** Hibernate Validator, Jakarta Validation
- **Health checks:** Spring Boot Actuator
- **Testing:** JUnit, Mockito, Spring Test
- **Code coverage:** JaCoCo
- **Code generation:** Lombok

Exact pinned versions are not listed here — they drift with every dependency bump. Check `pom.xml` for the versions
currently in use.

**Flyway migration versioning is independent of the app version.** `db/migration/V<X>_<Y>_<Z>__description.sql`
filenames are their own counter, baselined at `7.0.0` (`spring.flyway.baseline-version` in `pom.xml`/
`application-local.properties`/`application-prod.properties`) to match the hand-built schema Flyway inherited when it
was first wired up — they do **not** track `pom.xml`'s `<project><version>`. Most releases ship no schema change at
all, so the two numbers drift apart by design; a new migration's version is simply the next one after the highest
existing `db/migration` file, regardless of the app version at the time. Treat any resemblance between a migration
version and an app version as coincidental — e.g. `V7_2_0__add_competitor_emails.sql` actually shipped in app v8.2.0,
and there is a wholly unrelated app release literally named v7.2.0.

---

## 🚀 Build & Run Commands

```bash
# Build
./mvnw clean install

# Run (uses application.properties; requires MYSQL_USER, MYSQL_PASSWORD, JWT_ISSUER_URI and JWT_AUDIENCE env vars, plus
# the datasource URL supplied externally, e.g. SPRING_DATASOURCE_URL, since application.properties sets none)
./mvnw spring-boot:run

# Run with dev profile (local MySQL at localhost:3306/hpsc_dev; still reads MYSQL_USER and MYSQL_PASSWORD)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Run with prod profile (MySQL at localhost:3306/hpsc_prod; still reads MYSQL_USER and MYSQL_PASSWORD)
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod

# All tests (uses H2 in-memory — no external DB needed)
./mvnw test

# Tests + JaCoCo coverage report (target/site/jacoco/)
./mvnw verify -Pcoverage
```

See [`CONTRIBUTING.md`](CONTRIBUTING.md#-database-profiles)'s Database Profiles section for the profile/DDL matrix —
tests activate the `test` profile automatically, so no database setup is required to run them. See
[`ARCHITECTURE.md`](ARCHITECTURE.md#-cicd--quality-gates)'s CI/CD & Quality Gates table for CodeQL/JaCoCo/Claude
Code triggers.

---

## 🏛️ Architecture

The application follows a strict layered architecture with unidirectional dependencies:

```
HTTP Request
    → Controller  (REST endpoint, DTO validation)
    → Service     (business logic; writes committed via TransactionService)
    → Repository  (Spring Data JPA)
    → MySQL / H2
```

See [`ARCHITECTURE.md`](ARCHITECTURE.md) for the full package-by-package breakdown, entity relationships and data-flow
diagrams.

### Exception handling

All exceptions should extend `FatalException`, `NonFatalException` or `ValidationException`. The `ControllerAdvice`
automatically maps these to the correct HTTP status and an RFC 9457 `ProblemDetail` response — do not catch and re-throw as generic
`RuntimeException`.

### REST conventions

- **URL paths** name the resource, not the action: plural nouns for collections (`/matches`, not `/match`), a path
  variable to identify a single resource (`/matches/{matchId}`, not `/matches?id=`), and sub-resources nested under
  their parent when they can't meaningfully exist independently of it. Never encode the HTTP verb into the path —
  `@PostMapping` already says that; a path like `/matches/create` duplicates it.
- **Handler methods** are named `<action><Resource>`, using the action word each HTTP verb typically maps to: `GET`
  (collection) → `getAll`/`list`/`findAll`; `GET` (single) → `get`/`getById`/`find`; `POST` → `create`/`add`;
  `PUT` → `update`/`replace`; `PATCH` → `patch`/`partialUpdate`; `DELETE` → `delete`/`remove`. `PUT` and `PATCH`
  aren't interchangeable: `PUT` replaces the resource in full, `PATCH` applies only the fields the client sent.
- See [`standard-rest-conventions.md`](documentation/recommendations/standard-rest-conventions.md) in
  `documentation/recommendations/` for the full rationale and current-codebase examples.

### Member ordering

Within a class, order members: constructors first, then public methods, then — in a non-`final`, extendable
("open") class — protected methods, then private methods last. Private helpers always sit at the very end, below
every protected method, regardless of where they were originally declared; a class with no private helpers simply
ends after its last protected method. Within each visibility group, keep the existing relative order rather than
alphabetising — that stricter, alphabetised ordering is specific to test classes, per the Test Conventions below. A
`final` utility class (e.g. `ValueUtil`, `IpscConstants`) can't be subclassed, so it has no protected members to
place; its private helpers, if any, still go after every public method.

---

## ✍️ Documentation Conventions

### British English

All documentation prose, code comments and code identifiers (class, method and variable names) use British English
spelling (e.g. "licence", "organisation", "colour", "initialise"), not American English.

**Exceptions:**

- Standard legal or licence boilerplate. The `LICENSE.md` file itself (name and content) is a fixed legal term in
  American English and must not be altered. Everywhere else — headings, tables, ToC entries, prose that names or
  links to it — spells it "Licence", per the British English convention above; only the filename and the file's own
  content stay American English.
- Third-party product, library and API names (e.g. "Serialization" where it is part of an external class or annotation
  name).

### Serial commas

Lists of three or more items don't take a comma before the final `and`/`or` (e.g. "clubs, competitors and matches", not
"clubs, competitors, and matches") — consistent with the British English convention above. This doesn't apply to a
comma joining two independent clauses (e.g. "the build passed, and the release was tagged"), only to the last item of
a list.

### Line wrapping

Wrap prose lines in every Markdown file between 100 and 120 characters. This doesn't apply to GFM tables, which may
run longer to keep columns aligned, or to fenced code blocks, directory trees and diagrams, which keep their own
natural line lengths.

### Table alignment

Align every column in a Markdown table: pad each cell with trailing spaces so the `|` separators line up vertically
across the header, delimiter and body rows, sized to the widest cell in that column. When an edit lengthens or
shortens a cell, re-pad the whole table rather than only the edited row.

### Javadoc

- Use British English conventions (spelling, grammar, punctuation), consistent with the rest of this project's
  documentation — not American English.
- Document `@param`, `@return` and `@throws` for every public method; wrap prose sections after a blank line in
  `<p>…</p>` tags, matching the style already used throughout `exceptions/` and `utils/`.
- Class-level Javadoc should carry `@see` references to closely related types and `@since` where the codebase already
  tracks it.
- Include a `<pre>{@code …}</pre>` usage example on utility classes and non-obvious constructors, matching the style in
  `ValueUtil`.
- Don't duplicate an interface method's Javadoc on its implementation unless the implementation has behaviour the
  interface contract doesn't already describe.

### Standard structure

Every documentation file in this repository follows the same shape:

- An `H1` title, followed by a short introductory sentence or two.
- A Table of Contents for any document with more than roughly four sections.
- `##` sections, separated by a `---` horizontal rule between major sections.
- GFM tables for structured or tabular information (technology lists, package/class overviews, file maps).
- Fenced code blocks for directory trees and flow/sequence diagrams.

### Icons in headings

Every heading listed in a Table of Contents is prefixed with an emoji, and its ToC entry uses the same emoji. Reuse an
icon already established for a concept rather than inventing a new one; only pick a new emoji when introducing a
genuinely new concept. This registry is kept in sync with the shared project template; its core icons apply to any
project:

| Icon | Concept                                             |
|------|-----------------------------------------------------|
| 📖   | Introduction / overview                             |
| 🔗   | Repository / links                                  |
| ⚙️   | Technology / configuration                          |
| 🚀   | Instructions / getting started                      |
| 🔧   | Installation / setup / technical change             |
| 📋   | Prerequisites / policy                              |
| 📁   | Project / directory structure                       |
| 🎯   | Core concepts / theme overview                      |
| ✍️   | Content strategy / documentation conventions        |
| 🛠️   | Development guidelines                              |
| 👤   | Author / changes by                                 |
| 🗺️   | Documentation file map                              |
| 🛤️   | Roadmap                                             |
| 📚   | Documentation / key learnings                       |
| 🏛️   | Architecture                                        |
| 🧪   | Testing / unreleased changes                        |
| 🔀   | Git workflow                                        |
| 🔃   | Data flow                                           |
| 🚢   | Release process                                     |
| 🌲   | Evergreen documentation                             |
| 🔍   | Current state / inspection                          |
| 🔬   | CI/CD & quality gates                               |
| ☑️   | Checklist                                           |
| 💬   | Support                                             |
| ✨   | Features / enhancements                             |
| 🧾   | Change log / release notes                          |
| 🐛   | Bug fixes / known issues                            |
| ➕   | Added items                                         |
| 🔄   | Changed items                                       |
| ⚠️   | Deprecated items                                    |
| 🗑️   | Removed items                                       |
| 🔐   | Security                                            |
| 🤝   | Contributing                                        |
| 📅   | Historical timeline / dates                         |
| 💡   | Philosophy / insight                                |
| 🎓   | Conclusion / retrospective                          |
| 📦   | Dependencies / what's new                           |
| ⭐   | Key highlights                                      |
| 📊   | Statistics                                          |
| 🔮   | Future enhancements                                 |
| 👥   | Contributors                                        |
| 📝   | Notes                                               |
| 🧩   | Tooling / automation                                |
| 📜   | Licence and documentation                           |
| ♻️   | General code improvements                           |
| 💰   | Funding / sponsorship                               |
| 📤   | Output                                              |
| 👍   | Recommendation / best practices                     |
| ✅   | Quality attributes / completed (roadmap gap status) |
| 🟡   | Partially completed (roadmap gap status)            |
| ⚪   | Open / not started (roadmap gap status)             |
| 🧭   | Design notes / design patterns                      |
| 🌳   | Decision tree / quick reference                     |
| 🏆   | Most popular / prevailing convention                |
| 🗝️   | Key principles                                      |
| ⏭️    | Next / upcoming                                     |
| ⏳   | Later / pending                                     |
| 🔁   | Ongoing / recurring                                 |
| 🏷️   | Naming conventions                                  |
| ⚖️   | Comparison / trade-offs                             |
| 🤔   | Reasoning                                           |

The template also defines two optional extension sets for common project shapes. This project is a backend / API
service, so it uses the first set as established icons of its own:

| Icon | Backend / API service (in use here)  |
|------|--------------------------------------|
| ⚡   | Service layer                        |
| 📈   | Request-response flow                |
| 📥   | Inbound / import flow                |
| 🔓   | Optional / relaxed constraint        |
| 🔢   | Numbering / sequence                 |
| 🗄️   | Database / persistence               |
| 🛡️   | Robustness / validation hardening    |
| 🌐   | Presentation / API layer             |
| 🏗️   | Layered architecture                 |
| 🧬   | Data model / DTOs                    |

The second set belongs to component-based frontends such as the sibling `hpsc-web-vite` repository — not used here,
but kept reserved so its icons are never repurposed for an unrelated concept in this project:

| Icon | Reserved for (component-based frontend) |
|------|-----------------------------------------|
| 🧰   | Available scripts / tooling             |
| 🛣️   | Routing / navigation                    |
| 🗂️   | Feature-based organisation              |
| 🎨   | Styling and theming / design            |
| 📐   | Layout structure                        |
| 🔝   | Header                                  |
| 📄   | Body / page content                     |
| ⬇️   | Footer                                  |
| 📱   | Responsive design                       |
| 💻   | Technical implementation                |
| 🖥️   | User interface                          |
| 🌊   | Global scope / cascading styles         |
| 🧵   | Shared / cross-feature infrastructure   |
| 🧱   | Component/layout folder shape           |

---

## 🗺️ Documentation File Map

Root-level documentation, and the goal of each file (see README.md's own [📚 Documentation](README.md#-documentation)
section — README.md is the canonical version if the two ever drift). Of these, this file is the ultimate source of
truth for this project's conventions — every other file's workflow/convention guidance (`CONTRIBUTING.md` included)
points back to it rather than restating it, so it's the one to update first when a convention changes:

| File                    | Purpose                                                                                   |
|-------------------------|-------------------------------------------------------------------------------------------|
| `README.md`             | Project overview, setup and links to the rest of the documentation                        |
| `ARCHITECTURE.md`       | Detailed architectural design, layered structure and CI/CD quality gates                  |
| `CLAUDE.md`             | Thin pointer to `AGENTS.md`, kept for Claude Code's filename discovery                    |
| `AGENTS.md`             | Project overview, build/run commands, architecture and cross-tool conventions (this file) |
| `CONTRIBUTING.md`       | New-developer onboarding: setup, database profiles, testing, workflow                     |
| `CHANGELOG.md`          | Notable changes per release, in Keep a Changelog format                                   |
| `HISTORY.md`            | Narrative history of the project's evolution across all versions                          |
| `EVOLUTION_OVERVIEW.md` | Phase-by-phase narrative of the project's evolution — `HISTORY.md`'s companion            |
| `RELEASE_NOTES.md`      | Detailed release notes for the current/latest version                                     |
| `LICENSE.md`            | MIT License                                                                               |
| `HELP.md`               | Spring Initializr reference links (Maven, Spring Boot docs, guides)                       |

Five documentation-only folders supplement these:

- **`documentation/history/`** holds one of each of the following files per released version from v19.0.0 onward,
  grouped into `v19/` and later subdirectories by major version (e.g. `documentation/history/v19/`):

  | File                       | Purpose                                                    |
  |----------------------------|------------------------------------------------------------|
  | `RELEASE_NOTES_vX.Y.Z.md`  | Archived snapshot of `RELEASE_NOTES.md` at release time    |
  | `PR_DESCRIPTION_vX.Y.Z.md` | The release pull request's body, archived for that version |

- **`documentation/archive/`** holds the frozen archives of the earlier releases, one subdirectory per range —
  `v1-v4/` (versions 1.0.0 – 4.1.0), `v5-v7/` (versions 5.0.0 – 7.4.1), `v8-v9/` (versions 8.0.0 – 9.1.0),
  `v10-v13/` (versions 10.0.0 – 13.3.0), `v14-v16/` (versions 14.0.0 – 16.4.1) and `v17-v18/` (versions 17.0.0 –
  18.3.1). Each holds
  that range's per-version release notes and pull request descriptions in `vN/` subdirectories, plus three single
  files named for the range (e.g. `CHANGELOG_v5-v7.md`), moved unchanged and never edited by a release:

  | File                          | Purpose                                                                                                |
  |-------------------------------|--------------------------------------------------------------------------------------------------------|
  | `CHANGELOG_vA-vB.md`          | `CHANGELOG.md`'s archive of that range's versions, moved unchanged and not edited by releases          |
  | `HISTORY_vA-vB.md`            | `HISTORY.md`'s archive of that range's per-version entries, moved unchanged and not edited by releases |
  | `EVOLUTION_OVERVIEW_vA-vB.md` | `EVOLUTION_OVERVIEW.md`'s archive of that range's Phases, moved unchanged and not edited by releases   |

- **`documentation/legacy/ARCHIVE.md`** is the legacy release archive covering the project's pre-v5.0.0,
  non-semantic-versioning era. It is a historical record only and is not maintained going forward.
- **`documentation/roadmap/`** holds in-progress planning documents that sit outside the standard documentation set
  above — see [🛤️ Roadmap Planning](#-roadmap-planning) below for the file structure and conventions.
- **`documentation/recommendations/`** holds the fuller rationale and current-codebase examples behind conventions
  this file states only as a condensed rule elsewhere — e.g. `standard-rest-conventions.md` (behind the REST
  conventions subsection of [🏛️ Architecture](#-architecture)) and `flyway-migration-versioning.md` (behind the
  Tech Stack section's Flyway note above).

---

## 🛤️ Roadmap Planning

`documentation/roadmap/` holds two in-progress planning documents tracking outstanding project gaps, kept outside
the standard documentation set above:

| File                        | Purpose                                                                                                          |
|-----------------------------|------------------------------------------------------------------------------------------------------------------|
| `improvement-plan.md`       | Synthesised goals/constraints from this project's own docs and configuration, and the resulting gaps and roadmap |
| `improvement-plan-tasks.md` | Concrete, checkbox-level task list broken out from `improvement-plan.md`'s gaps                                  |

`improvement-plan.md` opens with a Goals & Constraints table synthesised from the project's own docs and
configuration, then its "🔍 Gaps & Improvement Opportunities" section groups numbered `#### N. <Title>` gap
sections into three status subsections — ✅ Completed, 🟡 Partially Completed, ⚪ Open — each with Evidence,
Why it matters and a Proposed improvement, gaining an Outcome or Progress paragraph once work against it lands.
That's followed by a Now/Next/Later/Ongoing Roadmap table (forward-looking priority, a separate concern from
completion status) and a Success Criteria list. `improvement-plan-tasks.md` mirrors the same three status
sections, breaking each gap into checkboxes, with each block naming its originating gap number.

A gap's number is assigned once and never reused or resequenced, so it stays stable even as the gap moves between
sections. A gap moves to 🟡 Partially Completed once it has a documented Progress note (or, in
`improvement-plan-tasks.md`, at least one checked item) but hasn't reached a final Outcome, and to ✅ Completed once
it has (its `###`/`####` header gains a "— ✅ Closed in vX.Y.Z" suffix, or "— ✅ Closed as not applicable in
vX.Y.Z" if it was resolved by removing the thing rather than delivering it). Never delete or renumber a gap or
delete a checked task line when moving it between sections — only relocate the whole block.

Unlike `README.md`/`ARCHITECTURE.md`, `improvement-plan.md` is explicitly **not evergreen** — it's a point-in-time
reading of the project, revisited only when a gap closes, progresses or a new one is identified; the original
analysis is never deleted or rewritten. The `update-improvement-plan-gaps` skill audits the codebase for new,
closed or progressed gaps; `sync-improvement-plan-gaps` marks gaps a branch has already addressed — see
[🧩 Claude Code Skills](#-claude-code-skills) below. Checking this file is also the first step of the
[🚢 Release Checklist](#-release-checklist) below.

---

## 🧩 Claude Code Skills

`.claude/skills/` holds this repository's project-specific Claude Code skills, one `SKILL.md` per skill. Each encodes
a workflow described elsewhere in this file — the Git Workflow conventions, the Release Checklist or the Test
Conventions — as a repeatable, invokable procedure, so an agent doesn't have to reconstruct it from scratch each time:

| Skill                          | Purpose                                                                                       |
|--------------------------------|-----------------------------------------------------------------------------------------------|
| `generate-commit-message`      | Generate a commit message and matching `CHANGELOG.md` entry for the working tree's changes    |
| `sync-unreleased-changes`      | Reconcile `CHANGELOG.md`'s `### 🧪 [Unreleased]` section against the current branch's changes |
| `sync-improvement-plan-gaps`   | Mark gaps in `improvement-plan.md` as closed/progressed once a branch has addressed them      |
| `update-improvement-plan-gaps` | Audit the codebase against `improvement-plan.md`/`improvement-plan-tasks.md` for new gaps     |
| `prep-version-release`         | Prepare a release's `RELEASE_NOTES.md`, `CHANGELOG.md`, `HISTORY.md` and PR description       |
| `generate-pr-summary`          | Condense a version's PR description and release notes into a short PR summary                 |
| `scaffold-unit-tests`          | Scaffold unit tests for a service, model or exception class, per the Test Conventions below   |
| `scaffold-integration-tests`   | Scaffold `@SpringBootTest` integration tests for a service, per the Test Conventions below    |

`.claude/` is a tracked tooling directory (see Directory Tree Maintenance below) — a new skill, or a change to an
existing one, is committed like any other project file, and `ARCHITECTURE.md`'s Project Structure tree only needs
updating if `.claude/`'s own layout changes, not for individual skill additions.

---

## 🧪 Test Conventions

- Controller tests use Mockito (`@ExtendWith(MockitoExtension.class)`) to mock the service layer; they do not start a
  Spring context.
- **Service tests follow a 3-tier architecture**, split by what's being verified and how much of the stack is real:
    1. **`<Service>Test`** (`services/`) — a Mockito unit test of the interface's own public contract (e.g.
       `createAwards`), exercised **through the interface type**, with every repository dependency mocked. Never
       reaches into the impl's protected/private helpers.
    2. **`<Service>ImplTest`** (`services/impl/`) — a Mockito unit test of the impl class's own protected/private
       helper methods that aren't declared on the interface (e.g. `applyFields`, `toResponse`), likewise with every
       repository dependency mocked. Only a service whose impl has such helpers worth testing directly has one.
    3. **`<Service>IntegrationTest`** (`services/`) — a `@SpringBootTest`/`@ActiveProfiles("test")` test exercising
       the interface's full public contract end-to-end through a real, Spring-wired bean backed by the H2 `test`
       profile database — no mocks.

   Every service has the interface test and the integration test, and an `ImplTest` where tier 2 applies, so
   `TransactionService` has no `TransactionServiceImplTest`; a new service should follow the same split.
   `TransactionServiceIntegrationTest` is the one integration test deliberately not `@Transactional`, since a
   surrounding test transaction would hide whether `TransactionService` really commits or rolls back; it deletes its
   committed data after each test instead. See the `scaffold-unit-tests`/`scaffold-integration-tests` skills for the
   detailed per-tier rules (what each tier should and shouldn't cover, Spring Boot 4 autoconfiguration gotchas,
   etc.).
- Test class names follow `<ClassName>Test`; test method names follow
  `test<Scenario>_when<Condition>_then<Expectation>`.
- JUnit Jupiter's `Assertions` are used for assertions throughout — AssertJ is explicitly excluded from
  `spring-boot-starter-webmvc-test` in `pom.xml`, so it is not available.
- Follow an Arrange-Act-Assert structure, marking each phase present with a `// Arrange`, `// Act` or `// Assert`
  comment — omit a phase's comment only when that phase doesn't apply to the test. Tests that verify a thrown
  exception (typically via `assertThrows(...)`) mark that call with a single `// Act & Assert` comment instead,
  since invoking the method under test and asserting it throws, happen in one statement; precede it with `// Arrange`
  too if the test builds fixtures first. Avoid brittle assertions such as over-specified `verify(mock, times(N))`
  calls or assertions on private/internal state.
- Don't write tests whose sole purpose is verifying Lombok-generated behaviour. Such as a test that only sets a value
  via a generated setter and reads it back via a generated getter, or that only exercises a generated no-args/all-args
  constructor with no accompanying logic. Using getters/setters/builders incidentally to build fixtures or assert real
  business-logic outcomes is fine — only test constructors, `toString()`, `equals()`/`hashCode()`, etc. when they are
  handwritten or contain custom logic.
- **Group and order tests by the method under test.** Precede each group of tests for a given method with a one-line
  comment naming it (e.g. `// fromName()`), matching the style already used in `FirearmTypeTest`/
  `ControllerAdviceTest`. Order the groups: constructors first; then public methods before protected methods; within
  each visibility, alphabetically by method name — for overloads of the same name, order by parameter count, then by
  parameter type; `toString()` always comes last, regardless of visibility.
- **Move private helper methods to the end of the test class.** Fixture/setup helpers (e.g. `createClub`,
  `validRequest`) go after every `@Test` method, under a `// Helpers` comment, matching the style already used in
  `IpscCompetitorServiceIntegrationTest`/`IpscMatchServiceIntegrationTest` — keeps the `@Test` methods themselves at
  the top, in method-under-test order, uninterrupted by fixture code.

---

## 📁 Directory Tree Maintenance

- Whenever a root-level directory is added or removed, `ARCHITECTURE.md`'s Project Structure tree must be updated in the
  same change.
- Directories covered by `.gitignore` (e.g. `.idea/`, `target/`, `.run/`, `.junie/`, `logs/`) must never appear in that
  tree.
- Tracked tooling directories — `.claude/` and `.github/` — do belong in the tree, even though they sit alongside
  gitignored directories at the repository root: they hold version-controlled configuration (Claude Code skills, GitHub
  Actions workflows) rather than local machine state.
- Package/directory comments in the tree describe purpose generically and must never enumerate the individual classes
  or files inside — classes are added, renamed and removed far more often than the packages that hold them, so a
  listed class name goes stale quickly while the generic description keeps the tree evergreen.

---

## 🔀 Git Workflow

### Branching Model (GitFlow)

This repository follows the [GitFlow](https://nvie.com/posts/a-successful-git-branching-model/) branching model:

- **`develop`** is the current development branch — all day-to-day work lands here first.
- **`main`** is the production branch. It is only ever updated by promoting `develop` after a `release/vX.Y.Z` branch
  has merged into it, or directly from a `hotfix/*` branch or a Dependabot security-update PR — never any other
  source.
- **`feature/<short-description>`** — day-to-day new-functionality work (e.g. `feature/shooter-log-power-factor`).
  Branch from, and PR back into, `develop`.
- **`bugfix/<short-description>`** — non-critical bug fixes not yet in production (e.g. `bugfix/club-ranking-null-fix`).
  Branch from, and PR back into, `develop`, just like `feature/*`; the separate prefix only distinguishes a fix from
  new functionality when triaging or scanning branch lists. Use `hotfix/*` instead once the defect has already shipped
  to production.
- **`release/vX.Y.Z`** branches are cut from `develop` once it's ready to ship — they carry the release-prep changes
  (version bump, `CHANGELOG.md`/`HISTORY.md`/`RELEASE_NOTES.md`, etc.; see the Release Checklist below) and are opened
  as a PR against `develop`. Once that merges, a second PR promotes `develop` into `main` (see
  [`CONTRIBUTING.md`'s Merging section](CONTRIBUTING.md#merging)).
- **`hotfix/<short-description>`** — urgent fixes for a defect already in production. Branch from, and PR directly into,
  `main`, bypassing `develop` and any in-progress `release/vX.Y.Z` branch so the fix ships immediately. Also, merge/PR
  the same fix into `develop` so it isn't lost when the next release is cut.
- **`dependabot/*`** — opened by Dependabot, never by hand. Version-update PRs target `develop`
  (`.github/dependabot.yml`'s `target-branch`) and are treated like any `feature/*` PR. Security-update PRs always
  target the default branch, `main`, since GitHub ignores `target-branch` for them — they are handled exactly like a
  `hotfix/*`: merged into `main` so the fix ships immediately, then carried into `develop`. Dependabot deletes its
  branch once the PR merges, so the fix reaches `develop` by merging `main` back into it.

**All branches are committed to `develop` first, never `main`.** `hotfix/*` and Dependabot security-update PRs are the
only, deliberate exceptions, and even then the same fix still lands on `develop` immediately afterwards (see
[`CONTRIBUTING.md`'s Merging section](CONTRIBUTING.md#merging)). Every other branch — `feature/*`, `bugfix/*`,
`release/*` and Dependabot version-update PRs included — must never open a PR directly against `main`.

Which merge strategy each branch type uses, PR ordering, tagging `main` and branch clean-up are a human contributor's
GitHub mechanics, not something an AI agent executes unprompted — see
[`CONTRIBUTING.md`'s 🔀 Git & PR Workflow section](CONTRIBUTING.md#-git--pr-workflow) for the full merging procedure.

### Semantic Versioning

Every release **must** follow [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html) strictly. The version
number is not a judgement call about how big or important a release feels — it is dictated by the most significant
change it contains, relative to the previous release:

- **MAJOR** (`X` → `X+1`, resetting `Y.Z` to `0.0`) — any backward-incompatible change to the public API: a REST
  endpoint removed or renamed, its path, HTTP method, request or response contract changed incompatibly (a field
  removed, renamed, retyped or made required), an accepted import format (CSV/JSON) no longer accepted, or a
  configuration property/environment variable renamed or removed so an existing deployment breaks without changes.
- **MINOR** (`Y` → `Y+1`, resetting `Z` to `0`) — backward-compatible new functionality: a new endpoint, a new
  optional request field or new response field, a new import format, a new optional configuration property or
  anything newly marked deprecated (deprecations are announced in a MINOR release and only removed in a later MAJOR).
- **PATCH** (`Z` → `Z+1`) — backward-compatible fixes only: bug fixes, security fixes that don't break the API, and
  changes with no externally visible behaviour change (internal refactors, tests, documentation, tooling, dependency
  bumps).

Rules:

- **Classify from `CHANGELOG.md`'s `### 🧪 [Unreleased]` section.** Anything breaking forces MAJOR; otherwise any
  `➕ Added` or `⚠️ Deprecated` entry that is externally visible forces MINOR; otherwise the release is a PATCH. A
  `🗑️ Removed` entry of anything that was part of the public API is breaking by definition, and so is MAJOR.
- **The highest-ranking change wins.** A release with one breaking change and twenty bug fixes is still MAJOR.
- **Flag breaking changes as they land,** not at release time — a `CHANGELOG.md` entry for a backward-incompatible
  change says so explicitly (e.g. prefix its description with `**Breaking:**`), so the classification is visible
  before anyone cuts the release.
- **Increment by exactly one step** from the latest released version — no skipped numbers, no reused numbers. A
  released version's contents are never changed; a fix after the fact is a new PATCH release.
- **Versions are plain `X.Y.Z`** — no leading `v` in `pom.xml`, the OpenAPI version or `CHANGELOG.md` headings (the `v`
  prefix belongs only in branch names, tags and file names such as `release/vX.Y.Z`/`RELEASE_NOTES_vX.Y.Z.md`), and no
  pre-release or build-metadata suffix unless one is explicitly agreed for that release.
- **Flyway migration versions are out of scope** — they follow their own counter (see
  [⚙️ Tech Stack](#-tech-stack)), and a schema migration alone does not decide the app version; what it changes in the
  API does.
- **When in doubt, go higher and ask.** If a change's compatibility is unclear, raise it with the author before the
  version is fixed rather than guessing downward.

### Conventions

- **Commit in logical chunks.** One concern per commit — do not bundle unrelated changes (e.g. a dependency bump, a
  documentation update and a bug fix) into a single commit.
- **Track complex work with a todo list.** For multistep or non-trivial tasks, maintain a tracked todo list and keep it
  updated as work progresses, so progress stays visible and the work stays on track.
- **Update `CHANGELOG.md` in the same change.** Every notable change gets an entry under `### 🧪 [Unreleased]`, nested
  one level deeper under the matching Keep a Changelog category heading (`#### ➕ Added`, `#### 🔄 Changed`,
  `#### 🐛 Fixed`, `#### ⚠️ Deprecated`, `#### 🗑️ Removed`, `#### 🔐 Security` — only the ones that apply), and one
  level deeper again under a `##### <Area>` sub-heading grouping related entries (reuse an existing Area from the
  file's recent entries where one fits, rather than inventing a near-duplicate) — as part of the change that makes
  it, not batched into a later, separate change. Each bullet bolds the backticked class/method/file/entity name,
  followed by a colon and a concise description of what changed and why — e.g.
  `` - **`IpscMatch.url`:** New nullable `String` column — a URL with more information about a match ``.

---

## 🚢 Release Checklist

When cutting a new version, work through these steps **in order** — the version number and date must be final before
anything downstream references them:

1. **Check `documentation/roadmap/improvement-plan.md`/`improvement-plan-tasks.md`.** Before starting any
   version-specific work, check whether this release has closed, progressed or newly revealed any of the gaps
   tracked there, and update them accordingly.
2. **Bump `pom.xml`.** Update the `<version>` under `<project>` (not the parent POM's version) to the new `X.Y.Z`,
   which must be the correct next version under [Semantic Versioning](#semantic-versioning) — classify the release
   from the `### 🧪 [Unreleased]` section first, and don't bump until the MAJOR/MINOR/PATCH choice is confirmed.
   In the same pass, re-check every manual version override in `pom.xml` — a `<properties>` entry overriding a
   version the Spring Boot parent manages (e.g. `tomcat.version`), or a hand-pinned `<version>` on a dependency the
   parent already manages. Compare each against the version the parent's own `spring-boot-dependencies` POM manages
   (read that POM directly — the effective POM just echoes the override back), and drop any override the parent has
   caught up with or passed. Tools, plugins and BOMs the parent doesn't manage at all (e.g. `jacoco.version`,
   `springdoc-openapi-bom`) aren't overrides and stay.
3. **Bump the OpenAPI version.** Update the `version` attribute of `@OpenAPIDefinition` in `HpscWebApplication.java` to
   match.
4. **Verify `CHANGELOG.md`'s `### 🧪 [Unreleased]` section is complete.** Cross-check every commit and any uncommitted
   diff on the release branch against its entries before renaming it in the next step — don't assume it's already
   accurate just because entries were added along the way; fill in anything missing and resolve any drifted entries
   with the author first. If an entry added here changes the release's Semantic Versioning classification (e.g. a
   breaking change surfaces in what was meant to be a MINOR release), go back and redo steps 2 and 3 with the
   corrected version before continuing.
5. **Add a `CHANGELOG.md` entry.** New `### 🧾 [X.Y.Z] - YYYY-MM-DD` section, using only the Keep a Changelog
   categories that apply (`➕ Added`, `🔄 Changed`, `🐛 Fixed`, `⚠️ Deprecated`, `🗑️ Removed`, `🔐 Security` — omit
   any that are empty). Update the Table of Contents and move the "← Current" marker to the new version, and keep
   the link definitions at the bottom of the file current: add `[X.Y.Z]: …/compare/v<previous>...vX.Y.Z` for the new
   version and point `[Unreleased]` at `compare/vX.Y.Z...HEAD`, so every `[X.Y.Z]` heading resolves as a link.
6. **Extend `HISTORY.md`.** Add a Historical Timeline entry and a Milestone for the new version, at the same
   narrative depth and in the same style as the existing entries, plus a matching Phase entry in
   `EVOLUTION_OVERVIEW.md` — `HISTORY.md`'s Evolution Overview section was split out into that
   file once it grew to roughly half of `HISTORY.md`'s size, but the two still gain one paired entry per release. If
   the release is significant enough to have shifted the project's trajectory, also thread it through the other
   sections that already track version-by-version state (Architectural Evolution, Feature Timeline, Key Learnings,
   Conclusion/footer). Use how the immediately preceding version was woven into those sections as the template.
   Whatever its significance, every release also renames the Future Roadmap Implications section's current
   `### Recently Completed (vX.Y.Z)` entry to `### Previously Completed (vX.Y.Z)`, adds a `### Recently Completed`
   entry for the new version and updates the section's "Based on the evolution to vX.Y.Z" opening sentence — that log
   is meant to cover every release, and fell nine releases behind while it was treated as optional. Each release
   likewise updates the "Major Version Goals" subsection under Project Philosophy Evolution, extending the current
   major version's `Version N.x (vN.0.0 – vX.Y.Z)` range to end at the new version and weaving the release's driving
   goal into that entry's narrative, or adding a new `Version N.x` entry for a new major version. Then check whether
   `documentation/roadmap/improvement-plan.md`'s "⚙️ Goals & Constraints" table needs a matching update — it's
   synthesised partly from `HISTORY.md`'s Future Roadmap Implications sections, so a change here can leave that table
   stale. Versions 1.0.0 – 18.3.1 are archived in `documentation/archive/v1-v4/`, `v5-v7/`, `v8-v9/`, `v10-v13/`,
   `v14-v16/` and `v17-v18/` (`CHANGELOG_*` and `HISTORY_*`); a release never edits those files.
7. **Update or create `RELEASE_NOTES.md`.** Follow the established section order: Theme → Key Highlights → What's New
   (Added/Changed/Fixed/Removed) → Migration Guide → Statistics → Design Notes → Testing → Known Issues → Future
   Enhancements → Contributors → Notes. Cover **everything** that changed for this version, not just the most recent
   commit — diff the release branch against `main` (`git log main..HEAD`, `git diff --stat main...HEAD`) to confirm full
   coverage before finalising. For the **Contributors** section, list every unique commit author on the release branch
   since it diverged from `main` — `git log main..HEAD --format='%an'` (or the equivalent GitHub "Contributors" view for
   the release's PRs), deduplicated; rather than a generic placeholder like "Development Team", and include every
   account found, bots (e.g. `dependabot[bot]`, `ImgBotApp`) included.
8. **Update `CONTRIBUTING.md`** only if this version's changes affect developer setup, database profiles, workflow or
   testing conventions documented there.
9. **Verify `ARCHITECTURE.md`'s Project Structure tree against disk.** The Per-change Directory Tree Maintenance
   (above) still lets drift slip through, so treat every release as a backstop: cross-check the tree against the
   actual repository structure and correct any directory that's missing, renamed or gone stale, including tracked
   tooling directories (`.claude/`, `.github/`) — not just `src/`. Likewise, cross-check
   `documentation/recommendations/flyway-migration-versioning.md`'s Current State table against
   `src/main/resources/db/migration/` and add a row for any migration that's missing.
10. **Align the Markdown tables in the files this release touched.** Per the [Table alignment](#table-alignment) rule,
    re-pad every table in `README.md` and `ARCHITECTURE.md`, in `CHANGELOG.md`'s new `### 🧾 [X.Y.Z]` and fresh
    `### 🧪 [Unreleased]` sections only, in `HISTORY.md`'s entries for the new version only, and in
    `RELEASE_NOTES.md` — measuring each cell in display columns so emoji line up, and leaving every older release
    section and archived file alone. Do this before the next step, since the archive is a byte-for-byte copy.
11. **Archive `RELEASE_NOTES.md`.** Once finalised, copy it byte-for-byte (no edits, no trimming) to
    `documentation/history/v<major>/RELEASE_NOTES_vX.Y.Z.md`, where `<major>` is the leading number of `X.Y.Z`
    before the first `.` (e.g. `7.2.0` → `v7`) — create that `v<major>/` directory first if this is the first
    release of a new major version.
12. **Write `documentation/history/v<major>/PR_DESCRIPTION_vX.Y.Z.md`** (same `v<major>/` subdirectory as step 11).
    The body text for the release pull request. Keep it
    small — a PR body, not a second `RELEASE_NOTES.md`: a few bullets per section, high-level only, no line-by-line
    detail. Structure:
    - `## 🎯 Summary` — two to four bullets on what the release is and why
    - `## 📦 Key Changes` — condensed from the CHANGELOG entry's categories (Added/Changed/Fixed/Removed), high-level
      rather than exhaustive
    - `## 🧪 Test Plan` — checklist of what was verified (build, tests, manual checks)
    - `## 🔗 Related Documentation` — links to `RELEASE_NOTES.md`, `CHANGELOG.md`, `HISTORY.md`

Commit these in logical chunks per the Git Workflow rule above — the version bump, the CHANGELOG/HISTORY/RELEASE_NOTES
documentation and the PR description are separate concerns.

---

## 🌲 Evergreen Documentation (README.md & ARCHITECTURE.md)

`README.md` and `ARCHITECTURE.md` describe the durable structure and purpose of the project, not its current-version
implementation details. They must:

- **Never contain references to specific versions** — neither exact version numbers (e.g. `7.1.0`) nor version ranges
  (e.g. `1.x – 4.x`) of this project. Defer to `pom.xml` for exact dependency versions and to `CHANGELOG.md`/
  `HISTORY.md` for release history.
- **Never contain counts that drift as the codebase grows** (e.g. "Eight JPA entities map to database tables"). List
  items by name in a table instead, without a leading count.
- **Never carry narrative tightly coupled to the current version's implementation.** That belongs in `CHANGELOG.md`,
  `RELEASE_NOTES.md`, `HISTORY.md` or the per-version files in `documentation/history/`.

**Reverse sync rule:** When generating or updating `RELEASE_NOTES.md`, `HISTORY.md`, or `CHANGELOG.md`, check whether
any of the changes being documented are relevant to `README.md` (goal, tech stack, project structure, quick start) or
`ARCHITECTURE.md` (system design, layering, data flows) and update those files too if so. Don't let them fall out of
sync with what the release docs describe — while still keeping them release-agnostic per the rules above.
