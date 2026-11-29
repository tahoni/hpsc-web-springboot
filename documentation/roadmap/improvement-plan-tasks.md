  # Roadmap Task List

A concrete, checkbox-level breakdown of [`improvement-plan.md`](improvement-plan.md)'s gaps, grouped by that
document's completion status — ✅ Completed, 🟡 Partially Completed, ⚪ Open — matching its own "🔍 Gaps &
Improvement Opportunities" grouping. Each block names its originating gap number for traceability back to the
evidence and reasoning there; within each section, gaps stay in ascending number order.

## Table of Contents

- [✅ Completed](#-completed)
- [🟡 Partially Completed](#-partially-completed)
- [⚪ Open](#-open)

---

## ✅ Completed

**Match/competitor service and controller layer** *(improvement-plan.md → Gap #1)* — ✅ Closed in v8.0.0

- [x] Introduce `ClubService` / `ClubServiceImpl` (interface + `impl/` split, matching the existing `AwardService`/
  `ImageService` pattern) — implemented differently: club resolution stayed inline (`resolveHomeClub`/`resolveClub`
  calling `ClubRepository` directly from `IpscCompetitorServiceImpl`/`IpscMatchServiceImpl`) rather than via a
  dedicated `ClubService`; a simpler equivalent, not a gap
- [x] Introduce `CompetitorService` / `CompetitorServiceImpl` — shipped as `IpscCompetitorService`/
  `IpscCompetitorServiceImpl`
- [x] Introduce `IpscMatchService` / `IpscMatchServiceImpl`
- [x] Add `@SpringBootTest` integration tests for each new service, per the `scaffold-integration-tests` conventions —
  `IpscCompetitorServiceIntegrationTest`/`IpscMatchServiceIntegrationTest`
- [x] Add the first real `IpscController` endpoint (s), backed by the new service (s) — shipped as
  `IpscCompetitorController`/`IpscMatchController` (full CRUD), superseding the empty `IpscController` stub, which
  was deleted
- [x] Add Mockito-based controller unit tests for the new endpoint (s), per the `scaffold-unit-tests` conventions —
  `IpscCompetitorControllerTest`/`IpscMatchControllerTest`
- [x] Hold off on cross-entity orchestration (match import, bulk competitor operations) until a concrete need
  reappears — don't rebuild the removed `TransformationService`/`DomainService` abstraction pre-emptively —
  honoured; v8.1.0's competitor bulk CSV import reuses the existing single-`createCompetitor` logic per row
  instead of introducing new cross-entity orchestration

**CI build/test gate** *(improvement-plan.md → Gap #2)* — ✅ Closed in v8.3.1

- [x] Add `.github/workflows/build.yml`, triggered on push/PR to `develop` and `main`, mirroring `codeql.yml`'s trigger
  branches
- [x] Run `./mvnw verify -Pcoverage` as the workflow's build step — invoked as `sh ./mvnw ...` rather than a direct
  `./mvnw ...`, since `mvnw` isn't tracked with the execute bit in git and would fail with "Permission denied" on
  the Ubuntu runner otherwise
- [x] Confirm the workflow fails the PR check when a test fails (not just when the build doesn't compile) — the
  new JaCoCo `check` execution (see Gap #4 below) also fails it on a coverage regression, not just a test failure
- [x] Once live, update `ARCHITECTURE.md`'s CI/CD & Quality Gates table to drop the "locally / by reviewers" caveat on
  the `Build & Tests` row — `CONTRIBUTING.md`'s matching table updated too
  
**CSV persistence clarification** *(improvement-plan.md → Gap #3)* — ✅ Closed in v8.3.1

- [x] If persistence is intended: scope it as its own roadmap item once the service layer exists — done for the
  competitor domain specifically: `IpscCompetitorController.createCompetitors` (v8.1.0) is a scoped, deliberate
  persisting-CSV-import feature, and `ARCHITECTURE.md` now contrasts it directly against the Award/Image flow
  ("without persisting anything") in an adjacent data-flow section
- [x] Decide whether `AwardService`/`ImageService` CSV processing itself is meant to stay stateless by design or
  should gain persistence — decided in v8.3.1: confirmed intentionally stateless, no persistence planned
- [x] If stateless by design: state that explicitly in `README.md`/`ARCHITECTURE.md` for `AwardService`/
  `ImageService` themselves, not just by implication via the new competitor flow — done in v8.3.1: `README.md`'s
  Award Ceremonies/Image Gallery bullets and `ARCHITECTURE.md`'s Service Layer table/Award-Image CSV Processing
  Flow section now say so explicitly

**Coverage enforcement** *(improvement-plan.md → Gap #4)* — ✅ Closed in v8.4.0

- [x] ~~Baseline the real coverage figure before setting a rule~~ — done: targeted tests for the exception
  hierarchy, the `models/ipsc/shared` scoring classes and every untested `patchCompetitor`/`patchMatch` field
  success-path brought the suite from 92.9%/93.4% to 98.34%/98.84% (line/branch), 746 → 775 tests
- [x] Add a JaCoCo `<rule>` (line/branch minimum near the current baseline) to the `coverage` Maven profile — done
  differently: a `LINE`/`COVEREDRATIO` minimum, initially `0.51` (51%) as a deliberately low regression backstop,
  raised to `0.86` (86%) within the v8.3.1 branch, then to `0.97` (97%) in v8.4.0 once the 86% floor was confirmed
  holding cleanly in CI — genuinely "near the current baseline" (98.16%/98.94%) now, with a small deliberate margin
  rather than pinned exactly to it. `BRANCH` is still not separately enforced, only `LINE` — a documented deviation
  from the original wording, not an oversight. Since v8.11.1 a matching 97% `BRANCH` minimum sits beside the `LINE`
  one, so the rule now matches the original wording
- [x] Wire that rule into the CI gate, so a coverage regression fails the build — the `check` execution runs as
  part of `build.yml`'s `./mvnw verify -Pcoverage` step
- [x] Refresh `HISTORY.md`'s coverage figure at the same time, so it stops drifting from the real number — done in
  v8.3.1: a fresh `./mvnw verify -Pcoverage` run measured the real current baseline at 98.16%/98.94% (line/branch),
  836 tests, recorded in `HISTORY.md`'s Historical Timeline, Phase 24, Milestone 24 and Future Roadmap Implications
  entries
- [x] Confirm the 86% floor holds cleanly in CI, then tighten it closer to the real baseline — confirmed via
  `build.yml` succeeding on both the `develop` push and the `main` promotion that shipped v8.3.1
  (`gh run list --workflow=build.yml`), then tightened to `0.97` in v8.4.0 and re-verified locally with a clean
  `./mvnw verify -Pcoverage` run before landing it
- [x] Re-verify the coverage figure at this release's own prep time, since the suite kept growing after the `0.97`
  tightening landed — a final `./mvnw verify -Pcoverage` run measured 98.44%/98.98% line/branch, 868 tests (up from
  836), still comfortably clear of the 97% floor

**Dependency currency check** *(improvement-plan.md → Gap #5)* — ✅ Closed in v8.1.1

- [x] At each release, confirm whether Spring Boot's managed `jackson-databind` version has caught up to the manual
  override in `pom.xml` — confirmed for v8.1.1: the `spring-boot-starter-parent` bump to `4.1.1` manages
  `jackson-databind` `2.21.5` directly
- [x] Drop the override in the same pass as the version bump once it's redundant — done, along with a second
  `log4j-api` override (CVE-2026-49844 fix) added since, also picked up by the same bump
- [ ] Recurring: repeat this check at each future release for any newly added manual dependency-version overrides —
  already paid off once, within this same v8.1.1 release: the `jackson-bom.version` property (pinned `3.1.5`)
  matched Boot 4.1.1's own managed default exactly, so it was dropped too. This specific instance is closed, but
  the practice itself stays in force for future releases, so this last checkbox stays deliberately unchecked — a
  recurring practice, not an unfinished task, doesn't keep the gap out of ✅ Completed

**Qodana CI wiring** *(improvement-plan.md → Gap #7)* — ✅ Closed as not applicable in v8.2.0

- [x] Add `.github/workflows/qodana.yml` using JetBrains' `qodana-action`, triggered on push/PR to `develop` and
  `main`, mirroring `codeql.yml`'s trigger branches — done in v8.1.1, removed again in v8.2.0 (see below)
- [x] ~~Confirm the workflow runs against the existing `qodana.yaml` config without further changes~~ — checked via
  `gh run list --workflow=qodana.yml`: every run had failed, not merely gone unverified (missing `QODANA_TOKEN`
  secret, unconditional SARIF upload). Rather than fix both issues, `.github/workflows/qodana.yml`/`qodana.yaml`
  were removed entirely in v8.2.0 — no working baseline existed to preserve
- [x] ~~Once live, update `ARCHITECTURE.md`'s CI/CD & Quality Gates table to drop the "no CI workflow wired up yet"
  caveat on the `Static Analysis` row~~ — done differently: the `Static Analysis` row was removed from that table
  entirely in v8.2.0, along with every other Qodana reference in `ARCHITECTURE.md`/`CONTRIBUTING.md`/`AGENTS.md`

**Match bulk CSV import** *(improvement-plan.md → Gap #8)* — ✅ Closed in v8.3.0

- [x] Introduce `MatchRequestForCSV`/`MatchResponseHolder` (`models/ipsc/match/request/`,
  `models/ipsc/match/response/`), mirroring `CompetitorRequestForCSV`/`CompetitorBulkResponseHolder`'s `UpperCamelCase`
  CSV/JSON `@JsonCreator` pattern — with stages represented as a single semicolon-separated
  `<stageNumber>:<stageName>` cell, since CSV has no native nested-row representation
- [x] Add `IpscMatchController.createMatches` (`POST /ipsc/matches/bulk`, consumes `text/csv`) and
  `IpscMatchService`/`IpscMatchServiceImpl.createMatches`, mirroring `IpscCompetitorController`/
  `IpscCompetitorServiceImpl.createCompetitors`'s `readMatches`/`toRequest` shape, persisting each row via the
  existing single-`createMatch` validation/club/firearm-type/category-resolution logic
- [x] Add a `parseStages` helper splitting the delimited `Stages` cell into `MatchStageRequest`s — new relative to
  the competitor flow, which has no equivalent nested-collection column to parse
- [x] Add Mockito-based controller/service/impl unit tests per the `scaffold-unit-tests` conventions —
  `IpscMatchControllerTest`/`IpscMatchServiceTest`/`IpscMatchServiceImplTest`/`MatchRequestForCSVTest`
- [x] Update `ARCHITECTURE.md`'s stale "match bulk-import remains removed pending a rebuild" language and its
  competitor-only endpoint/service/data-flow documentation to reflect the new endpoint

**Unused `DEFAULT_MATCH_CLUB_IDENTIFIER` constant** *(improvement-plan.md → Gap #9)* — ✅ Closed in v8.4.0

- [x] Decide whether joint-club matches should default to `ClubIdentifier.ALL` when `club` is omitted or must
  always name `"Eufees Clubs"` explicitly — decided to default
- [x] Wire `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER` into `IpscMatchServiceImpl`'s club resolution instead of
  throwing `"Club is required."` when `club` is omitted, mirroring how `resolveHomeClub`/`resolveClubNumber`
  already treat an absent optional field — `validateForCreate` no longer rejects a missing/blank `club`, and
  `resolveClub` now resolves `IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER` via `clubRepository.findByIdentifier`
  when none is supplied, throwing `NonFatalException` if even that default club is missing
  
**`HISTORY.md` Phase/Milestone backfill** *(improvement-plan.md → Gap #10)* — ✅ Closed in v8.5.1

- [x] Add "Phase 26: ..." (Evolution Overview) and "Milestone 26: ..." (Major Milestones) entries for v8.4.1
  ("Documentation Cross-Reference Consolidation & Icon Registry Sync"), summarising its existing Historical
  Timeline entry
- [x] Add "Phase 27: ..."/"Milestone 27: ..." entries for v8.4.2 ("Root Document Title Standardisation &
  Source-of-Truth Clarification")
- [x] Add "Phase 28: ..."/"Milestone 28: ..." entries for v8.5.0 ("Match Start/End Time Tracking")
- [x] Re-check whether this release (`release/v8.5.1`) needs its own Phase/Milestone once its scope is final, per
  `AGENTS.md`'s Release Checklist step 6 — yes: added as Phase 29/Milestone 29 during this release's own prep pass

**`HISTORY.md` Future Roadmap list refresh** *(improvement-plan.md → Gap #11)* — ✅ Closed in v8.6.2

- [x] Drop (or mark delivered) the "Seed `Club.identifier` (HPSC, SOSC, PMPSC)" Short-term bullet — shipped in
  v8.4.0 via `V7_3_0__seed_club_data.sql` — keeping the `Competitor.homeClub` backfill half only if still wanted
- [x] Rename `ShooterLogEntry` to `ShooterLogCompetitor` in the Short-term wiring bullet, matching v7.1.0's rename
- [x] Relabel the "Medium-term (v7.x+)" heading for the current major version
- [x] Drop "Bulk match processing capabilities" as delivered by Gap #8's v8.3.0 bulk CSV import, or reword it to
  name what is still missing
- [x] Leave the items overlapping Gap #6 (`ShooterLog` calculation service, scores-request wiring) in place while
  that gap stays open

**Competitor/match delete operation** *(improvement-plan.md → Gap #12)* — ✅ Closed in v8.8.0

- [x] Decide whether competitors and matches should be deletable through the API at all — yes, but only while
  nothing references them
- [x] If yes: add `deleteCompetitor`/`deleteMatch` to `IpscCompetitorService`/`IpscMatchService` and
  `DELETE /{competitorId}`/`DELETE /{matchId}` to their controllers, with explicit reject-or-cascade handling of
  dependent `MatchCompetitor`/`ShooterLog`/`IpscMatchStage`/`ShooterLogCompetitor` rows — done as reject:
  referenced records get a `ValidationException` (`400`), also covering `MatchStageCompetitor`; a match's own
  `IpscMatchStage` rows and a competitor's emails are deleted with it rather than blocking it
- [x] If yes: add Mockito controller/service tests and `@SpringBootTest` integration tests for the new operations
- [x] ~~If no: reword the "CRUD" claims in `README.md`/`ARCHITECTURE.md` to "create, read and update"~~ — not
  needed, since deletes were added and the "CRUD" claims are now accurate
- [x] Refresh `standard-rest-conventions.md`'s "🔍 Current State in This Codebase" examples to name
  `getAllMatches`/`getAllCompetitors` and `IpscCompetitorController`

**Claude Code workflows in the CI/CD documentation** *(improvement-plan.md → Gap #13)* — ✅ Closed in v8.9.0

- [x] Add `claude-code-review.yml` (every PR, advisory) and `claude.yml` (on `@claude` mention) rows to
  `ARCHITECTURE.md`'s CI/CD & Quality Gates table, noting the `CLAUDE_CODE_OAUTH_TOKEN` secret both rely on
- [x] Widen `ARCHITECTURE.md`'s Project Structure tree comment for `.github/workflows/` generically, without listing
  individual workflow files
- [x] Extend `CONTRIBUTING.md`'s CI/CD & Quality Gates summary line to match the updated table
- [x] Optionally drop or tailor `claude-code-review.yml`'s leftover TypeScript/JavaScript `paths:` template comment
  — tailored to `src/**/*.java`, `src/main/resources/**` and `pom.xml`, still commented out

**Flyway migration table refresh** *(improvement-plan.md → Gap #14)* — ✅ Closed in v8.9.0

- [x] Add rows to `flyway-migration-versioning.md`'s Current State table for `V7_4_0__make_club_number_nullable.sql`
  (v8.4.0), `V7_5_0__add_ipsc_match_start_end_time.sql` (v8.5.0), `V7_6_0__add_ipsc_match_url.sql` (v8.6.0),
  `V7_7_0__change_ipsc_match_start_end_time_to_time.sql` (v8.6.0) and `V7_8_0__add_competitor_paid_up_flags.sql`
  (listed as "Unreleased" — confirm actual shipping version when this lands)
- [x] ~~Fold this table refresh into a recurring release-prep check~~ — done differently: added as step 5 of
  `flyway-migration-versioning.md`'s own "🔢 Choosing the Next Version" section instead, so whoever adds the next
  migration updates the table in the same change rather than relying on a separate release-time check

**ARCHITECTURE.md cascade/mappedBy self-contradiction** *(improvement-plan.md → Gap #15)* — ✅ Closed in v8.9.0

- [x] ~~Correct the Quality Attributes table's "Data Integrity" row (line 387) to match the Persistence Layer
  section's "no cascade or `mappedBy`" description (line 201)~~ — done the other way round: `IpscMatch` gained a
  cascaded `@OneToMany(mappedBy = "match")` `stages` collection, and the Persistence Layer section, entity table and
  "Data Integrity" row were all rewritten to describe it as the domain model's one cascaded relationship
- [x] Correct the Development Guidelines cross-reference (line 405) to point at `CONTRIBUTING.md`, not `README.md`,
  for database profiles documentation

**CONTRIBUTING.md dead test-method example** *(improvement-plan.md → Gap #16)* — ✅ Closed in v8.9.0

- [x] Replace `AwardControllerTest#testProcessCsv_whenValidCsvData_thenReturns200` (line 101) with an existing test
  method, e.g. `AwardControllerTest#testCreateAwards_whenValidCsvData_thenReturns200`

**HISTORY.md Future Roadmap Implications log refresh** *(improvement-plan.md → Gap #17)* — ✅ Closed in v8.9.0

- [x] Rename the current final `### Recently Completed (v8.4.0)` entry to `### Previously Completed (v8.4.0)`
- [x] Add a `### Recently Completed (vX.Y.Z)` entry for each of v8.4.1, v8.4.2, v8.5.0, v8.5.1, v8.6.0, v8.6.1,
  v8.6.2, v8.7.0 and v8.8.0, summarising each release's already-written Historical Timeline/`CHANGELOG.md` content
- [x] Update the section's opening sentence from "Based on the evolution to v8.4.0" to the current version
- [x] Fold this refresh into the Release Checklist alongside Gap #10's Phase/Milestone step — done by making
  the existing step 6 (and `prep-version-release`'s matching step) update this log unconditionally, instead of
  only "if the release is significant enough"

**Tech-stack docs vs unused dependencies** *(improvement-plan.md → Gap #18)* — ✅ Closed in v8.9.0

- [x] Decide per dependency (`jackson-dataformat-xml`, `commons-lang3`, `commons-text`) whether to drop it or keep it
  as documented groundwork
- [x] Remove the dropped ones from `pom.xml`, including `commons-text`'s manual version pin
- [x] Correct the tech-stack lines in `README.md`, `ARCHITECTURE.md` and `AGENTS.md` to match

**ARCHITECTURE.md Strategy Pattern rows** *(improvement-plan.md → Gap #19)* — ✅ Closed in v8.9.0

- [x] Remove or reword the Key Design Patterns table's "Strategy Pattern" row — replaced with a "Transaction
  Boundary" row describing `TransactionService`
- [x] Replace "strategy-pattern converters" in the Quality Attributes table's Extensibility row

**AGENTS.md 3-tier test rule and TransactionService** *(improvement-plan.md → Gap #20)* — ✅ Closed in v8.9.0

- [x] Either add `TransactionServiceTest`/`TransactionServiceIntegrationTest`, or record `TransactionService` as a
  deliberate exception in `AGENTS.md`'s Test Conventions
- [x] Correct the rule's "All four services" count and list

**ARCHITECTURE.md data flows and repositories** *(improvement-plan.md → Gap #21)* — ✅ Closed in v8.9.0

- [x] Redraw the System Overview and Typical Request-Response Flow diagrams through `TransactionService`
- [x] Reword both bulk-import flows to "builds each row, then saves all rows in one transaction"
- [x] Remove the stale "removed pending a rebuild" CRUD-flows note
- [x] Update the Project Structure tree's `repositories/` comment and the Repositories section's example queries
- [x] Refresh Gap #6's Evidence, which quotes the old "not yet wired" comment — added a note rather than
  rewriting the original analysis

**AGENTS.md club name** *(improvement-plan.md → Gap #22)* — ✅ Closed in v8.9.0

- [x] Correct `AGENTS.md`'s "Handgun and Practical Shooting Club" to "Hartbeespoortdam Practical Shooting Club"

**Competitor.homeClub backfill** *(improvement-plan.md → Gap #23)* — ✅ Closed as not applicable in v8.9.0

- [x] Decide whether existing competitors' `homeClub` should still be backfilled
- [x] If so, add a data migration or one-off service operation deriving `home_club_id`; if not, drop the bullet from
  `HISTORY.md`'s Short-term list — not wanted: no column reliably identifies a home club, so the bullet was dropped

**Entity and repository tests** *(improvement-plan.md → Gap #24)* — ✅ Closed in v8.9.0

- [x] Add repository/entity tests for `IpscMatch.stages`' cascade and orphan removal, the fetch-join queries and the
  `existsBy…` checks
- [x] Or reword `README.md`'s Testing section to describe the coverage that actually exists — done as well, since
  there are still no entity-level unit tests

**Entity-level unit tests** *(improvement-plan.md → Gap #25)* — ✅ Closed in v8.10.0

- [x] Decide whether entity-level unit tests are still wanted, given the entities hold no handwritten behaviour and
  their persistence behaviour is covered by the repository integration tests — decided per entity: only `IpscMatch`
  has behaviour worth a unit test (its `stages` exclusion from Lombok's `toString`/`equals`/`hashCode`)
- [x] If so, add unit tests for the entity behaviour that warrants it (e.g. empty-collection defaults); if not, drop
  the bullet from `HISTORY.md`'s Short-term list and the item from the next release's Known Issues/Future Enhancements
  — did both halves: added `IpscMatchTest` and dropped the `HISTORY.md` bullet

**`tomcat.version` override** *(improvement-plan.md → Gap #26)* — ✅ Closed in v16.0.0

- [x] Each release, check whether the Spring Boot parent's managed `tomcat.version` has reached `11.0.25` or later —
  made a standing step instead: `AGENTS.md`'s Release Checklist step 2 and `prep-version-release` now re-check every
  manual `pom.xml` override against the parent's own `spring-boot-dependencies` POM
- [x] Once it has — the target is now `11.0.26` or later, since v9.0.0 raised the pin from `11.0.25` — drop the
  `tomcat.version` override and its comment from `pom.xml` in the same pass as the parent
  bump, and update this plan's Ongoing roadmap row and Goals & Constraints table — done in v16.0.0, when Spring Boot
  4.1.2 came to manage Tomcat `11.0.27`

**Database-profile docs** *(improvement-plan.md → Gap #27)* — ✅ Closed in v8.10.0

- [x] Document that the no-profile (production) run needs its datasource URL supplied externally (e.g.
  `SPRING_DATASOURCE_URL`) in `AGENTS.md`'s run command and `CONTRIBUTING.md`'s `(none / prod)` row — or add a
  `${MYSQL_URL}`-style placeholder to `application.properties` and document that variable instead — documented the
  external URL rather than adding a required placeholder (a breaking configuration change), and added a separate
  `application-prod.properties` profile (`hpsc_prod`) with its own `CONTRIBUTING.md` row and `AGENTS.md` run
  command
- [x] Qualify `README.md`'s/`CONTRIBUTING.md`'s "regardless of profile" credentials wording to exclude `local` as well
  as `test`
- [x] Add a `local` row to `CONTRIBUTING.md`'s Database Profiles table, or name its `hpsc_dev` user and
  `MYSQL_LOCAL_PASSWORD` variable in the existing note — did both

**`staging` logging profile** *(improvement-plan.md → Gap #28)* — ✅ Closed in v8.10.0

- [x] Decide whether a staging environment is wanted — not wanted
- [x] If not, remove the `staging` `<springProfile>` block from `logback-spring.xml`; if so, add
  `application-staging.properties`, a `staging` row in `CONTRIBUTING.md`'s Database Profiles table and matching
  mentions wherever `prod` is documented — removed the block

**Dependabot security PRs and GitFlow** *(improvement-plan.md → Gap #29)* — ✅ Closed in v8.10.1

- [x] Decide how Dependabot security-update PRs, which target `main`, fit the branching model — treat as hotfixes,
  retarget to `develop`, or make `develop` the default branch — treated as hotfixes
- [x] Document the decision in `AGENTS.md`'s Branching Model and `CONTRIBUTING.md`'s Merging section — also in
  `CONTRIBUTING.md`'s Branching Model summary and `.github/dependabot.yml`'s header comment

**Flyway at startup** *(improvement-plan.md → Gap #30)* — ✅ Closed in v8.11.0

- [x] Replace `flyway-core` with `spring-boot-starter-flyway` in `pom.xml`, so Spring Boot 4's Flyway
  autoconfiguration runs the migrations at startup
- [x] Baseline the hand-built production schema at `7.0.0` (`baseline-on-migrate` in `application-prod.properties`,
  as `local` already does), and name it in `CONTRIBUTING.md`'s Database Profiles table and `AGENTS.md`'s Flyway note

**Docker image build in CI** *(improvement-plan.md → Gap #31)* — ✅ Closed in v8.11.1

- [x] Add a workflow building the `Dockerfile` on every push/PR to `main`/`develop` — build only, never pushed and
  without repeating the tests `build.yml` already runs
- [x] List it in `ARCHITECTURE.md`'s CI/CD & Quality Gates table and `CONTRIBUTING.md`'s summary of it

**Static analysis returned to CI** *(improvement-plan.md → Gap #32)* — ✅ Closed in v8.12.0

- [x] Provision the `QODANA_TOKEN` repository secret Gap #7's failed runs lacked, and add
  `.github/workflows/code_quality.yml` running `JetBrains/qodana-action` on every GitFlow branch and on PRs into
  `main`/`develop`
- [x] List it in `ARCHITECTURE.md`'s CI/CD & Quality Gates table and `CONTRIBUTING.md`'s summary of it
- [x] Correct this plan's Goals & Constraints row and Success Criteria, which still described Qodana as removed
- [x] ~~Add a `qodana.yaml`~~ — optional and left for later: the default profile passes, so it isn't needed yet

**Flyway migration table refresh, again** *(improvement-plan.md → Gap #33)* — ✅ Closed in v10.0.0

- [x] Add a row to `documentation/recommendations/flyway-migration-versioning.md`'s Current State table for each of
  the sixteen migrations after `V7_8_0` — `V7_9_0`, `V8_0_0` to `V8_9_0` (including `V8_0_1`) and `V10_0_0` to
  `V10_3_0`
- [x] Add a Release Checklist step (in `AGENTS.md` and the `prep-version-release` skill) comparing that table with
  `src/main/resources/db/migration/`, so the drift is caught at release time — done as a sentence added to the
  existing `ARCHITECTURE.md` tree-check step (`AGENTS.md` step 9, `prep-version-release` step 9) rather than a
  separate step, so
  the numbering is unchanged

**`ARCHITECTURE.md` and the deleted `scores/request/` DTOs** *(improvement-plan.md → Gap #34)* — ✅ Closed in v10.0.0

- [x] Remove the `scores/request/` line from `ARCHITECTURE.md`'s Project Structure tree and the package from the
  `models/ipsc/…` section heading
- [x] Replace that section's "groundwork only — not yet consumed by any controller" sentence with a note that the
  overall-score fields travel on the match competitor request/response DTOs

**`ARCHITECTURE.md` bulk import content type** *(improvement-plan.md → Gap #35)* — ✅ Closed in v11.0.0

- [x] Change the `Content-Type: text/csv` line in `ARCHITECTURE.md`'s Award / Image, Competitor, Match and Match
  Competitor bulk CSV import flow diagrams to `text/plain`
- [x] Add a short note that the body is CSV text sent as plain text, per the breaking `CHANGELOG.md` entry — done as
  one sentence in the Award / Image CSV Processing Flow, covering every bulk CSV flow below it
- [x] Check `README.md` and `CONTRIBUTING.md` for any remaining `text/csv` mention — none found

**Wire in `EntityIpscCompetitorService` and the match competitor result models**
*(improvement-plan.md → Gap #36)* — ✅ Closed in v12.0.0

- [x] Call `EntityIpscCompetitorService.findCompetitor` from `IpscMatchCompetitorServiceImpl`'s competitor resolution
  and remove the `TODO` in `EntityIpscCompetitorService` — done through `resolveCompetitor`, which delegates to
  `findCompetitor`
- [x] Return `MatchCompetitorResultHolder` from the bulk match competitor import, reporting each row's success or
  failure — or remove the unused `MatchCompetitorResult`/`MatchCompetitorResultHolder` if that is no longer wanted —
  done as the first option, with the models renamed to `MatchCompetitorBulkResponse`/
  `MatchCompetitorBulkResponseHolder`
- [x] Cover the wiring at all three test tiers, per `AGENTS.md`'s Test Conventions

**Apply or remove the unused score-scale constants** *(improvement-plan.md → Gap #37)* — ✅ Closed in v12.0.0

- [x] Decide, together with Gap #6, whether the scoring layer rounds points, hit factor, time and percentage figures
  with `IpscConstants.MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE`, `TIME_SCALE` and `PERCENTAGE_SCALE` — decided
  not to, as no scoring layer exists yet
- [x] Either apply them where those figures are produced, or remove the four constants from `IpscConstants` — done
  as the second option, removed
- [x] Remove the "Not currently referenced by any code" wording from their Javadoc — gone with the constants

**Stored `Division` names** *(improvement-plan.md → Gap #40)* — ✅ Closed in v14.0.0

- [x] Confirm that existing `match_competitor`, `shooter_log_competitor` and `shooter_log_overall` rows still hold the
  old names (for example `Open Division` and `PCC Optic Division`) and read back as `null` through `DivisionConverter`
  — taken from the code (`DivisionConverter` returns `null` for an unrecognised name); no database was inspected
- [x] Add a Flyway migration that strips the trailing " Division" from the stored `division` in the three tables and
  maps `PCC Optic Division` and `PCC Iron Division` to `PCC Optics` and `PCC Irons`, or record the missing migration
  as a known issue — shipped as `V11_7_0__drop_division_suffix_from_division_names.sql`
- [x] Add the migration to `flyway-migration-versioning.md`'s Current State table and `CHANGELOG.md`'s `Database`
  entries — done, as the `V11_7_0` row and an `[Unreleased]` entry

**`ClubIdentifier.code` and `fromCode`** *(improvement-plan.md → Gap #39)* — ✅ Closed in v14.0.0

- [x] Confirm with the IDE's find-usages that `ClubIdentifier.fromCode` and the `code` field have no production
  caller — done differently: a name-based scan of `src/main` found production callers instead, in
  `IpscEntityClubServiceImpl.findByCodeOrAbbreviation` and `MatchCompetitorMapper`; confirm with find-usages
- [x] Either keep them because a planned caller exists, or remove them together with the `fromCode` tests in
  `ClubIdentifierTest` — kept: the club lookups by identifier code are the caller
- [x] Change `AGENTS.md`'s Test Conventions example heading `// fromCode()` to one that still exists in the cited test
  classes (for example `// fromName()`) — changed to `// fromName()`

**Test-only utility methods and `DEFAULT_SCALE`** *(improvement-plan.md → Gap #38)* —
✅ Closed in v14.0.0

- [x] Confirm with the IDE's find-usages that `NumberUtil.calculatePercentage`, `calculateSum` and `formatBigDecimal`,
  `DateUtil.formatDate` and `formatDateTime`, `StringUtil.formatStringWithNamedParameters`,
  `ValueUtil.nullAsZeroBigDecimal` and `Division.fromAbbreviationOrName` have no production caller — confirmed by a
  name-based scan of `src/main`; find-usages was not run
- [x] For each, either keep it because a planned caller exists (e.g. the scoring layer, Gap #6) or remove it together
  with its unit tests — `Division.fromAbbreviationOrName` was removed with its tests in v13.0.0 and the other seven in
  v14.0.0 (`NumberUtil` and `DateUtil` are deleted outright)
- [x] Correct `SystemConstants.DEFAULT_SCALE`'s Javadoc, which still describes it as `NumberUtil`'s default scale, or
  remove the constant if nothing is going to use it — removed
- [x] Correct `ARCHITECTURE.md`'s `utils/` table, which calls `NumberUtil` "Numeric parsing and formatting helpers" —
  done differently: the `NumberUtil` row is removed with the class

**Reinstated score-scale constants and `NumberUtil.calculateSum` have no production caller** *(improvement-plan.md →
Gap #41)* —
✅ Closed in v16.1.0

- [x] Confirm with the IDE's find-usages that `IpscConstants.MATCH_POINTS_SCALE`, `HIT_FACTOR_SCALE` and `TIME_SCALE`,
  `SystemConstants.DEFAULT_SCALE` and `NumberUtil.calculateSum` have no production caller — confirmed by a name-based scan of `src`; find-usages was not
  run
- [x] For each, either give it a production caller (e.g. the scoring layer, Gap #6) or remove it together with its
  unit tests — all five removed with the `calculateSum` tests
- [x] Resolve the "Not currently referenced by any code" Javadoc on `MATCH_POINTS_SCALE` either way —
  removed with the constant

**Match scoring / shooter-log service and controller layer** *(improvement-plan.md → Gap #6)* —
✅ Closed in v16.1.0

- [x] Introduce `MatchScoreService`/`MatchScoreServiceImpl` (interface + `impl/` split) over the existing
  `MatchCompetitor`/`MatchStageCompetitor` repositories — as of v9.0.0 `MatchStageCompetitor` and its repository are
  removed, so this now means the `MatchCompetitor` repository alone — done differently: shipped in v9.1.0 as
  `IpscMatchCompetitorService`/`IpscMatchCompetitorServiceImpl`
- [x] Introduce `ShooterLogService`/`ShooterLogServiceImpl` over the existing `ShooterLog*` repositories — as of
  `V11_12_0`, `ShooterLogCompetitor` and its repository are removed, so this means the `ShooterLog` and
  `ShooterLogOverall` repositories — done differently: shipped as `IpscShooterLogOverallService`/
  `IpscShooterLogOverallServiceImpl`
- [x] Add controller endpoints for both, backed by `@SpringBootTest` integration tests per the
  `scaffold-integration-tests` conventions — `IpscMatchCompetitorController` and its integration tests shipped in
  v9.1.0 and extended in v10.0.0 (competitor lookup by number or name, overall-score fields) and v15.0.0
  (`IpscShooterResultController` `/ipsc/shooter-results` endpoints that calculate and read results over the new
  `ShooterResult` entity) and `IpscShooterLogOverallController`
  (`/ipsc/shooter-log-overall-results`)
- [x] Add Mockito-based controller unit tests per the `scaffold-unit-tests` conventions — done for
  `IpscMatchCompetitorController` in v9.1.0; `IpscShooterLogOverallController` followed in v16.1.0
- [x] Hold off on cross-entity orchestration (e.g. a full Practiscore results import) until a concrete need
  reappears, per the same discipline that closed Gap #1 — held: no import was added
- [x] Once live, update `ARCHITECTURE.md`'s Feature Support table and `README.md`/`CONTRIBUTING.md`'s matching notes
  to drop the "still being built" language

**Shooter log creation** *(improvement-plan.md → Gap #42)* —
✅ Closed in v16.1.0

- [x] Confirm with the IDE's find-usages that nothing writes a `ShooterLog` or its `shooter_log_match` links —
  confirmed by a name-based scan of `src/main`; find-usages was not run
- [x] Introduce `IpscShooterLogService`/`IpscShooterLogServiceImpl` (interface + `impl/` split) to create, replace,
  patch, get and delete a shooter log, with the matches it covers set by match ID, writing through `TransactionService`
- [x] Add `IpscShooterLogController` under `/ipsc/shooter-logs`, backed by Mockito controller tests and
  `@SpringBootTest` integration tests per the `scaffold-unit-tests`/`scaffold-integration-tests` conventions
- [x] Decide what deleting a shooter log does to its overall results, rejecting or cascading explicitly rather than
  surfacing
  a raw constraint error

**Verified-competitor eligibility in shooter results** *(improvement-plan.md → Gap #43)* —
✅ Closed in v16.1.1

- [x] Describe the eligibility rules (verified competitor, points above zero) in `README.md`'s IPSC Shooter Results and
  Shooter Log Overall Results bullets
- [x] Describe the same rules in `ARCHITECTURE.md`'s Feature Support rows and the `IpscShooterResultService`/
  `IpscShooterLogOverallService` rows of its service table — done for the shooter result row and both service rows;
  the Shooter Logs Feature Support row already describes the overall calculation, which the service row now qualifies
- [x] Decide how a newly imported competitor becomes verified (a documented `PATCH /ipsc/competitors/{id}` step, a
  default on import, or a required CSV column) and record the decision in `CONTRIBUTING.md` or `ARCHITECTURE.md` —
  decided: verification is never defaulted; set `isVerified` at creation or use the `PUT` or `PATCH` endpoint,
  recorded in `README.md` and `ARCHITECTURE.md`'s Competitor Bulk CSV Import Flow rather than `CONTRIBUTING.md`
- [x] Add a migration only if existing unverified competitors should be backfilled as `V8_7_0` did — not needed: no
  backfill, so competitors created since `V8_7_0` without `isVerified` stay excluded until they are marked verified

**Result Javadoc and OpenAPI text** *(improvement-plan.md → Gap #44)* —
✅ Closed in v16.1.1

- [x] Update `IpscShooterResultService`'s Javadoc to say only verified competitors with points above zero get a result,
  that a result is removed when its competitor stops qualifying, and that a stale result forces a recalculation
  — done, in the method and class Javadoc and the `@return` text
- [x] Update `IpscShooterLogOverallService`'s Javadoc to say only verified competitors are included — done, in the
  class and method Javadoc
- [x] Update the `@Operation` descriptions on `IpscShooterResultController` and `IpscShooterLogOverallController` to
  match — done, for the calculate and both read endpoints of each controller
- [x] Remove the unreachable points filter and "not ranked" note from `IpscShooterResultServiceImpl.rank`, or keep
  them with a comment explaining why they stay as a guard — removed: `rank`'s points filter and note, and the null
  fallback on the winner's points

**Shooter log date enforcement** *(improvement-plan.md → Gap #45)* —
✅ Closed in v16.1.2

- [x] Refuse a shooter log calculation when a match the log covers is outside its start and end dates — done, in
  `IpscShooterLogOverallServiceImpl.calculateShooterLogOverall`, as a `400`
- [x] Refuse rescheduling a match outside the dates of a shooter log that covers it — done, in
  `IpscMatchServiceImpl.updateMatch` and `patchMatch`, only when the match moves to another day
- [x] Share one date check between the log, the calculation and the reschedule — done, as `ShooterLogHelpers`
- [x] Treat a match updated after the overall results were calculated as making them out of date — done, in
  `IpscShooterLogOverallServiceImpl`
- [x] State the rule in `README.md`, `ARCHITECTURE.md` and the OpenAPI descriptions — done, with the `400` responses

**Bulk competitor verification and the unverified import message** *(improvement-plan.md → Gap #46)* —
✅ Closed in v16.2.0

- [x] Add an endpoint that verifies several competitors from their IDs in one transaction — done, as
  `POST /ipsc/competitors/verify` (`IpscCompetitorController.verifyCompetitors` and
  `IpscCompetitorService.verifyCompetitors`)
- [x] Report an unknown ID in its own result instead of failing the others — done, one `CompetitorVerifyResponse` per
  distinct ID
- [x] Give a match competitor import row for an unverified competitor a message, keeping the row imported — done, in
  `IpscMatchCompetitorServiceImpl.createMatchCompetitors`
- [x] Describe both in `README.md`, `ARCHITECTURE.md` and the OpenAPI text — done

**Shooter log bulk CSV import** *(improvement-plan.md → Gap #47)* —
✅ Closed in v16.3.0

- [x] Add `POST /ipsc/shooter-logs/bulk`, taking `text/plain` CSV with `StartDate`, `EndDate` and `MatchIds` — done,
  as `IpscShooterLogController.createShooterLogs` and `IpscShooterLogService.createShooterLogs`, with
  `ShooterLogRequestCsvMixIn` binding the columns
- [x] Create each row through `createShooterLog`, so it gets the same checks as a single log — done, each row in its
  own transaction
- [x] Report a failed row with the values it supplied and the reason, and still create the rest — done, as
  `ShooterLogBulkResponse`, `ShooterLogRow` and `ShooterLogBulkResponseHolder`
- [x] Answer `422` only when every row failed — done, `201` otherwise
- [x] Describe it in `README.md` and `ARCHITECTURE.md` — done, with a Shooter Log Bulk CSV Import Flow diagram

**Shooter log bulk update and competitor import verification** *(improvement-plan.md → Gap #48)* —
✅ Closed in v16.4.0

- [x] Add `PUT` and `PATCH /ipsc/shooter-logs/bulk`, taking `text/plain` CSV with a `ShooterLogId` column beside the
  create columns — done, as `IpscShooterLogController.updateShooterLogs` and `patchShooterLogs` and
  `IpscShooterLogService.updateShooterLogs` and `patchShooterLogs`, with `ShooterLogBulkRequestCsvMixIn` binding the
  columns
- [x] Apply each row through `updateShooterLog` or `patchShooterLog` in its own transaction — done, a row without a
  `ShooterLogId` is reported as failed
- [x] Report a failed row with the values it supplied, and answer `422` only when every row failed — done, `200`
  otherwise, with `ShooterLogRow.shooterLogId`, `addMatchIds` and `removeMatchIds` carrying what the row named
- [x] Let a `PATCH` add matches to and remove them from a log's matches, and a `PUT` replace the match list — done
  differently: `ShooterLogPatchRequest.addMatchIds` and `removeMatchIds` on the single and the bulk `PATCH`, applied
  after any `matchIds`, which still replaces the list in full; a match both added and removed is a `400`, and the
  `PUT` already replaced the list
- [x] Let a bulk competitor row for an existing competitor update and verify it instead of creating another — done
  differently: matched on the club number only, in `IpscCompetitorServiceImpl.createCompetitors`, as neither an ID
  number nor a full name can tell two people apart
- [x] Report each competitor row — done, as `CompetitorBulkResponse` in `CompetitorBulkResponseHolder.results`
- [x] Describe both in `ARCHITECTURE.md` — done

**Match date conflicts reported when read** *(improvement-plan.md → Gap #49)* —
✅ Closed in v16.4.0

- [x] Report a match outside the dates of a covering shooter log in the match's own response when it is read — done,
  as `MatchResponse.warnings`, filled by `IpscMatchServiceImpl.getMatch` and `getAllMatches`
- [x] Report it when the match is edited without changing day, without blocking the edit — done, in `updateMatch` and
  `patchMatch`; a move to another day outside the dates is still refused
- [x] Share the date check with the calculation and the reschedule — done, `ShooterLogHelpers.describeOutsideDates`
  builds on `isWithinDates`
- [x] Describe the warnings in `README.md`, `ARCHITECTURE.md` and the match controller and service OpenAPI text and
  Javadoc — done

**`flyway-mysql` pinned above the Flyway version Spring Boot manages** *(improvement-plan.md → Gap #50)* —
✅ Closed in v16.4.0

- [x] Drop the `flyway-mysql` version so it takes the one Spring Boot manages — done, in `pom.xml`
- [x] Confirm that `flyway-core`, the MySQL module and the Maven plugin share one version — done, with
  `dependency:tree`: all three at `12.4.0`
- [x] Run the migrations against a MySQL database on the aligned version — done, with a temporary `@SpringBootTest`
  against a throwaway `mysql:8.4` container: all 38 migrations applied on Flyway `12.4.0`, then the test and the
  container were removed

**Competitor and match bulk import docs** *(improvement-plan.md → Gap #51)* — ✅ Closed in v17.0.0

- [x] Rewrite `ARCHITECTURE.md`'s sentence that says both bulk imports save "all rows in one transaction so a bad row
  leaves none persisted", and the one that says `TransactionService` commits "each bulk import as a whole", to describe
  each row being saved on its own and a failed row being reported and skipped
- [x] Change the Competitor and Match Bulk CSV Import Flow diagrams to show each row saved through
  `TransactionService.saveCompetitor` and `saveMatch`, with a failed row reported instead of failing before anything is
  saved
- [x] End the Competitor flow in `CompetitorBulkResponseHolder (one CompetitorBulkResponse per row)` and the Match flow
  in `MatchBulkResponseHolder (one MatchBulkResponse per row)`, as the Match Competitor and Shooter Log flows already do

**Unused `TransactionService` batch saves** *(improvement-plan.md → Gap #52)* — ✅ Closed in v17.0.0

- [x] Confirm with the IDE's find-usages that `saveMatches`, `saveMatchCompetitors` and `saveShooterResults` have no
  production caller
- [x] Remove the three methods from `TransactionService` and `TransactionServiceImpl`, with their tests in
  `TransactionServiceTest` and `TransactionServiceIntegrationTest`, or give each a production caller — removed
- [x] Correct `ARCHITECTURE.md`'s `TransactionService` description if it still names them

**Swagger UI and OpenAPI docs availability** *(improvement-plan.md → Gap #53)* — ✅ Closed in v18.0.0

- [x] Reword `README.md`'s "🌐 API Documentation" section to say the OpenAPI document and Swagger UI are served only
  under the `dev` profile, and how to turn them on elsewhere — done
- [x] Say the same in `AGENTS.md`'s Project Overview "API docs" line and `ARCHITECTURE.md`'s tech-stack row — done
- [x] Add a sentence to `CONTRIBUTING.md`'s step that starts the `dev` profile, saying the other profiles do not serve
  them — done

**`ARCHITECTURE.md` entity docs for `ShooterLogOverall.matches`** *(improvement-plan.md → Gap #54)* —
✅ Closed in v18.0.0

- [x] Add the many-to-many link to `IpscMatch` (through `shooter_log_overall_match`) to the `ShooterLogOverall` row of
  the Domain Entities table — done
- [x] Reword the sentence below the table, which says every relationship's owning side declares a `@ManyToOne`, to cover
  the `@ManyToMany`/`@JoinTable` links of `ShooterLog` and `ShooterLogOverall` — done
- [x] Say in the `IpscShooterLogOverallService` row and the `ShooterLogOverallResponse` sentence that an overall records
  the matches it was calculated from as `matchIds` — done

**Test docs after the clean-up** *(improvement-plan.md → Gap #55)* — ✅ Closed in v18.0.0

- [x] Reword `AGENTS.md`'s 3-tier sentence so every service has an interface test and an integration test, and an
  `ImplTest` only where the impl has helper methods worth testing directly, without the list of five services — done
- [x] Remove the `exceptions/` line from `ARCHITECTURE.md`'s test tree — done

**`MatchResult` documentation** *(improvement-plan.md → Gap #56)* — ✅ Closed in v18.1.0

- [x] Add `IpscMatchResultController` (`/ipsc/match-results`) to `ARCHITECTURE.md`'s controller table, and an
  **IPSC Match Results** row to its System Overview — done
- [x] Add `MatchResult` (`match_result`; many-to-one → `IpscMatch`, `Competitor`, `MatchCompetitor`) to the Domain
  Entities table, and a `models/ipsc/matchresult/response/` subsection — done
- [x] Describe `IpscMatchResultService`, `MatchResultRepository` and `TransactionService.replaceMatchResults` where
  the other services and repositories are described — done differently: `ARCHITECTURE.md` has no repository table to
  add to, so the repository is covered by the service row and the `MatchResult` entity row
- [x] Add a match result bullet to `README.md`'s feature list — done
- [x] Add the `V11_14_0__create_match_result.sql` row to `flyway-migration-versioning.md`'s Current State table once
  its release version is known — done, as v18.1.0

**Competitor category ranking docs** *(improvement-plan.md → Gap #57)* — ✅ Closed in v18.2.0

- [x] Reword the **IPSC Shooter Results** row of `ARCHITECTURE.md`'s System Overview to say a match's results are ranked
  per firearm type and division, not per competitor category — done
- [x] Reword the **Shooter Logs** row to say overall rank and percentage are calculated per division, not per division
  and competitor category — done
- [x] Reword `README.md`'s **IPSC Shooter Log Overall Results** bullet to say competitors are ranked within their
  division, and say once that competitor category is stored but does not split the rankings — done differently: the
  bullet says "whatever their competitor category", and nothing says the category is still stored
- [x] Leave `HISTORY.md` and the per-version release notes unchanged, as they record what each version did at the
  time — done

**Shooter log overall source docs** *(improvement-plan.md → Gap #58)* — ✅ Closed in v18.2.1

- [x] Reword the **Shooter Logs** row of `ARCHITECTURE.md`'s System Overview to say overall results are calculated from
  the log's matches' match competitors, not their shooter results — done
- [x] Check `README.md`'s **IPSC Shooter Log Overall Results** bullet still reads correctly once the row is
  reworded — done, it names no source and needed no change
- [x] Check the Release Checklist's reverse-sync carries the wording into the release's documentation when the version
  that ships this change is cut — done

---

## 🟡 Partially Completed

A gap moves here once at least one of its items is checked, but the block as a whole isn't fully checked off yet —
matching `improvement-plan.md`'s "🟡 Partially Completed" section — and moves on to ✅ Completed once every item is
checked and the gap's own header there carries a "✅ Closed" suffix.

*No gaps are currently partially completed.*

---

## ⚪ Open

*No gaps are currently open.*

When checking an item off, add a short note after it if it was fulfilled differently from its original wording
(e.g. "— done differently: ..."), or strike it through (`~~...~~`) with a note if it became unnecessary.

---

Check items off in place as work lands; don't delete a task outright. When a gap's first item gets checked, move its
whole block from ⚪ Open into 🟡 Partially Completed; once every item under it is checked, move the block again into
✅ Completed and mark the gap closed there (e.g. strike it through with a "✅ Closed in vX.Y.Z" note) — matching
whatever change was made to its section in `improvement-plan.md`, per that document's Success Criteria.
