# HPSC Website Backend History Archive (v17.0.0 – v18.3.1)

The per-version narrative history of versions 17.0.0 to 18.3.1 of the HPSC Website Backend project, archived from
[`HISTORY.md`](/HISTORY.md) to keep that file a manageable size. The entries are moved unchanged, grouped under
the `HISTORY.md` section each came from. See [`HISTORY.md`](/HISTORY.md) for the sections that span every
version (Feature Timeline, Key Learnings, Project Philosophy Evolution and Conclusion) and for versions 19.0.0 onwards,
[`CHANGELOG_v17-v18.md`](/documentation/archive/v17-v18/CHANGELOG_v17-v18.md) for the archived change log,
[`EVOLUTION_OVERVIEW_v17-v18.md`](/documentation/archive/v17-v18/EVOLUTION_OVERVIEW_v17-v18.md) for the archived
Phase-by-phase narrative, [`HISTORY_v14-v16.md`](/documentation/archive/v14-v16/HISTORY_v14-v16.md) for versions
14.0.0 to 16.4.1, [`HISTORY_v10-v13.md`](/documentation/archive/v10-v13/HISTORY_v10-v13.md) for versions 10.0.0
to 13.3.0, [`HISTORY_v8-v9.md`](/documentation/archive/v8-v9/HISTORY_v8-v9.md) for versions 8.0.0 to 9.1.0,
[`HISTORY_v5-v7.md`](/documentation/archive/v5-v7/HISTORY_v5-v7.md) for versions 5.0.0 to 7.4.1 and
[`HISTORY_v1-v4.md`](/documentation/archive/v1-v4/HISTORY_v1-v4.md) for versions 1.0.0 to 4.1.0.

---

## Table of Contents

