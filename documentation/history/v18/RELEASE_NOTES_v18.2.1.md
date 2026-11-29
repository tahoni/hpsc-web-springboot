# Release Notes – Version 18.2.1

**Release Date:** November 29, 2026 **Status:** ✨ Stable

---

## 🎯 Theme

**Calculating From Match Competitors, For Everyone Who Scored**

Version 18.2.1 is a patch release. A shooter log's overall results were built from each match's shooter results, which
meant every match's shooter results had to be calculated first, and shooter results, match results and overall results
left out any competitor who was not verified. An overall is now calculated straight from the log's matches' match
competitors, using their match percentage, and is recalculated by the same five-minute update rule the other results
use. Shooter results, match results and overall results now include every competitor who scored, whether or not they
are verified, so the bulk match competitor import no longer warns that an unverified competitor's entry is left out.
The release also drops two `pom.xml` version pins that Spring Boot 4.2.0 now manages at the same version. No request
field or response field changes and nothing is added or deprecated, so it is a patch release.

---

## ⭐ Key Highlights

### 🧮 Overalls From Match Competitors

- `IpscShooterLogOverallServiceImpl` reads the `match_competitor` rows of a log's matches, through the new
  `MatchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch`, instead of the `shooter_result` rows
- A competitor's best matches, average and rank use `MatchCompetitor.percentage`, and the service no longer calculates
  each match's shooter results first, so it no longer depends on `IpscShooterResultService` or
  `ShooterResultRepository`

### 🔄 Recalculated by the Five-Minute Rule

- An overall is recalculated when a match competitor, a match or the shooter log was updated at least five minutes
  after the oldest overall was calculated, the rule `IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl`
  already use
- A missing overall, a competitor with none, or an overall calculated from other matches still forces a recalculation

### 👥 Everyone Who Scored Is Included

- Shooter results, match results and overall results no longer filter on a competitor being verified; a competitor with
  points above zero is ranked whether or not they are verified, and a result is stale only once its competitor has no
  points
- `IpscMatchCompetitorServiceImpl.createMatchCompetitors` returns an empty message for an unverified competitor's row,
  as its entry is no longer left out of results

### 📚 Documentation That Keeps Up

- The Javadoc and OpenAPI text of the services and controllers, `README.md` and `ARCHITECTURE.md` describe the new
  behaviour, and tests stop asserting the exact wording of generated messages
- Improvement plan Gap #58 is added and closed, leaving all 58 gaps closed

---

## 📦 What's New

### Added

Nothing is added.

### Changed

- **`IpscShooterLogOverallServiceImpl`:** Calculates a competitor's overall from their `match_competitor` rows,
  averaging `MatchCompetitor.percentage`, instead of from `shooter_result`, and recalculates it when a match competitor,
  a match or the log was updated at least five minutes after the oldest overall was calculated.
- **`IpscShooterResultServiceImpl`, `IpscMatchResultServiceImpl` and `IpscShooterLogOverallServiceImpl`:** Calculate
  results for every competitor who scored, whether or not the competitor is verified. An unverified competitor's
  existing result or overall is no longer removed.
- **`IpscMatchCompetitorServiceImpl.createMatchCompetitors`:** No longer adds a message to the row of an unverified
  competitor.
- **`MatchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch`:** New query fetch-joining the competitor and
  match of the match competitors of several matches.
- **`pom.xml`:** Drops the `h2.version` override and the pinned `mysql-connector-j` version, as Spring Boot 4.2.0
  manages the same `2.5.252` and `26.10.0`.
- **Javadoc, OpenAPI text, `README.md` and `ARCHITECTURE.md`:** Describe the new behaviour. Closes improvement plan
  Gap #58.
- **Tests:** Request validation, helper and service tests check that a message is present, or the IDs and dates it
  names, instead of its exact wording, and unused imports and `@Slf4j` are removed from six test classes.

### Fixed

Nothing is fixed.

### Removed

Nothing is removed.

---

## 🚀 Migration Guide

