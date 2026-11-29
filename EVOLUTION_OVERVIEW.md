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

---

### Phase 61: Reporting Failed Rows in the Competitor and Match Imports (v17.0.0)

**Controllers & Services**

- `IpscCompetitorServiceImpl.createCompetitors` and `IpscMatchServiceImpl.createMatches` save each row in its own
  transaction, so a row that is missing a required field, has an unrecognised gender, firearm type or category, names an
  unknown club or lacks a required club number is reported and skipped instead of failing the whole request with a
  `400` or `404`; a CSV that is blank or cannot be parsed still fails the request
- A competitor row that repeats a club number an earlier row of the same file already imported is reported as failed
  instead of silently updating the competitor that row just saved
- `MatchCompetitorMapper.resolveFirearmType`, `IpscMatchCompetitorServiceImpl` and `IpscShooterLogServiceImpl` lose
  branches that could never run, with no change in behaviour
- `TransactionService.saveMatches`, `saveMatchCompetitors` and `saveShooterResults` are removed with their tests, as no
  production code called them

**Models**

- `MatchBulkResponseHolder` replaces `MatchResponseHolder` and carries a `MatchBulkResponse` for every row, with its
  `rowNumber`, `success`, `message`, the created `match` and, for a failed row, a `matchRow` holding every value the row
  supplied
- `CompetitorBulkResponse` gains `rowNumber`, `success` and a `competitorRow`, and `CompetitorResponseHolder` becomes
  `CompetitorBulkResponseHolder`; `MatchCompetitorBulkResponse` and `ShooterLogBulkResponse` gain `rowNumber`
- `CompetitorRow` and `MatchRow` report a failed row's values as text, like `MatchCompetitorRow`
- `MatchResponse.warnings` is renamed `messages`

**Documentation**

- `ARCHITECTURE.md` describes the competitor and match bulk imports as saving each row in its own transaction, ending in
  the new result holders, and the controller OpenAPI text and service Javadoc say the same
- Versions 14.0.0 to 16.4.1 are archived, unchanged, in `documentation/archive/v14-v16/`, with their release notes and
  pull request descriptions

**Build & Metadata**

- Improvement plan: Gaps #51 and #52 are added and closed, leaving all 52 gaps closed and none open
- Project version bumped to 17.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Giving the competitor and match imports the per-row, report-and-continue behaviour that the match competitor and
  shooter log imports already had, and scoping the release as a MAJOR for the breaking response changes

**Test Coverage:**

- The suite stands at 1,601 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with new tests for the row classes,
  the `messages` JSON, failed rows, row numbers, a repeated club number, data integrity conflicts and CSV read failures,
  taking line coverage to 99.2% and branch coverage to 100%

---

### Phase 62: Recording the Matches Behind a Shooter Log Overall (v18.0.0)

**Database & Domain**

- `V11_13_0__create_shooter_log_overall_match.sql` creates the `shooter_log_overall_match` join table, with foreign keys
  to `shooter_log_overall` and `ipsc_match` and an index on `match_id`
- `ShooterLogOverall.matches` keeps the matches an overall was calculated from, being the competitor's best
  `SHOOTER_LOG_BEST_MATCHES` results in the shooter log
- The lazy associations of `Competitor`, `IpscMatch`, `MatchCompetitor`, `ShooterLog`, `ShooterLogOverall` and
  `ShooterResult` are left out of the generated `equals`, `hashCode` and `toString`: Hibernate compares the matches of
  an overall on commit, which read a match's lazy club and failed with a `LazyInitializationException` outside a session

**Controllers & Services**

- `IpscShooterLogOverallServiceImpl.calculateShooterLogOverall` picks each competitor's best results once, averages
  those same results, records their matches, takes equal percentages from the most recent match first and recalculates
  an overall calculated before its matches were recorded or from other matches
- `ShooterLogOverallRepository.findAllByShooterLogIdWithDetails` and `findAllWithDetails` fetch each overall's matches

**Models**

- `ShooterLogOverallResponse.matchIds` lists the identifiers of the matches an overall was calculated from

**Configuration**

- `springdoc.api-docs.enabled` and `springdoc.swagger-ui.enabled` are `false` in `application.properties` and `true` in
  `application-dev.properties`, so the OpenAPI document and Swagger UI are served only under `dev`, flagged **Breaking**

**Documentation**

- `README.md`, `AGENTS.md`, `ARCHITECTURE.md` and `CONTRIBUTING.md` say the OpenAPI document and Swagger UI are served
  only under `dev`; `ARCHITECTURE.md` lists `ShooterLogOverall`'s link to `IpscMatch` and drops the removed
  `exceptions/` test directory, and `AGENTS.md` describes the service test tiers as they are
- `@since` tags are added to the four mapper classes and 74 public and package-private methods and constructors

**Build & Metadata**

- Improvement plan: Gaps #53, #54 and #55 are added and closed, leaving all 55 gaps closed and none open
- Project version bumped to 18.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Making an overall say which matches it was calculated from, making the calculation safe once the session has closed,
  and scoping the release as a MAJOR for taking the OpenAPI document and Swagger UI off by default

