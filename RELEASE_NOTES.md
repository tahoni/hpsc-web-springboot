# Release Notes – Version 19.0.0

**Release Date:** November 29, 2026 **Status:** ✨ Stable

---

## 🎯 Theme

**Naming Results for Competitors, and Scoring by Percentage**

Version 19.0.0 is a major release. Shooter results, shooter log overalls and shooter logs were named for how they were
first built, not for what they hold, so they are renamed competitor results, competitor logs and shooter log periods in
code, tables and endpoints. The match result and its endpoints are removed. A competitor result now takes the match
competitor's own percentage and includes competitors without points, a competitor log is calculated per division from
competitor results, and a shooter log period can say how many of a competitor's best matches count. Retrieving results
brings them up to date first. Because three endpoint families are renamed and one is removed, existing callers break,
so it is a major release.

---

## ⭐ Key Highlights

### 🏷️ Results Named for Competitors

- `ShooterResult` becomes `CompetitorResult`, and `/ipsc/shooter-results` becomes `/ipsc/competitor-results`
- `ShooterLogOverall` becomes `CompetitorLog`, and `/ipsc/shooter-log-overall-results` becomes
  `/ipsc/competitor-log-results`
- `ShooterLog` becomes `ShooterLogPeriod`, `/ipsc/shooter-logs` becomes `/ipsc/shooter-log-periods`, and `shooterLogId`
  and the CSV column `ShooterLogId` become `shooterLogPeriodId` and `ShooterLogPeriodId`
- Repositories, services, controllers, models, packages and `TransactionService` methods are renamed with them

### 🗑️ Match Results Removed

- `MatchResult`, `MatchResultRepository`, `IpscMatchResultService`, `IpscMatchResultController` and the response
  models are removed, with `POST /ipsc/match-results/matches/{matchId}`, `GET /ipsc/match-results/matches/{matchId}`
  and `GET /ipsc/match-results`
- `V11_18_0__drop_match_result.sql` drops the `match_result` table, and its rows are not kept

### 📈 Scoring by the Match Competitor's Percentage

- `IpscCompetitorResultServiceImpl` includes every match competitor; one with no or zero points, or no percentage, is
  saved with no percentage and no rank
- A result's `percentageInLog` is the match competitor's `percentage` multiplied by 100 and cut off at two decimal
  places, and competitors are ranked by it, highest first
- `IpscCompetitorLogServiceImpl` calculates one competitor log per competitor and division from the match's competitor
  results, averaging the best `percentageInLog` values, with a match without a percentage counting as zero

### 🔢 A Best Matches Count per Shooter Log Period

- `ShooterLogPeriod.bestMatchesCount` is a nullable `Integer`, at least 1 when given, in the requests, responses, rows
  and bulk CSV imports
- A competitor log averages that many of a competitor's best matches, or every match when it is null; a create or
  replace that leaves it out or gives zero stores null
