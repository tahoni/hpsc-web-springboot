# HPSC Website Backend Evolution Overview

The full Phase-by-phase narrative of the HPSC Website Backend project's evolution, one entry per release —
split out from [`HISTORY.md`](/HISTORY.md) to keep that file a manageable size, since this section alone had grown
to roughly half of it. See `HISTORY.md`'s [📅 Historical Timeline](/HISTORY.md#-historical-timeline) for the
same releases summarised more concisely, and its [🎯 Major Milestones](/HISTORY.md#-major-milestones) for each
release's headline achievement.

---

## 📖 Evolution Overview

The HPSC Website Backend project has evolved through distinct phases, each addressing specific architectural and feature
requirements:

Phases 1 to 7 (versions 1.0.0 to 4.1.0) are archived, unchanged, in
[`documentation/archive/v1-v4/EVOLUTION_OVERVIEW_v1-v4.md`](/documentation/archive/v1-v4/EVOLUTION_OVERVIEW_v1-v4.md).

Phases 8 to 18 (versions 5.0.0 to 7.4.1) are archived, unchanged, in
[`documentation/archive/v5-v7/EVOLUTION_OVERVIEW_v5-v7.md`](/documentation/archive/v5-v7/EVOLUTION_OVERVIEW_v5-v7.md).

Phases 19 to 43 (versions 8.0.0 to 9.1.0) are archived, unchanged, in
[`documentation/archive/v8-v9/EVOLUTION_OVERVIEW_v8-v9.md`](/documentation/archive/v8-v9/EVOLUTION_OVERVIEW_v8-v9.md).

Phases 44 to 50 (versions 10.0.0 to 13.3.0) are archived, unchanged, in
[`documentation/archive/v10-v13/EVOLUTION_OVERVIEW_v10-v13.md`](/documentation/archive/v10-v13/EVOLUTION_OVERVIEW_v10-v13.md).

Phases 51 to 60 (versions 14.0.0 to 16.4.1) are archived, unchanged, in
[`documentation/archive/v14-v16/EVOLUTION_OVERVIEW_v14-v16.md`](/documentation/archive/v14-v16/EVOLUTION_OVERVIEW_v14-v16.md).

Phases 61 to 66 (versions 17.0.0 to 18.3.1) are archived, unchanged, in
[`documentation/archive/v17-v18/EVOLUTION_OVERVIEW_v17-v18.md`](/documentation/archive/v17-v18/EVOLUTION_OVERVIEW_v17-v18.md).

---

### Phase 67: Naming Results for Competitors and Scoring by Percentage (v19.0.0)

**Domain**

- `ShooterResult`, `ShooterLogOverall` and `ShooterLog` become `CompetitorResult`, `CompetitorLog` and
  `ShooterLogPeriod`; `ShooterLogPeriod` gains a nullable `bestMatchesCount` and `CompetitorLog`'s unique constraint
  includes `division`
- `MatchResult` is removed with `MatchResultRepository`

**Database**

- `V11_18_0` drops `match_result` and `V11_19_0` adds `shooter_log.best_matches_count`
- `V11_20_0`, `V11_22_0` and `V11_24_0` rename the tables, join tables, columns and keys; `V11_21_0` and `V11_23_0`
  empty `competitor_result` and `competitor_log`, the latter adding `division` to the unique key
- `V11_25_0` clears `date_calculated` on both, so each is calculated again by the new rules

**Services**

- `IpscCompetitorResultServiceImpl` includes every match competitor, takes the percentage from the match competitor's
  `percentage` cut off at two places and ranks by it
- `IpscCompetitorLogServiceImpl` calculates one log per competitor and division from the match's competitor results,
  and the retrieve methods of both services calculate first and throw `RecalculationInProgressException` during the
  startup recalculation; a calculation for a period with a match outside its dates deletes its competitor logs before
  refusing
- `IpscShooterLogPeriodServiceImpl` stores a null or zero `bestMatchesCount` as null, so every match counts
- `IpscMatchResultService` and its controller are removed, and `StartupRecalculationRunner` no longer recalculates
  match results

**Cleanup**

- `NumberUtil.calculatePercentage`, `IpscConstants.SHOOTER_LOG_BEST_MATCHES`,
  `CompetitorHelpers.getCompetitorNumberAsInteger`, `StartupRecalculationStatus.isRunning` and unused repository methods
  are removed

**Documentation**

- Versions 17.0.0 to 18.3.1 are archived, unchanged, in `documentation/archive/v17-v18/`, with their release notes
  and pull request descriptions

**Build & Metadata**

- Improvement plan: no gap is added, leaving all 58 gaps closed and none open
- Project version bumped to 19.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Naming results for what they describe, scoring by the percentage the match competitor already holds, and scoping the
  release as a MAJOR because three endpoint families are renamed and one removed

**Test Coverage:**

- The suite stands at 1,543 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.4% and
  branch coverage at 99.5%; the tests of removed or renamed classes are removed or renamed with them