**Test Coverage:**

- The suite stands at 1,495 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.6% and
  branch coverage at 99.9%; brittle tests are removed or loosened, and new cases cover the recorded matches, the fetch
  joins and the calculation without a surrounding transaction

---

### Phase 63: Ranking Competitors Across the Whole Match (v18.1.0)

**Database & Domain**

- `V11_14_0__create_match_result.sql` creates the `match_result` table, with foreign keys to `ipsc_match`, `competitor`
  and `match_competitor`
- `MatchResult` has the same structure as `ShooterResult`, and ranks a competitor in the match overall, independent of
  competitor category and division

**Controllers & Services**

- `IpscMatchResultController` serves `POST /ipsc/match-results/matches/{matchId}`,
  `GET /ipsc/match-results/matches/{matchId}` and `GET /ipsc/match-results`
- `IpscMatchResultServiceImpl` ranks a match's verified competitors with points above zero together by match points,
  shares a rank between competitors on equal points and skips the next, and sets each percentage against the winner's
  points; it recalculates only when the match, or a competitor, was updated at least five minutes after the results
  were calculated, a competitor has no result yet or a result belongs to a competitor who no longer qualifies
- `TransactionService.replaceMatchResults` saves and deletes a match's results in one transaction, flushing so a
  constraint violation surfaces from the call
- `MatchResultRepository` reads a match's results, and every match's, with their associations fetched

**Models**

- `MatchResultResponse`, `MatchResultMatchResponse` and `MatchResultResponseHolder` return a match linked to its results

**Configuration**

- `logback.version` is raised from `1.6.5` to `1.6.7`, and `h2.version` is pinned to `2.5.252`, since the `2.4.240`
  Spring Boot manages has a known vulnerability

**Documentation**

- `ARCHITECTURE.md`, `README.md` and `flyway-migration-versioning.md` describe `MatchResult`, its controller, service,
  response models and migration
- Link definitions are added for the version headings of the archived changelogs, and bracketed text that is not a
  link is escaped

**Build & Metadata**

- Improvement plan: Gap #56 is added and closed, leaving all 56 gaps closed and none open
- Project version bumped to 18.1.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Ranking each verified competitor against the whole match rather than only within their firearm type, division and
  category, and scoping the release as a MINOR for adding endpoints without changing any existing contract

**Test Coverage:**

- The suite stands at 1,537 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.7% and
  branch coverage at 99.9%; new cases cover the calculation, ranking, the staleness rule, the controller endpoints
  and the response mapping

---

### Phase 64: Ranking Competitors Within Their Division (v18.2.0)

**Services**

- `IpscShooterResultServiceImpl` ranks a match's verified competitors with points within their firearm type and
  division, and `IpscShooterLogOverallServiceImpl` ranks a shooter log's overalls within their division, instead of
  also splitting each group by competitor category; the category is still stored on every `ShooterResult` and
  `ShooterLogOverall`
- `StartupRecalculationRunner` calculates, in a background thread when the application starts, every match's shooter
  results and then every shooter log's overall results that have a row whose `date_calculated` is `null`, using two new
  repository queries; a match or log that fails is logged and skipped, so startup is not prevented
- `StartupRecalculationStatus` records that it is running, and the shooter result and shooter log overall calculations
  throw `RecalculationInProgressException`, which `ControllerAdvice` maps to `409 Conflict`, so a `POST` never writes
  the same results as the runner

**Database**

- `V11_15_0__mark_shooter_results_for_recalculation.sql` clears `date_calculated` on `shooter_result` and
  `shooter_log_overall`, which the services treat as out of date, so each match and shooter log is ranked again the next
  time it is calculated

**Configuration**

- `tomcat.version` is pinned to `11.0.29`, since the `11.0.27` Spring Boot manages has a known vulnerability

**Documentation**

- The Javadoc and OpenAPI text of both services and controllers, `ARCHITECTURE.md` and `README.md` describe the new
  ranking, closing Gap #57

**Build & Metadata**

- Improvement plan: Gap #57 is added and closed, leaving all 57 gaps closed and none open
- Project version bumped to 18.2.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Ranking competitors against the others in their division whatever their category, and scoping the release as a
  MINOR because the startup recalculation and its `409` are externally visible, though no request or response field
  changes

**Test Coverage:**

- The suite stands at 1,558 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.6% and
  branch coverage at 99.9%; the category tests now expect one ranking, a new overall test does the same, and the runner,
  its status, its two queries and the `409` have tests


---

### Phase 65: Calculating From Match Competitors, For Everyone Who Scored (v18.3.0)

**Services**

- `IpscShooterLogOverallServiceImpl` calculates a competitor's overall from their `MatchCompetitor` rows in the log's
  matches, averaging `percentage`, instead of from `ShooterResult`, so it no longer depends on `IpscShooterResultService`
  or `ShooterResultRepository`; `MatchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch` loads the rows with
  their competitor and match
