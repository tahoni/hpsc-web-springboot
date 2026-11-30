# HPSC Website Backend

## 🧾 Change Log

All notable changes to the HPSC Website Backend project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html) as of version 5.0.0.

---

### Table of Contents

- [🧪 Unreleased](#-unreleased)
- [🧾 Version 19.0.0](#-1900---2026-11-29) ← Current
- [🗄️ Archived Versions 17.0.0 – 18.3.1](/documentation/archive/v17-v18/CHANGELOG_v17-v18.md)
- [🗄️ Archived Versions 14.0.0 – 16.4.1](/documentation/archive/v14-v16/CHANGELOG_v14-v16.md)
- [🗄️ Archived Versions 10.0.0 – 13.3.0](/documentation/archive/v10-v13/CHANGELOG_v10-v13.md)
- [🗄️ Archived Versions 8.0.0 – 9.1.0](/documentation/archive/v8-v9/CHANGELOG_v8-v9.md)
- [🗄️ Archived Versions 5.0.0 – 7.4.1](/documentation/archive/v5-v7/CHANGELOG_v5-v7.md)
- [🗄️ Archived Versions 1.0.0 – 4.1.0](/documentation/archive/v1-v4/CHANGELOG_v1-v4.md)
- [📋 Version Policy](#-version-policy)
- [🚀 Upgrade Guide](#-upgrade-guide)
- [🤝 Contributing](#-contributing)
- [💬 Support](#-support)

---

### 🧪 [Unreleased]

#### ➕ Added

##### Configs

- `SecurityConfig` secures the API as an OAuth2 resource server that validates JWT bearer tokens from an external
  identity provider (signature, issuer, audience, expiry and `RS256`); the application issues no tokens. Access is
  deny-by-default: `GET` and `HEAD` under `/ipsc/**`, `/actuator/health` and `/error` are public (the OpenAPI document
  and Swagger UI too, when switched on), and everything else, including every create, update, delete and CSV import,
  needs the `ADMIN` role. The API is stateless, so CSRF protection, form login, HTTP Basic and logout are off.
- `SecurityProperties` binds `hpsc.security.roles-claim` (default `roles`), the token claim whose entries become
  `ROLE_*` authorities.
- `SecurityProblemHandler` writes the filter chain's 401 and 403 answers as RFC 9457 `application/problem+json`, in the
  same shape as `ControllerAdvice`, with the `WWW-Authenticate: Bearer` challenge. The detail is fixed text, so token
  internals are never echoed.
- The OpenAPI document declares a `bearerAuth` scheme, so Swagger UI can send a token.

##### Tests

- `SecurityConfigIntegrationTest` covers the public and protected endpoints, the 401 and 403 problem bodies, the
  deny-by-default rule and the roles-claim mapping, authenticating with Spring Security's `jwt()` post-processor.

#### ➕ Added

##### Configs

- `SecurityConfig` secures the API as an OAuth2 resource server that validates JWT bearer tokens from an external
  identity provider (signature, issuer, audience, expiry and `RS256`); the application issues no tokens. Access is
  deny-by-default: `GET` and `HEAD` under `/ipsc/**`, `/actuator/health` and `/error` are public (the OpenAPI document
  and Swagger UI too, when switched on), and everything else, including every create, update, delete and CSV import,
  needs the `ADMIN` role. The API is stateless, so CSRF protection, form login, HTTP Basic and logout are off.
- `SecurityProperties` binds `hpsc.security.roles-claim` (default `roles`), the token claim whose entries become
  `ROLE_*` authorities.
- `SecurityProblemHandler` writes the filter chain's 401 and 403 answers as RFC 9457 `application/problem+json`, in the
  same shape as `ControllerAdvice`, with the `WWW-Authenticate: Bearer` challenge. The detail is fixed text, so token
  internals are never echoed.
- The OpenAPI document declares a `bearerAuth` scheme, so Swagger UI can send a token.

#### 🔄 Changed

##### Controllers

- **Breaking:** `ControllerAdvice` now returns RFC 9457 `ProblemDetail` bodies (`application/problem+json`) for every
  error instead of `ControllerResponse`. The body carries `status`, `title` (the HTTP reason phrase, formerly `error`),
  `detail` (the message, formerly `message`), `instance` (the request path) and a `timestamp` extension member. The
  `success` flag is gone, and `type` stays at its `about:blank` default. Clients that read `message`, `error` or
  `success` from an error body need to read `detail` and `title`, or the status code, instead.
- The OpenAPI annotations on the controllers document the 400, 404, 409 and 500 responses as `ProblemDetail`.
- `ControllerAdvice` extends `ResponseEntityExceptionHandler`, so Spring MVC's own errors are written as the same
  `ProblemDetail` with the status Spring chose. An unsupported method (405), media type (415) or `Accept` header
  (406), a missing or mistyped parameter, an unreadable body and an unmapped path were all caught by the catch-all
  handler and returned as a 500 before. Client errors are now logged as a warning instead of an error with a stack
  trace.
- A request body that fails Bean Validation is now handled by overriding `handleMethodArgumentNotValid`, keeping the
  sorted, space-separated constraint messages as the `detail`.
- The catch-all handler no longer sends the exception's message to the client: a 500 from an unexpected exception
  has the `detail` "An unexpected error occurred.", and the message stays in the log, as it can carry SQL, class names
  or paths.
- An unreadable request body now has Spring's generic `detail`, not the raw Jackson parser message. The
  `HttpMessageConversionException` handler is removed, as the base class handles it.

##### Services

- The CSV import in `AwardServiceImpl`, `ImageServiceImpl`, `IpscCompetitorServiceImpl`, `IpscMatchServiceImpl`,
  `IpscMatchCompetitorServiceImpl` and `IpscShooterLogPeriodServiceImpl` now reads through Jackson 3
  (`tools.jackson.dataformat.csv`) instead of Jackson 2, matching the Jackson 3 that Spring Boot 4 uses for the web
  layer. The immutable, thread-safe `CsvMapper` is built once per service as a `static final` constant (two in
  `IpscShooterLogPeriodServiceImpl`) with `CsvMapper.builder().addMixIn(...)` instead of on every call; the `JavaTimeModule`
  registration is gone (java.time support is built in), and I/O failures now surface as `JacksonException`.

##### Dependencies

- `jackson-dataformat-csv` moves to `tools.jackson.dataformat`, so Jackson 2's databind and CSV modules are no longer on
  the classpath. Only `jackson-annotations` stays under `com.fasterxml`, and the `jackson-2-bom.version` override in
  `pom.xml` is kept to hold it at 2.22 or later, which Jackson 3.2.x needs.
- `objenesis` is pinned to 3.6 in `dependencyManagement`: Mockito pulls in 3.3 transitively, which is flagged as
  vulnerable, and Spring Boot does not manage it.
- The OAuth2 resource-server starter, `spring-boot-starter-security-oauth2-resource-server`, and its test starter are added, in place of the commented-out `spring-boot-starter-security` block. The application reads `JWT_ISSUER_URI` and
  `JWT_AUDIENCE` in every profile except `test`, with no defaults, and will not start without them; `docker-compose.yml`
  and `.env.example` pass them through.
- The OAuth2 resource-server starter, `spring-boot-starter-security-oauth2-resource-server`, and its test starter are added, in place of the commented-out `spring-boot-starter-security` block. The application reads `JWT_ISSUER_URI` and
  `JWT_AUDIENCE` in every profile except `test`, with no defaults, and will not start without them; `docker-compose.yml`
  and `.env.example` pass them through.
- The OAuth2 resource-server starter, `spring-boot-starter-security-oauth2-resource-server`, and its test starter are added, in place of the commented-out `spring-boot-starter-security` block. The application reads `JWT_ISSUER_URI` and
  `JWT_AUDIENCE` in every profile except `test`, with no defaults, and will not start without them; `docker-compose.yml`
  and `.env.example` pass them through.

#### 🐛 Fixed

##### Models

- `AwardRequestForCSV`'s three-argument `@JsonCreator` named its third parameter `firstNamePlace` instead of
  `firstPlaceName`. Jackson 3 treats that as a separate required CSV column, so the typo is corrected.
- `MatchCompetitorRequestCsvMixIn` restates the `Name` and `Mem #` headers on the `competitorName` and
  `competitorNumber` fields, because Jackson 3 links creator parameters to fields by name and would otherwise see two
  explicit names for one property.

#### 🗑️ Removed

##### Models

- `ControllerResponse` and its test: the error envelope had no remaining users once `ControllerAdvice` moved to
  `ProblemDetail`.

#### 🔐 Security

- **Breaking:** every request that is not a public read now needs a bearer token, so clients that write data must send
  one whose roles claim contains `ADMIN`. The application validates tokens from an external identity provider, so it needs
  `JWT_ISSUER_URI` and `JWT_AUDIENCE` (see Dependencies).

#### 🔐 Security

- **Breaking:** every request that is not a public read now needs a bearer token, so clients that write data must send
  one whose roles claim contains `ADMIN`. The application validates tokens from an external identity provider, so it needs
  `JWT_ISSUER_URI` and `JWT_AUDIENCE` (see Dependencies).

---

### 🧾 [19.0.0] - 2026-11-29

#### ➕ Added

##### Database

- Migration `V11_19_0__add_shooter_log_best_matches_count.sql` adds the nullable `best_matches_count` column to
  `shooter_log`, which `V11_24_0` then renames `shooter_log_period`.

##### Domain

- **`ShooterLogPeriod.bestMatchesCount`:** A nullable `Integer` mapped to `shooter_log_period.best_matches_count`, the
  number of a competitor's best matches in the shooter log period that count towards their overall percentage.

##### Models

- **`bestMatchesCount`:** Added to `ShooterLogPeriodRequest`, `ShooterLogPeriodPatchRequest`,
  `ShooterLogPeriodResponse` and `ShooterLogPeriodRow`, and to the `BestMatchesCount` column of the bulk shooter log
  period CSV imports. It must be at least 1 when given. A replacement or create sets it, so leaving it out clears it;
  a partial update leaves it unchanged when omitted.

#### 🔄 Changed

##### Services

- **`IpscShooterLogOverallServiceImpl`:** Averages as many of a competitor's best matches as the shooter log's
  `bestMatchesCount`, or as many as there are matches in the log when it has none. A change to the count
  changes which matches are recorded for an overall, so the next calculation recalculates it.
- **`IpscShooterLogPeriodServiceImpl`:** A shooter log period's `bestMatchesCount` is stored as null when a create or
  replace request leaves it out or gives zero, so every match in the log counts. A negative count is still
  refused. A partial update that leaves it out, or gives zero, leaves it unchanged.
- **`IpscCompetitorResultServiceImpl`:** Includes every match competitor, instead of only those with points above zero.
  One whose points are none, or zero, or who has no percentage, is saved with no percentage and no rank. The
  percentage in the log is now the match competitor's `percentage` multiplied by 100, cut off at two decimal places,
  instead of their points as a percentage of the group winner's, and competitors are ranked by it, highest first,
  instead of by points. A result whose rank no longer fits whether its competitor scored is recalculated, and
  one is deleted only when its match competitor is no longer in the match.
- **`IpscCompetitorLogServiceImpl`:** A match in which a competitor's points are none, or zero, has no percentage of
  its own but counts as zero towards their average in the division. A competitor who scored in none of their matches in a division
  gets no competitor log for it.
- **`IpscCompetitorResultServiceImpl` and `IpscCompetitorLogServiceImpl`:** The retrieve methods, `getCompetitorResults`,
  `getAllCompetitorResults`, `getCompetitorLogResults` and `getAllCompetitorLogResults`, now also throw a
  `RecalculationInProgressException` while the application is recalculating results after it started, as the calculate
  methods do, so the `IpscCompetitorResultController` and `IpscCompetitorLogController` GET endpoints return `409` then.
- **`IpscCompetitorResultServiceImpl` and `IpscCompetitorLogServiceImpl`:** The retrieve methods now bring the
  results up to date before returning them: they calculate first, which returns the stored results as they are when
  they are up to date and recalculates them when they are not, or were never calculated.
- **`IpscCompetitorLogServiceImpl`:** A calculation for a shooter log period with a match outside its dates is still
  refused with a `ValidationException`, but now deletes the period's competitor logs first, as they cannot be calculated
  again, so the retrieve methods return none for it instead of logs calculated before the match moved.
- **`IpscCompetitorLogServiceImpl`:** Calculates a competitor log from the `CompetitorResult`s of the shooter log
  period's matches instead of from their `MatchCompetitor`s: each match's competitor results are calculated first, and
  a competitor's average is that of their best `percentageInLog` values in the division, a result without one counting as
  zero. A competitor with no percentage in any match in a division still gets no row for it. The service now depends on
  `IpscCompetitorResultService` and `CompetitorResultRepository` instead of `MatchCompetitorRepository`.
- **`CompetitorLogRepository`:** `findShooterLogPeriodIdsWithoutCompetitorLogForScoringCompetitor` now looks for
  competitor results with a percentage instead of match competitors with points.
- **`CompetitorResultRepository`:** `findMatchIdsWithoutResultForScoringCompetitor` is now
  `findMatchIdsWithoutResultForMatchCompetitor`, and no longer requires points above zero, so the startup recalculation
  also adds the missing results of competitors without points.
- **`IpscCompetitorLogServiceImpl`:** Calculates one competitor log per competitor and division in a shooter log
  period, instead of one per competitor in the division of their most recent match. Each is the average of the
  competitor's best matches in that division alone, ranked against the others in the division. A competitor who no
  longer has a match in a division loses that division's row. `CompetitorLogRepository` now also treats a competitor with
  no row for a division they scored in as needing a recalculation.

##### Database

- Migration `V11_20_0__rename_shooter_result_to_competitor_result.sql` renames the `shooter_result` table to
  `competitor_result`.
- Migration `V11_21_0__truncate_competitor_result_and_rename_keys.sql` deletes every row of `competitor_result`, so each
  match's competitor results are calculated again, and renames its foreign keys and unique key, and their indexes, from
  `fk_sr_` and `uk_sr_` to `fk_cr_` and `uk_cr_`.
- Migration `V11_22_0__rename_shooter_log_overall_to_competitor_log.sql` renames `shooter_log_overall` to
  `competitor_log` and `shooter_log_overall_match` to `competitor_log_match`, the join table's
  `shooter_log_overall_id` column to `competitor_log_id`, and the foreign keys, unique key and index named after the
  old names.
- Migration `V11_23_0__truncate_competitor_log_and_add_division_to_unique_key.sql` deletes every row of
  `competitor_log` and `competitor_log_match`, so each shooter log's competitor logs are calculated again, and replaces
  the unique key over `shooter_log_id` and `competitor_id` with `uk_cl_log_competitor_division` over `shooter_log_id`,
  `competitor_id` and `division`.
- Migration `V11_24_0__rename_shooter_log_to_shooter_log_period.sql` renames `shooter_log` to `shooter_log_period` and
  `shooter_log_match` to `shooter_log_period_match`, the `shooter_log_id` column of the join table and of
  `competitor_log` to `shooter_log_period_id`, and the foreign keys, unique key and index named after the old names.
- Migration `V11_25_0__mark_competitor_results_and_logs_for_recalculation.sql` clears `date_calculated` on
  `competitor_result` and `competitor_log`, so each match's competitor results and each shooter log period's competitor
  logs are calculated again, by the new percentage rules, the next time they are calculated or at startup, instead of
  their old values being returned as up to date.

##### Domain

- **`CompetitorLog`:** Its unique constraint now includes `division`.

##### Renamed

- **`ShooterResult`:** **Breaking:** Renamed `CompetitorResult`, together with `ShooterResultRepository`,
  `IpscShooterResultService` and its implementation, `IpscShooterResultController`, `ShooterResultResponse`,
  `ShooterMatchResultResponse`, `ShooterResponseHolder`, `TransactionService.replaceShooterResults` and the
  `models/ipsc/shooterresult/response` package, which become their `Competitor` counterparts. The
  `/ipsc/shooter-results` endpoints are now `/ipsc/competitor-results`, a breaking change for their callers.
- **`ShooterLogOverall`:** **Breaking:** Renamed `CompetitorLog`, together with `ShooterLogOverallRepository`,
  `IpscShooterLogOverallService` and its implementation, `IpscShooterLogOverallController`,
  `ShooterLogOverallResponse`, `ShooterLogOverallResponseHolder`, `TransactionService.replaceShooterLogOverallResults`
  and the `models/ipsc/shooterlogoverall/response` package, which become their `CompetitorLog` counterparts. The
  `/ipsc/shooter-log-overall-results` endpoints are now `/ipsc/competitor-log-results`, a breaking change for their
  callers.
- **`ShooterLog`:** **Breaking:** Renamed `ShooterLogPeriod`, together with `ShooterLogRepository`,
  `IpscShooterLogService` and its implementation, `IpscShooterLogController`, `ShooterLogHelpers`, the `ShooterLog`
  request and response models (`ShooterLogRequest`, `ShooterLogPatchRequest`, `ShooterLogBulkRequest`,
  `ShooterLogResponse`, `ShooterLogRow` and the bulk response classes) and the `models/ipsc/shooterlog` package, which
  become their `ShooterLogPeriod` counterparts. The `/ipsc/shooter-logs` endpoints are now
  `/ipsc/shooter-log-periods`, and the `shooterLogId` field, path variable and CSV column `ShooterLogId` are now
  `shooterLogPeriodId` and `ShooterLogPeriodId`, a breaking change for their callers.

##### Documentation

- **`documentation/archive/v17-v18/`:** Archives the 17.0.0 to 18.3.1 entries of `CHANGELOG.md`, `HISTORY.md` and
  `EVOLUTION_OVERVIEW.md`, unchanged, as `CHANGELOG_v17-v18.md`, `HISTORY_v17-v18.md` and
  `EVOLUTION_OVERVIEW_v17-v18.md`, with the changelog's link definitions, and moves those versions' release notes and
  pull request descriptions there from `documentation/history/`, which now starts at 19.0.0. The live files keep 19.0.0
  and point to the archive, and `README.md`, `AGENTS.md` and the `prep-version-release` skill name the new range.

#### 🗑️ Removed

##### Constants

- **`IpscConstants.SHOOTER_LOG_BEST_MATCHES`:** Removed, as nothing falls back on it any more: a shooter log period
  with no best matches count averages all of its matches.

##### Utilities

- **`CompetitorHelpers.getCompetitorNumberAsInteger`:** Removed with its tests, as only tests called it.
  `IpscConstants.EXCLUDE_ICS_ALIAS` stays, as other code uses it.
- **`NumberUtil.calculatePercentage`:** Removed with its tests, as nothing calls it any more: a competitor result's
  percentage is now the match competitor's percentage multiplied by 100.

##### Services

- **`StartupRecalculationStatus.isRunning`:** Removed, as only tests called it; its tests now check
  `ensureNotRunning` alone.

##### Repositories

- **`CompetitorRepository.findAllByFullNameIgnoreCase`, `IpscMatchRepository.findAllByClubId` and
  `MatchCompetitorRepository.findAllByCompetitorIdAndMatchId`, `findAllByMatchIdAndFirearmType`,
  `findAllByCompetitorIdAndFirearmTypeAndIsVisitorFalse` and `findAllByMatchIdInWithCompetitorAndMatch`:** Removed, as
  nothing called them.
- **`CompetitorLogRepository.findAllByShooterLogPeriodId`:** Removed, as only tests called it; they use
  `findAllByShooterLogPeriodIdWithDetails`.

##### Database

- Migration `V11_18_0__drop_match_result.sql` drops the `match_result` table, which `V11_14_0` created. Its rows are
  not kept.

##### Domain

- **`MatchResult`:** Removed, with its `MatchResultRepository`, which only it was used by.

##### Services

- **`IpscMatchResultService`:** Removed with `IpscMatchResultServiceImpl` and `TransactionService.replaceMatchResults`.
  `StartupRecalculationRunner` no longer recalculates match results.

##### Controllers

- **`IpscMatchResultController`:** **Breaking:** Removed, together with its `/ipsc/match-results` endpoints, which
  were `POST /ipsc/match-results/matches/{matchId}`, `GET /ipsc/match-results/matches/{matchId}` and
  `GET /ipsc/match-results`.

##### Models

- **`MatchResultResponse`, `MatchResultMatchResponse` and `MatchResultResponseHolder`:** Removed with the
  `models/ipsc/matchresult/response` package, and their tests.

---

### 🗄️ Archived Versions (17.0.0 – 18.3.1)

The change log entries for versions 17.0.0 to 18.3.1 are archived, unchanged, in
[`documentation/archive/v17-v18/CHANGELOG_v17-v18.md`](/documentation/archive/v17-v18/CHANGELOG_v17-v18.md).

---

### 🗄️ Archived Versions (14.0.0 – 16.4.1)

The change log entries for versions 14.0.0 to 16.4.1 are archived, unchanged, in
[`documentation/archive/v14-v16/CHANGELOG_v14-v16.md`](/documentation/archive/v14-v16/CHANGELOG_v14-v16.md).

---

### 🗄️ Archived Versions (10.0.0 – 13.3.0)

The change log entries for versions 10.0.0 to 13.3.0 are archived, unchanged, in
[`documentation/archive/v10-v13/CHANGELOG_v10-v13.md`](/documentation/archive/v10-v13/CHANGELOG_v10-v13.md).

---

### 🗄️ Archived Versions (8.0.0 – 9.1.0)

The change log entries for versions 8.0.0 to 9.1.0 are archived, unchanged, in
[`documentation/archive/v8-v9/CHANGELOG_v8-v9.md`](/documentation/archive/v8-v9/CHANGELOG_v8-v9.md).

---

### 🗄️ Archived Versions (5.0.0 – 7.4.1)

The change log entries for versions 5.0.0 to 7.4.1 are archived, unchanged, in
[`documentation/archive/v5-v7/CHANGELOG_v5-v7.md`](/documentation/archive/v5-v7/CHANGELOG_v5-v7.md).

---

### 🗄️ Archived Versions (1.0.0 – 4.1.0)

The change log entries for versions 1.0.0 to 4.1.0 are archived, unchanged, in
[`documentation/archive/v1-v4/CHANGELOG_v1-v4.md`](/documentation/archive/v1-v4/CHANGELOG_v1-v4.md).

---

### 📋 Version Policy

#### Semantic Versioning (Current)

As of version 5.0.0, this project follows [Semantic Versioning 2.0.0](https://semver.org/):

- **MAJOR** version for incompatible API changes
- **MINOR** version for backward-compatible functionality additions
- **PATCH** version for backward-compatible bug fixes

Every release must follow these rules strictly — see [`AGENTS.md`'s Semantic Versioning
section](/AGENTS.md#semantic-versioning) for what counts as a MAJOR, MINOR or PATCH change in this project and how
each release is classified from the `[Unreleased]` section.

#### Legacy Versioning (v1.x – v4.x)

Earlier releases used a non-semantic versioning scheme. For historical documentation,
see [ARCHIVE.md](/documentation/legacy/ARCHIVE.md).

---

### 🚀 Upgrade Guide

#### From v5.3.0 to v5.4.0

**Breaking Changes:** None

1. Update the version in `pom.xml` to `5.4.0`
2. Replace any `IpscMatchService` injection points with `TransformationService`
3. Update import statements for classes moved from `ipsc/domain` to `ipsc/data`
4. Update `MatchCompetitorEntityService` call sites to handle `List<>` return types
5. Run `./mvnw clean install` to rebuild the project

#### From v4.1.0 to v5.0.0

**Breaking Changes:** None

1. Update the version in `pom.xml` to `5.0.0`
2. Run `./mvnw clean install` to rebuild the project
3. Restart the application
4. Existing data and configurations remain compatible

#### From v4.0.0 to v4.1.0

**Breaking Changes:** None

Migration: See v4.1.0 release notes

#### From v3.x to v4.x

**Breaking Changes:** Yes

- Update entity references from `Match` to `IpscMatch`
- Update service injections to use `IpscMatchRepository`
- See v4.0.0 release notes for a detailed migration guide

---

### 🤝 Contributing

Contributions are welcome! Please follow these guidelines:

1. Create a feature branch from `main`
2. Make your changes with comprehensive test coverage
3. Document your changes in the appropriate sections of this CHANGELOG
4. Submit a pull request with a detailed description

---

### 💬 Support

For issues, feature requests or questions:

- **GitHub Issues:** [tahoni/hpsc-web-springboot/issues](https://github.com/tahoni/hpsc-web-springboot/issues)
- **Repository:** [tahoni/hpsc-web-springboot](https://github.com/tahoni/hpsc-web-springboot)

---

**Last Updated:** 2026-08-25

[Unreleased]: https://github.com/tahoni/hpsc-web-springboot/compare/v19.0.0...HEAD
[19.0.0]: https://github.com/tahoni/hpsc-web-springboot/compare/v18.3.1...v19.0.0
