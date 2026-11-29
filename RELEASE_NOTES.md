# Release Notes – Version 18.3.1

**Release Date:** November 29, 2026 **Status:** ✨ Stable

---

## 🎯 Theme

**Cutting Percentages Off, and Counting the Best Six**

Version 18.3.1 is a patch release. A percentage was rounded half up, so a competitor on `2` of `3` points showed
`66.67` and one a hair short of the winner could show `100.00`, and a shooter log's overall averaged a competitor's best
four match percentages, rounded half up. Percentages, including an overall's average, are now cut off at their scale and
never rounded up, and an overall averages the best six match percentages in the log. A new migration marks every stored
result as not yet calculated, so existing data is calculated again by the new rules the next time it is requested, and
the startup recalculation also picks up a match or shooter log with a competitor who scored but has no result at all.
No endpoint, request field or response field is added, removed or changed, so it is a patch release, though the values
clients read can differ.

---

## ⭐ Key Highlights

### ✂️ Percentages Cut Off, Not Rounded

- `NumberUtil.calculatePercentage` divides and scales with `RoundingMode.DOWN` instead of `HALF_UP`, so `2` of `3` is
  `66.66` at a scale of two rather than `66.67`
- It takes the whole before the part, `(whole, part, scale)` instead of `(part, whole, scale)`, so
  `IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl` pass the winner's points first
- `NumberUtil.formatBigDecimal` rounds down too, so a formatted percentage or points value is cut off towards zero, such
  as `99.995` as `99.99` rather than `100.00`

### 6️⃣ The Best Six Matches Count

- `IpscShooterLogOverallServiceImpl` cuts an overall's average off with `RoundingMode.DOWN` too, so `99.9966` is
  `99.99` rather than `100.00`