- It recalculates when a match competitor, a match or the log was updated at least five minutes after the oldest overall
  was calculated, the `RECALCULATION_THRESHOLD` rule `IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl` use
- `IpscShooterResultServiceImpl`, `IpscMatchResultServiceImpl` and `IpscShooterLogOverallServiceImpl` no longer filter
  on a competitor being verified, so a result is stale only once its competitor has no points, and
  `IpscMatchCompetitorServiceImpl.createMatchCompetitors` no longer adds a message for an unverified competitor
- `StartupRecalculationRunner` also recalculates match results, using `MatchResultRepository`'s new
  `findMatchIdsWithoutDateCalculated`, and `IpscMatchResultServiceImpl` refuses a calculation with a `409` while it runs

**Database**

- `V11_16_0__mark_results_for_recalculation.sql` clears `date_calculated` on `shooter_result`, `match_result` and
  `shooter_log_overall`, which the services treat as out of date, so each match and shooter log is calculated again,
  including unverified competitors, the next time it is calculated

**Configuration**

- `h2.version` and the pinned `mysql-connector-j` version are removed from `pom.xml`, as Spring Boot 4.2.0 manages the
  same `2.5.252` and `26.10.0`

**Documentation**

- The Javadoc and OpenAPI text of the services and controllers, `README.md` and `ARCHITECTURE.md` describe the new
  behaviour, closing Gap #58

**Build & Metadata**

- Improvement plan: Gap #58 is added and closed, leaving all 58 gaps closed and none open
- Project version bumped to 18.3.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Making an overall depend only on match competitors, and ranking everyone who scored, and scoping the release as a
  MINOR because the match result calculation gains a `409` response, though no request or response field changes

**Test Coverage:**

- The suite stands at 1,559 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.6% and
  branch coverage at 99.5%; the overall tests now read match competitors and the threshold, the result tests expect
  unverified competitors to be ranked, and message assertions check IDs and dates rather than wording

---

### Phase 66: Cutting Percentages Off and Counting the Best Six (v18.3.1)

**Utilities**

- `NumberUtil.calculatePercentage` divides and scales with `RoundingMode.DOWN` instead of `HALF_UP` and takes `(whole,
  part, scale)` instead of `(part, whole, scale)`, so `IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl`
  pass the winner's points first
- `NumberUtil.formatBigDecimal` rounds down with `RoundingMode.DOWN`, so a formatted value is cut off towards zero
- `IpscShooterLogOverallServiceImpl.averagePercentage` divides with `RoundingMode.DOWN` instead of `HALF_UP`, so an
  overall's average is cut off too

**Constants**

- `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is raised from 4 to 6, and `IpscShooterLogOverallController`'s OpenAPI text
  reads it instead of a hardcoded "four"

**Database**

- `V11_17_0__mark_results_for_recalculation_by_new_rules.sql` clears `date_calculated` on `shooter_result`,
  `match_result` and `shooter_log_overall`, so each match and shooter log is calculated again by the new rules

**Services**

- `StartupRecalculationRunner` also recalculates a match, and a shooter log, that has a competitor who scored but no
  result, using `findMatchIdsWithoutResultForScoringCompetitor` on `ShooterResultRepository` and `MatchResultRepository`
  and `findShooterLogIdsWithoutOverallForScoringCompetitor` on `ShooterLogOverallRepository`

**Build & Metadata**

- Improvement plan: no gap is added, leaving all 58 gaps closed and none open
- Project version bumped to 18.3.1 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Making a percentage never read higher than it is earned, counting six matches towards an overall, and scoping the
  release as a PATCH because no request or response field changes and the only addition is a migration

**Test Coverage:**

- The suite stands at 1,580 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.6% and
  branch coverage at 99.5%; `NumberUtilTest` expects percentages and formatted values to be cut off, the overall tests
  derive their expectations from `SHOOTER_LOG_BEST_MATCHES`, and the runner and repository tests cover a scoring
  competitor with no result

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
  startup recalculation
- `IpscShooterLogPeriodServiceImpl` stores a null or zero `bestMatchesCount` as null, so every match counts
- `IpscMatchResultService` and its controller are removed, and `StartupRecalculationRunner` no longer recalculates
  match results

**Cleanup**

- `NumberUtil.calculatePercentage`, `IpscConstants.SHOOTER_LOG_BEST_MATCHES`,
  `CompetitorHelpers.getCompetitorNumberAsInteger`, `StartupRecalculationStatus.isRunning` and unused repository methods
  are removed

**Build & Metadata**

- Improvement plan: no gap is added, leaving all 58 gaps closed and none open
- Project version bumped to 19.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

**Technical Focus:**

- Naming results for what they describe, scoring by the percentage the match competitor already holds, and scoping the
  release as a MAJOR because three endpoint families are renamed and one removed

**Test Coverage:**

- The suite stands at 1,543 tests, three skipped unless `FLYWAY_MYSQL_URL` is set, with line coverage at 98.4% and
  branch coverage at 99.5%; the tests of removed or renamed classes are removed or renamed with them