No endpoint, request field or response field changes, and nothing is removed. Deployments and clients can adopt the
release without changes:

1. **Expect unverified competitors in results.** A match's shooter results, match results and a log's overall results
   now include competitors who are not verified, once each is next calculated with
   `POST /ipsc/shooter-results/matches/{matchId}`, `POST /ipsc/match-results/matches/{matchId}` or
   `POST /ipsc/shooter-log-overall-results/logs/{shooterLogId}`. No migration marks existing rows, so a read returns the
   old results until then.
2. **Expect overall percentages from match percentages.** An overall is now the average of a competitor's best match
   percentages from `match_competitor`, so a value can differ from before once it is next calculated.
3. **Expect no warning for an unverified competitor.** A client that read the bulk match competitor import's `message`
   for "is not verified" will no longer see it.

---

## 📊 Statistics

- **Files Changed:** 44 against `main` before this release's history and release notes; 369 insertions and 369
  deletions
- **New Source Files:** 0
- **New Test Files:** 0
- **Deleted Test Files:** 0
- **New Dependencies:** 0
- **Improvement Plan:** Gap #58 added and closed, leaving all 58 closed

---

## 🧭 Design Notes

- **Read the source, not a derived table.** An overall averages match percentages, which `match_competitor` already
  holds, so reading it removes the need for every match's shooter results to be calculated first and one more thing
  that can be out of date.
- **One staleness rule.** The overall now uses the five-minute update threshold the shooter and match results use,
  rather than comparing calculation dates, so all three decide in the same way when to recalculate.
- **Verification does not decide who is ranked.** A competitor who scored is ranked; `isVerified` stays on the
  competitor, set through the competitor endpoints, but no longer changes a result.
- **A PATCH.** No request or response field is added, removed or changed and nothing is deprecated, which `AGENTS.md`'s
  Semantic Versioning rules classify as a patch; the results clients see differ only in including unverified
  competitors.

---

## 🧪 Testing

- `./mvnw test` passes: 1,555 tests with no failures or errors, 3 of them skipped because `FlywayMysqlMigrationTest`
  runs only where `FLYWAY_MYSQL_URL` is set; `./mvnw clean verify -Pcoverage` meets the 97% line and branch minimums, at
  98.6% line and 99.5% branch coverage.
- The overall tests read match competitors and cover the five-minute threshold, and the shooter result, match result
  and overall tests expect unverified competitors to be included and ranked.
- Message assertions in the request validation, helper and service tests no longer pin generated wording.

---

## 🐛 Known Issues

- A bulk competitor row without a club number always creates a competitor, so re-importing a file of such rows, as
  every row for a home club other than HPSC's is, creates them again.
- A match or shooter log that cannot be recalculated at startup keeps its old results, with a warning in the log, until
  it is recalculated by a later start or a calculation request.
- The startup recalculation runs in the background, so reads made while it works can still return old ranks, and the
  two calculation `POST`s are refused with `409 Conflict` until it finishes; stopping the application during it leaves
  the rest marked, to be recalculated on the next start.
- Existing shooter results, match results and overalls are not marked for recalculation, so an unverified competitor
  appears in each only once its match or log is next calculated.
- `pom.xml` still overrides `tomcat.version`, `logback.version` and the Jackson BOM properties, set above Spring Boot's
  managed versions.

---

## 🔮 Future Enhancements

- Drop the remaining dependency pins once Spring Boot manages versions at least as new.
- Consider a migration that marks existing results for recalculation, so unverified competitors appear without waiting
  for each match or log to be calculated again.
- Consider a safer key than the club number for matching non-HPSC competitor rows, if re-importing them proves a
  problem.

---

## 👥 Contributors

- Leoni Lubbinge

---

## 📝 Notes

Version 18.2.1 calculates a shooter log's overall results from match competitors, recalculates them by the
five-minute update rule, includes every competitor who scored whether or not they are verified, and drops two version
pins Spring Boot now manages. It leaves the improvement plan with all 58 gaps closed and none open.