- `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is raised from four to six, so a competitor's overall in a shooter log
  averages their best six match percentages, or all of them if they have fewer
- The OpenAPI description of `POST /ipsc/shooter-log-overall-results/logs/{shooterLogId}` reads the number from the
  constant instead of saying "four", so it stays true when the constant changes

### 🔄 Existing Results Marked for Recalculation

- `V11_17_0__mark_results_for_recalculation_by_new_rules.sql` clears `date_calculated` on `shooter_result`,
  `match_result` and `shooter_log_overall`, which the services treat as out of date, so the next calculation of a match
  or shooter log uses the new rounding and best-match rules
- No row is deleted, so the old results are still returned until each is recalculated

### 🏁 Startup Recalculation Finds More

- `StartupRecalculationRunner` also recalculates a match, and a shooter log, that has a competitor who scored but no
  shooter result, match result or overall result at all, as there is no row to mark; a match or log found both ways is
  calculated once
- Three new repository queries find them: `ShooterResultRepository.findMatchIdsWithoutResultForScoringCompetitor`,
  `MatchResultRepository.findMatchIdsWithoutResultForScoringCompetitor` and
  `ShooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor`

---

## 📦 What's New

### Added

- **`V11_17_0__mark_results_for_recalculation_by_new_rules.sql`:** Clears `date_calculated` on `shooter_result`,
  `match_result` and `shooter_log_overall`, so each match and shooter log is calculated again by the new rounding and
  best-match rules the next time it is calculated.

### Changed

- **`NumberUtil.calculatePercentage`:** Cuts the percentage off at its scale with `RoundingMode.DOWN` instead of
  rounding it half up, and takes the whole before the part.
- **`NumberUtil.formatBigDecimal`:** Rounds down with `RoundingMode.DOWN` instead of half up.
- **`IpscConstants.SHOOTER_LOG_BEST_MATCHES`:** Raised from 4 to 6.
- **`IpscShooterLogOverallServiceImpl`:** Cuts a competitor's overall percentage off at its scale instead of rounding
  the average half up.
- **`IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl`:** Pass the winner's points before the competitor's
  to `calculatePercentage`.
- **`StartupRecalculationRunner`:** Also recalculates a match, and a shooter log, that has a competitor who scored but
  no result at all.
- **`ShooterResultRepository`, `MatchResultRepository` and `ShooterLogOverallRepository`:** New queries for the matches
  and shooter logs with a competitor with points above zero who has no result of that kind.
- **`IpscShooterLogOverallController`:** The OpenAPI description of the calculation endpoint states the number of best
  match percentages from `IpscConstants.SHOOTER_LOG_BEST_MATCHES`.
- **`flyway-migration-versioning.md`:** Adds `V11_17_0` to the Current State table.
- **Tests:** `StartupRecalculationRunnerTest`, the three repository integration tests, `NumberUtilTest`,
  `IpscShooterLogOverallServiceTest` and `IpscShooterLogOverallServiceIntegrationTest` cover the new behaviour.

### Fixed

Nothing is fixed.

### Removed

Nothing is removed.

---

## 🚀 Migration Guide

No endpoint, request field or response field changes, and nothing is removed. Deployments and clients can adopt the
release without changes:

1. **Let Flyway apply `V11_17_0`, then let the service start.** The migration runs at startup and clears
   `date_calculated` on every `shooter_result`, `match_result` and `shooter_log_overall` row, and
   `StartupRecalculationRunner` then calculates every match's shooter results and match results, and every shooter log's
   overall results, in a background thread. Startup is not delayed, but a read returns the old results until each has
   been recalculated. A calculation requested while the runner works is refused with `409 Conflict`, so a client should
   try again shortly.
2. **Expect percentages to be cut off.** A percentage that was rounded up, such as `66.67`, is now `66.66`, so a stored
   or displayed value can be lower by up to one unit of its last digit once it is next calculated.
3. **Expect overalls from the best six matches, cut off.** A competitor with more than four matches in a log can have
   a different overall percentage and rank.

---

## 📊 Statistics

- **Files Changed:** 19 against `main` before this release's history and release notes; 694 insertions and 124
  deletions
- **New Source Files:** 1 (`V11_17_0__mark_results_for_recalculation_by_new_rules.sql`)
- **New Test Files:** 0
- **Deleted Test Files:** 0
- **New Dependencies:** 0
- **Improvement Plan:** No gap added, leaving all 58 closed

---

## 🧭 Design Notes

- **Cut off, never rounded up.** A competitor's percentage must not read higher than their points earn, and a value near
  100 must not reach `100.00` unless it is, so calculating, averaging and formatting all round down.
- **Mark, don't rewrite.** The migration only clears `date_calculated`, as `V11_15_0` and `V11_16_0` did, so no ranking
  logic is duplicated in SQL and the services recalculate each match and log with the current code.
- **A competitor with no row has nothing to mark.** A migration cannot flag a result that does not exist, so the startup
  runner also looks for a competitor who scored and has no result, and calculates that match or log as well.
- **The count is a constant.** The OpenAPI text reads `IpscConstants.SHOOTER_LOG_BEST_MATCHES`, so the next change
  to the number does not leave the documentation behind.
- **A PATCH.** No endpoint, request field or response field is added, removed or changed, and the only `Added` entry
  is a migration, so `AGENTS.md`'s Semantic Versioning rules classify it as a patch even though the calculated values
  differ.

---

## 🧪 Testing

- `./mvnw clean verify -Pcoverage` passes: 1,580 tests with no failures or errors, 3 of them skipped
  because `FlywayMysqlMigrationTest` runs only where `FLYWAY_MYSQL_URL` is set, and it meets the 97% line and branch
  minimums, at 98.6% line and 99.5% branch coverage.
- `NumberUtilTest` expects percentages and formatted values to be cut off, with tests for dropped digits, a negative
  part, a part equal to the whole, and a value that needs no rounding.
- A new overall test expects an average of `99.9966` to be `99.99` rather than `100.00`.
- The overall tests build one more match than `IpscConstants.SHOOTER_LOG_BEST_MATCHES` counts and derive the expected
  averages, matches and rows from it, instead of assuming four.
- New tests cover the startup runner recalculating a match and a shooter log with a scoring competitor who has no
  result, calculating one found both ways once, and the three queries that find them.

---

## 🐛 Known Issues

- A bulk competitor row without a club number always creates a competitor, so re-importing a file of such rows, as
  every row for a home club other than HPSC's is, creates them again.
- A match or shooter log that cannot be recalculated at startup keeps its old results, with a warning in the log, until
  it is recalculated by a later start or a calculation request.
- The startup recalculation runs in the background, so reads made while it works can still return old ranks, and the
  two calculation `POST`s are refused with `409 Conflict` until it finishes; stopping the application during it leaves
  the rest marked, to be recalculated on the next start.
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

Version 18.3.1 cuts calculated and formatted percentages off instead of rounding them, averages a competitor's best six
matches in a shooter log instead of the best four, marks stored results for recalculation by the new rules, and has the
startup recalculation also pick up a match or log with a scoring competitor who has no result. It leaves the improvement
plan with all 58 gaps closed and none open.