- [📅 Historical Timeline](#-historical-timeline)
- [🎯 Major Milestones](#-major-milestones)
- [🛤️ Future Roadmap Implications](#-future-roadmap-implications)

---

## 📅 Historical Timeline

### Version 18.3.1 (November 29, 2026)

**Theme:** Cutting Percentages Off, and Counting the Best Six

**Key Focus:**

- `NumberUtil.calculatePercentage` cuts a percentage off at its scale with `RoundingMode.DOWN` instead of rounding it
  half up, and takes the whole before the part, so `IpscShooterResultServiceImpl` and `IpscMatchResultServiceImpl` pass
  the winner's points first and a competitor's percentage is never rounded up
- `NumberUtil.formatBigDecimal` rounds down as well, so a formatted percentage or points value is cut off towards zero
  and `99.995` is `99.99` rather than `100.00`, and `IpscShooterLogOverallServiceImpl` cuts a competitor's overall
  average off too, so no percentage is rounded up
- `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is raised from four to six, so a competitor's overall averages their best six
  match percentages in the log, and the calculation endpoint's OpenAPI text reads the constant instead of saying "four"
- `V11_17_0` clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`, so the services
  treat every stored result as out of date and calculate each match and shooter log again by the new rules the next
  time it is calculated
- `StartupRecalculationRunner` also recalculates a match, and a shooter log, that has a competitor who scored but no
  result at all, which a migration has no row to mark, through three new repository queries; a match or log found both
  ways is calculated once
- Scoped as `v18.3.1` **PATCH**: no endpoint, request field or response field is added, removed or changed, and the only
  `Added` entry is a migration, though the percentages and overalls clients read can differ
- Improvement plan: no gap is added, leaving all 58 gaps closed and none open
- The suite stands at 1,580 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 18.3.1 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

### Version 18.3.0 (November 29, 2026)

**Theme:** Calculating From Match Competitors, For Everyone Who Scored

**Key Focus:**

- `IpscShooterLogOverallServiceImpl` calculates a competitor's overall from their `match_competitor` rows in the log's
  matches, averaging `MatchCompetitor.percentage`, instead of from `shooter_result`, so it no longer needs each match's
  shooter results to be calculated first; `MatchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch` loads
  them
- A shooter log's overall results are recalculated when a match competitor, a match or the log was updated at least
  five minutes after the oldest overall was calculated, the same rule the shooter and match results use
- Shooter results, match results and shooter log overall results include every competitor who scored, whether or not
  the competitor is verified, so verification no longer decides who is ranked; the bulk match competitor import stops
  warning that an unverified competitor's entry is left out
- The Javadoc and OpenAPI text, `README.md` and `ARCHITECTURE.md` describe the new behaviour, and tests stop asserting
  the exact wording of generated messages
- `V11_16_0` clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`, so the services
  treat every stored result as out of date and calculate each match and shooter log again, including unverified
  competitors, the next time it is calculated; `StartupRecalculationRunner` does so in the background for shooter
  results, match results and overalls, and the match result calculation is refused with a `409` while it runs
- `pom.xml` drops the `h2.version` override and the pinned `mysql-connector-j` version, which Spring Boot 4.2.0 now
  manages at the same `2.5.252` and `26.10.0`
- Scoped as `v18.3.0` **MINOR**: no request field or response field is added, removed or changed, but the match
  result calculation endpoint gains a `409 Conflict` response while the startup recalculation runs, an externally
  visible addition; the results clients see also differ in including unverified competitors
- Improvement plan: Gap #58 is added and closed, leaving all 58 gaps closed and none open
- The suite stands at 1,559 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 18.3.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

### Version 18.2.0 (November 26, 2026)

**Theme:** Ranking Competitors Within Their Division

**Key Focus:**

- `IpscShooterResultServiceImpl` ranks a match's verified competitors within their firearm type and division only, and
  `IpscShooterLogOverallServiceImpl` ranks a shooter log's competitors within their division only; competitor category
  no longer splits either ranking, though it is still stored on every row
- The Javadoc and OpenAPI descriptions of both services and controllers describe the new ranking, and `ARCHITECTURE.md`
  and `README.md` stop saying results are ranked per competitor category
- `V11_15_0` clears `date_calculated` on `shooter_result` and `shooter_log_overall`, so the services treat every stored
  result as out of date and rank each match and shooter log again, without category, the next time it is calculated
- `StartupRecalculationRunner` calculates every match, and then every shooter log, with a row whose `date_calculated`
  is `null` in a background thread when the application starts, logging and skipping one that fails, so existing data is
  ranked without a request and startup is not delayed;
  until it finishes, a calculation request is refused with `409 Conflict` so it never writes the same results
- `pom.xml` pins `tomcat.version` to `11.0.29`, after the `11.0.27` Spring Boot manages was found to have a known
  vulnerability
- Scoped as `v18.2.0` **MINOR**: no endpoint, request field or response field is added, removed or changed, but the
  startup recalculation and the `409 Conflict` the two calculation endpoints answer while it runs are externally visible
  additions, and the rank and percentage values clients see can differ for competitors in different categories
- Improvement plan: Gap #57 is added and closed, leaving all 57 gaps closed and none open
- The suite stands at 1,558 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 18.2.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

### Version 18.1.0 (November 15, 2026)

**Theme:** Ranking Competitors Across the Whole Match

**Key Focus:**

- `MatchResult` and its `match_result` table (`V11_14_0`) hold each verified competitor's result in a match overall,
  ranked against every other competitor in the match with no split by firearm type, division or competitor category
- `IpscMatchResultController` serves `POST /ipsc/match-results/matches/{matchId}` to calculate a match's results,
  `GET /ipsc/match-results/matches/{matchId}` to read them and `GET /ipsc/match-results` to read every match's;
  `IpscMatchResultService`, `MatchResultRepository` and `TransactionService.replaceMatchResults` sit behind it
- Competitors on equal points share a rank and the next rank is skipped, and each percentage is the competitor's points
  as a percentage of the winner's; results are recalculated only once the match or one of its competitors was updated
  at least five minutes after they were calculated
- `ARCHITECTURE.md`, `README.md` and `flyway-migration-versioning.md` describe `MatchResult`, its endpoints and the
  migration
- `pom.xml` raises `logback.version` to `1.6.7` and pins `h2.version` to `2.5.252`, after the `2.4.240` Spring Boot
  manages was found to have a known vulnerability
- Link definitions are added for the version headings of the archived changelogs, and bracketed text that is not a link
  is escaped, so no link label is left unresolved
- Scoped as `v18.1.0` **MINOR**: the new endpoints are backward-compatible additions and nothing in the public API is
  removed or changed
- Improvement plan: Gap #56 is added and closed, leaving all 56 gaps closed and none open
- The suite stands at 1,537 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 18.1.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

### Version 18.0.0 (November 14, 2026)

**Theme:** Recording the Matches Behind a Shooter Log Overall

**Key Focus:**

- `ShooterLogOverall.matches` records the matches an overall was calculated from, being the competitor's best
  `SHOOTER_LOG_BEST_MATCHES` results by percentage, in the new `shooter_log_overall_match` table (`V11_13_0`), and
  `ShooterLogOverallResponse.matchIds` returns them
- `IpscShooterLogOverallServiceImpl.calculateShooterLogOverall` picks those results once and averages the same ones,
  takes equal percentages from the most recent match first, and treats an overall calculated before its matches were
  recorded, or from other matches, as out of date; `ShooterLogOverallRepository` fetches the matches with each overall
- The lazy associations of `Competitor`, `IpscMatch`, `MatchCompetitor`, `ShooterLog`, `ShooterLogOverall` and
  `ShooterResult` are left out of the generated `equals`, `hashCode` and `toString`, after Hibernate's comparison of an
  overall's matches on commit read a match's lazy club and failed with a `LazyInitializationException`
- The OpenAPI document and Swagger UI are off by default and on only under the `dev` profile, flagged **Breaking** in
  `CHANGELOG.md`; `README.md`, `AGENTS.md`, `ARCHITECTURE.md` and `CONTRIBUTING.md` say so
- Brittle tests are removed or loosened across the suite: mirrors of the implementation, duplicates of another layer's
  test, exact message text, over-specified `verify` calls and absolute row counts on the shared database
- `@since` tags are added to the four mapper classes and 74 public and package-private methods and constructors, each
  with the release that first contained it
- `ARCHITECTURE.md` lists `ShooterLogOverall`'s link to `IpscMatch`, and `AGENTS.md` and `ARCHITECTURE.md` describe the
  service test tiers and test tree as they are
- Scoped as `v18.0.0` **MAJOR**: the OpenAPI document and Swagger UI no longer being served by default breaks a
  deployment that relied on them, flagged **Breaking** in `CHANGELOG.md`
- Improvement plan: Gaps #53, #54 and #55 are added and closed, leaving all 55 gaps closed and none open
- The suite stands at 1,495 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 18.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

### Version 17.0.0 (November 12, 2026)

**Theme:** Reporting Failed Rows in the Competitor and Match Imports

**Key Focus:**

- The bulk competitor import (`IpscCompetitorServiceImpl.createCompetitors`) and the bulk match import
  (`IpscMatchServiceImpl.createMatches`) save each row in its own transaction, so a row that is missing a required
  field, has an unrecognised gender, firearm type or category, names an unknown club or lacks a required club number is
  reported and skipped instead of failing the whole request with a `400` or `404`
- `CompetitorBulkResponse` gains `rowNumber`, `success` and a `competitorRow`, and `MatchBulkResponseHolder.results`
  holds a new `MatchBulkResponse` for every match row with its `rowNumber`, `success`, `message`, `match` and, for a
  failed row, a `matchRow`; `MatchCompetitorBulkResponse` and `ShooterLogBulkResponse` gain `rowNumber`
- `CompetitorRow` and `MatchRow` report the values a failed row supplied, as text, like `MatchCompetitorRow`
- A competitor row that repeats a club number an earlier row of the same file already imported is reported as failed
  instead of silently updating the competitor that row just saved
- `MatchResponse.warnings` is renamed `messages`, `MatchResponseHolder` becomes `MatchBulkResponseHolder` and
  `CompetitorResponseHolder` becomes `CompetitorBulkResponseHolder`
- Branches that could never run are removed from `MatchCompetitorMapper.resolveFirearmType`,
  `IpscMatchCompetitorServiceImpl` and `IpscShooterLogServiceImpl`
- `TransactionService.saveMatches`, `saveMatchCompetitors` and `saveShooterResults` are removed, as no production code
  called them
- `ARCHITECTURE.md` describes the competitor and match imports as per-row instead of all-or-nothing
- Versions 14.0.0 to 16.4.1 are archived, unchanged, in `documentation/archive/v14-v16/`, with their release notes and
  pull request descriptions, leaving `documentation/history/` to start at v17.0.0
- Scoped as `v17.0.0` **MAJOR**: the renamed `messages` field, the new match import response and the bad rows that no
  longer fail the whole request are backward-incompatible, each flagged **Breaking** in `CHANGELOG.md`
- Improvement plan: Gaps #51 and #52 are added and closed, leaving all 52 gaps closed and none open
- The suite stands at 1,601 tests, three of which are skipped unless `FLYWAY_MYSQL_URL` is set
- Project version bumped to 17.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation in `HpscWebApplication.java`

---

## 🎯 Major Milestones

### Milestone 61: Reporting Failed Rows in the Competitor and Match Imports (v17.0.0)

- The bulk competitor and match imports save each row on its own and report a failed row, with the values it supplied,
  instead of failing the whole request
- A match import answers with a result for every row, and every bulk row now carries its `rowNumber`
- `MatchResponse.warnings` is renamed `messages`, and `TransactionService`'s three unused batch saves are removed
- Improvement plan Gaps #51 and #52 are added and closed, so every tracked gap stays closed

### Milestone 62: Recording the Matches Behind a Shooter Log Overall (v18.0.0)

- A shooter log overall records the matches it was calculated from, in a new join table, and returns their identifiers
  as `matchIds`
- The entities' lazy associations no longer take part in `equals`, `hashCode` or `toString`, so calculating overalls
  works once the session has closed
- The OpenAPI document and Swagger UI are off by default, flagged **Breaking**
- Brittle tests are removed or loosened, and `@since` tags are added to the mappers and public methods
- Improvement plan Gaps #53, #54 and #55 are added and closed, so every tracked gap stays closed

### Milestone 63: Ranking Competitors Across the Whole Match (v18.1.0)

- A match's verified competitors with points are ranked together, whatever their firearm type, division or category,
  in a new `match_result` table served by `/ipsc/match-results`
- A new calculation endpoint and two read endpoints are backward-compatible additions, so the release is a MINOR
- `logback.version` is raised and `h2.version` pinned above the versions Spring Boot manages, the latter for a known
  vulnerability
- Improvement plan Gap #56 is added and closed, so every tracked gap stays closed

### Milestone 64: Ranking Competitors Within Their Division (v18.2.0)

- Shooter results are ranked within a firearm type and division, and shooter log overall results within a division,
  whatever the competitor category
- A migration marks every stored shooter result and overall result for recalculation, and a startup runner
  recalculates them
- No request or response field changes, but the startup recalculation and the `409` its lock adds are externally visible
  additions, so the release is a MINOR
- `tomcat.version` is pinned above the version Spring Boot manages, for a known vulnerability
- Improvement plan Gap #57 is added and closed, so every tracked gap stays closed

### Milestone 65: Calculating From Match Competitors, For Everyone Who Scored (v18.3.0)

- A shooter log's overall results are calculated from match competitors rather than shooter results, and recalculated
  by the same five-minute update rule as the other results
- Shooter results, match results and overall results include unverified competitors who scored
- A migration marks every stored result for recalculation, and the startup runner recalculates shooter results, match
  results and overalls, so existing data includes unverified competitors without a request
- No request or response field changes, but the `409` the match result calculation endpoint gains is an externally
  visible addition, so the release is a MINOR
- `h2.version` and the pinned `mysql-connector-j` version are dropped, as Spring Boot 4.2.0 manages the same versions
- Improvement plan Gap #58 is added and closed, so every tracked gap stays closed

### Milestone 66: Cutting Percentages Off and Counting the Best Six (v18.3.1)

- Calculated, averaged and formatted percentages are cut off at their scale instead of rounded, so a percentage is never
  rounded up, and `NumberUtil.calculatePercentage` takes the whole before the part
- A shooter log's overall averages a competitor's best six match percentages instead of the best four, and the OpenAPI
  text reads the number from `IpscConstants.SHOOTER_LOG_BEST_MATCHES`
- A migration marks every stored result for recalculation by the new rules, and the startup runner also recalculates a
  match or shooter log with a scoring competitor who has no result at all
- No endpoint, request field or response field is added, removed or changed, and the only addition is a migration, so
  the release is a PATCH
- Improvement plan: no gap is added, so every tracked gap stays closed

---

## 🛤️ Future Roadmap Implications

### Previously Completed (v18.3.1)

- `NumberUtil.calculatePercentage` cuts a percentage off at its scale with `RoundingMode.DOWN` instead of rounding it
  half up, and takes the whole before the part, so a shooter result's or match result's percentage is never rounded up
- `NumberUtil.formatBigDecimal` rounds down, so a formatted percentage or points value is never rounded up, and
  `IpscShooterLogOverallServiceImpl` cuts an overall's average off in the same way
- `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is raised from four to six, and the calculation endpoint's OpenAPI text reads
  the constant instead of saying "four"
- `V11_17_0` marks every stored shooter result, match result and shooter log overall result for recalculation by the new
  rules, and `StartupRecalculationRunner` also recalculates a match or shooter log with a competitor who scored but has
  no result at all, through three new repository queries
- Improvement plan: no gap is added, so all 58 stay closed and none is open
- Project version bumped to 18.3.1 in `pom.xml` and the `@OpenAPIDefinition` annotation

### Previously Completed (v18.3.0)

- `IpscShooterLogOverallServiceImpl` calculates overalls from match competitors and their `percentage` instead of from
  shooter results, and recalculates them by the five-minute update rule the other results use
- Shooter results, match results and overall results include every competitor who scored, verified or not, and the bulk
  match competitor import no longer warns about an unverified competitor
- The Javadoc and OpenAPI text, `README.md` and `ARCHITECTURE.md` describe the new behaviour
- `V11_16_0` marks every stored shooter result, match result and shooter log overall result for recalculation, and
  `StartupRecalculationRunner` recalculates them, refusing a match result calculation with a `409` while it runs
- `h2.version` and the pinned `mysql-connector-j` version are removed from `pom.xml`, as the parent manages the same
  versions
- Improvement plan: Gap #58 is added and closed, leaving all 58 gaps closed and none open
- Project version bumped to 18.3.0 in `pom.xml` and the `@OpenAPIDefinition` annotation

### Previously Completed (v18.2.0)

- `IpscShooterResultServiceImpl` ranks a match's verified competitors with points within their firearm type and
  division, and `IpscShooterLogOverallServiceImpl` ranks a shooter log's overalls within their division, both whatever
  the competitor category, which is still stored on each row
- `V11_15_0` marks every stored shooter result and shooter log overall result as not yet calculated, so each is ranked
  again, without category, the next time its match or log is calculated
- `StartupRecalculationRunner` recalculates every match and shooter log with such a row in the background when the
  application starts, refusing a calculation request with a `409` while it runs
- The Javadoc and OpenAPI text of both services and controllers, `ARCHITECTURE.md` and `README.md` describe the new
  ranking
- `tomcat.version` is pinned to `11.0.29`, for a known vulnerability in the `11.0.27` Spring Boot manages
- Improvement plan: Gap #57 is added and closed, leaving all 57 gaps closed and none open
- Project version bumped to 18.2.0 in `pom.xml` and the `@OpenAPIDefinition` annotation

### Previously Completed (v18.1.0)

- `MatchResult` and the `match_result` table (`V11_14_0`) hold each verified competitor's rank and percentage in a match
  overall, calculated and read through `IpscMatchResultController` at `/ipsc/match-results`
- `IpscMatchResultServiceImpl` ranks the match's verified competitors with points together, shares a rank between equal
  points, and recalculates only results that are out of date; `TransactionService.replaceMatchResults` saves and
  deletes them in one transaction
- `ARCHITECTURE.md`, `README.md` and `flyway-migration-versioning.md` describe `MatchResult`, its endpoints and the
  migration
- `logback.version` is raised to `1.6.7` and `h2.version` pinned to `2.5.252`, for a known vulnerability in the
  `2.4.240` Spring Boot manages
- Link definitions are added for the archived changelogs' version headings
- Improvement plan: Gap #56 is added and closed, leaving all 56 gaps closed and none open
- Project version bumped to 18.1.0 in `pom.xml` and the `@OpenAPIDefinition` annotation

### Previously Completed (v18.0.0)

- `ShooterLogOverall.matches` records the matches an overall was calculated from in the new `shooter_log_overall_match`
  table (`V11_13_0`), and `ShooterLogOverallResponse.matchIds` returns them
- `IpscShooterLogOverallServiceImpl.calculateShooterLogOverall` picks each competitor's best matches once, averages the
  same results and recalculates an overall whose matches are missing or differ
- The lazy associations of six entities are left out of `equals`, `hashCode` and `toString`, fixing a
  `LazyInitializationException` when calculating overalls outside a session
- The OpenAPI document and Swagger UI are off by default and on only under `dev`, and the docs say so
- Brittle tests are removed or loosened, and `@since` tags are added to the mappers and 74 public methods
- `ARCHITECTURE.md` and `AGENTS.md` describe the entity links, service test tiers and test tree as they are
- Improvement plan: Gaps #53, #54 and #55 are added and closed, leaving all 55 gaps closed and none open
- Project version bumped to 18.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation

### Previously Completed (v17.0.0)

- `IpscCompetitorServiceImpl.createCompetitors` and `IpscMatchServiceImpl.createMatches` save each row in its own
  transaction and report a failed row, with `CompetitorBulkResponse` and the new `MatchBulkResponse` carrying its
  `rowNumber`, `success`, `message` and the values it supplied in `CompetitorRow` or `MatchRow`
- `MatchBulkResponseHolder` replaces `MatchResponseHolder`, `CompetitorBulkResponseHolder` replaces
  `CompetitorResponseHolder`, and `MatchResponse.warnings` is renamed `messages`
- A competitor row that repeats a club number already imported by an earlier row of the file is reported as failed
- `TransactionService.saveMatches`, `saveMatchCompetitors` and `saveShooterResults` are removed
- `ARCHITECTURE.md` describes the competitor and match imports as per-row
- Versions 14.0.0 to 16.4.1 are archived in `documentation/archive/v14-v16/`
- Improvement plan: Gaps #51 and #52 are added and closed, leaving all 52 gaps closed and none open
- Project version bumped to 17.0.0 in `pom.xml` and the `@OpenAPIDefinition` annotation