- `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is removed

### 🔄 Results Brought Up to Date on Retrieval

- `getCompetitorResults`, `getAllCompetitorResults`, `getCompetitorLogResults` and `getAllCompetitorLogResults`
  calculate first, which returns stored results as they are when they are up to date
- They throw `RecalculationInProgressException` during the startup recalculation, so the `GET` endpoints return `409`
- A calculation for a shooter log period with a match outside its dates is refused and deletes the period's competitor
  logs, so a retrieve returns none instead of logs calculated before the match moved
- `V11_25_0` marks every stored result for recalculation by the new rules

---

## 📦 What's New

### Added

- **`V11_19_0__add_shooter_log_best_matches_count.sql`:** Adds the nullable `best_matches_count` column to
  `shooter_log`, which `V11_24_0` then renames `shooter_log_period`.
- **`ShooterLogPeriod.bestMatchesCount`:** Nullable `Integer` mapped to `shooter_log_period.best_matches_count`.
- **`bestMatchesCount`:** On the shooter log period request, patch request, response and row models, and the
  `BestMatchesCount` CSV column.
- **Migrations `V11_20_0` to `V11_25_0`:** Rename `shooter_result`, `shooter_log_overall` and `shooter_log` and their
  join tables, columns and keys, empty `competitor_result` and `competitor_log`, add `division` to the competitor log's
  unique key and mark results for recalculation.

### Changed

- **`ShooterResult`, `ShooterLogOverall` and `ShooterLog`:** **Breaking:** Renamed `CompetitorResult`, `CompetitorLog`
  and `ShooterLogPeriod`, with their endpoints, request and response fields.
- **`IpscCompetitorResultServiceImpl`:** Includes every match competitor and ranks by the match competitor's percentage.
- **`IpscCompetitorLogServiceImpl`:** Calculates per competitor and division from competitor results.
- **`IpscShooterLogOverallServiceImpl` and `IpscShooterLogPeriodServiceImpl`:** Use `bestMatchesCount` instead of a
  fixed number of best matches.
- **Retrieve methods:** Calculate first and throw `RecalculationInProgressException` during the startup recalculation.
- **`CompetitorLogRepository` and `CompetitorResultRepository`:** Queries follow the new rules;
  `findMatchIdsWithoutResultForScoringCompetitor` is now `findMatchIdsWithoutResultForMatchCompetitor`.
- **`CompetitorLog`:** Its unique constraint includes `division`.
- **`IpscCompetitorLogServiceImpl`:** Deletes a shooter log period's competitor logs when a calculation finds a match
  outside the period's dates, and still refuses it.
- **`flyway-migration-versioning.md`:** Adds `V11_18_0` to `V11_25_0` to the Current State table.
- **`documentation/archive/v17-v18/`:** Archives the 17.0.0 to 18.3.1 changelog, history and evolution entries and
  those versions' release notes and pull request descriptions, so `documentation/history/` starts at 19.0.0.
- **Tests:** Renamed, removed and added with the classes they cover.

### Fixed

Nothing is fixed.

### Removed

- **`MatchResult` and its endpoints:** **Breaking:** The entity, repository, service, controller, response models,
  `TransactionService.replaceMatchResults` and the `/ipsc/match-results` endpoints, with the `match_result` table.
- **`IpscConstants.SHOOTER_LOG_BEST_MATCHES`, `NumberUtil.calculatePercentage` and
  `CompetitorHelpers.getCompetitorNumberAsInteger`:** Nothing uses them any more.
- **`StartupRecalculationStatus.isRunning` and unused repository methods:** Only tests called them, or nothing did.

---

## 🚀 Migration Guide

1. **Update callers to the new paths.** `/ipsc/shooter-results` is `/ipsc/competitor-results`,
   `/ipsc/shooter-log-overall-results` is `/ipsc/competitor-log-results` and `/ipsc/shooter-logs` is
   `/ipsc/shooter-log-periods`.
2. **Rename the shooter log field.** `shooterLogId`, in requests, responses and path variables, is `shooterLogPeriodId`,
   and the bulk CSV column `ShooterLogId` is `ShooterLogPeriodId`.
3. **Stop calling `/ipsc/match-results`.** It no longer exists, and its table is dropped with its rows.
4. **Let Flyway apply `V11_18_0` to `V11_25_0`, then let the service start.** `competitor_result` and `competitor_log`
   are emptied and every match and shooter log period is calculated again, so results are rebuilt rather than carried
   over.
5. **Expect `409` on the `GET` endpoints.** The competitor result and log `GET` endpoints return `409 Conflict` while
   the startup recalculation runs, so a client should try again shortly.
6. **Expect different percentages and ranks.** A result's percentage is now the match competitor's percentage, and an
   overall averages `bestMatchesCount` matches, or every match when it is null, so values can change.

---

## 📊 Statistics

- **Files Changed:** 133 against `main`; 7,788 insertions and 9,058 deletions
- **New Source Files:** 8 migrations (`V11_18_0` to `V11_25_0`), the rest being renames
- **New Test Files:** 9
- **Deleted Test Files:** 14
- **New Dependencies:** 0
- **Improvement Plan:** No gap added, leaving all 58 closed

---

## 🧭 Design Notes

- **Name results for what they hold.** A competitor's result and a competitor's log say who they describe, and a shooter
  log period says it is a date range, so the endpoints no longer imply a shooter log that covers one.
- **One source of percentage.** The match competitor's percentage is already calculated and cut off, so results reuse it
  instead of recomputing points as a share of the winner's.
- **Rebuild, don't convert.** Migrations empty the two result tables, since their old values follow different rules, and
  the services calculate each match and log again with the current code.
- **A MAJOR.** Three endpoint families are renamed and one removed, so `AGENTS.md`'s Semantic Versioning rules classify
  it as a major release, with each change flagged **Breaking** in `CHANGELOG.md` as it landed.

---

## 🧪 Testing

- `./mvnw clean verify -Pcoverage` passes: 1,543 tests with no failures or errors, 3 of them skipped because
  `FlywayMysqlMigrationTest` runs only where `FLYWAY_MYSQL_URL` is set, and it meets the coverage minimums, at 98.4%
  line and 99.5% branch coverage.
- The competitor result and log service tests cover competitors without points, ranking by percentage and calculating
  per division.
- The shooter log period tests cover a null, zero, negative and valid `bestMatchesCount`.
- The retrieve tests cover calculating first and the `409` during a startup recalculation.
- Tests of the removed match result and unused methods are removed with them.

---

## 🐛 Known Issues

- A bulk competitor row without a club number always creates a competitor, so re-importing a file of such rows, as
  every row for a home club other than HPSC's is, creates them again.
- A match or shooter log period that cannot be recalculated at startup keeps its old results, with a warning in the
  log, until its results are next retrieved or calculated, which recalculates them, or a later start does.
- The startup recalculation runs in the background, so the calculation `POST`s and the result `GET`s are refused with
  `409 Conflict` until it finishes; stopping the application during it leaves the rest marked, to be recalculated when
  they are next retrieved or calculated, or on the next start.
- `pom.xml` still overrides `tomcat.version`, `logback.version` and the Jackson BOM properties, set above Spring Boot's
  managed versions.

---

## 🔮 Future Enhancements

- Drop the remaining dependency pins once Spring Boot manages versions at least as new.
- Consider a safer key than the club number for matching non-HPSC competitor rows, if re-importing them proves a
  problem.

---

## 👥 Contributors

- Leoni Lubbinge

---

## 📝 Notes

Version 19.0.0 renames shooter results, shooter log overalls and shooter logs competitor results, competitor logs and
shooter log periods, removes the match result, scores competitors by the match competitor's percentage and adds a
`bestMatchesCount` to the shooter log period. It leaves the improvement plan with all 58 gaps closed and none open.
