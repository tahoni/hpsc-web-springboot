# HPSC Website Backend Architecture

This document describes the architectural design, directory structure and core concepts of the Hartbeespoortdam
Practical Shooting Club (HPSC) Spring Boot backend.

## Table of Contents

- [⚙️ Technology Stack](#-technology-stack)
- [📁 Project Structure](#-project-structure)
- [🎯 System Overview](#-system-overview)
- [🏗️ Layered Architecture](#-layered-architecture)
    - [🌐 Presentation Layer](#-1-presentation-layer-zacohpscwebcontrollers)
    - [⚡ Service Layer](#-2-service-layer-zacohpscwebservices)
    - [🗄️ Persistence Layer](#-3-persistence-layer-zacohpscwebrepositories--zacohpscwebdomain)
    - [🧬 Model Layer](#-4-model-layer-zacohpscwebmodels)
    - [🔧 Support Layers](#-5-support-layers)
    - [🛡️ Exception and Error Handling](#-6-exception-and-error-handling-zacohpscwebexceptions)
    - [🔐 Security](#-7-security-zacohpscwebconfigs)
- [🧭 Key Design Patterns](#-key-design-patterns)
- [🔃 Data Flow](#-data-flow)
    - [📈 Typical Request-Response Flow](#-typical-request-response-flow)
    - [📥 Award / Image CSV Processing Flow](#-award--image-csv-processing-flow)
    - [📥 Competitor Bulk CSV Import Flow](#-competitor-bulk-csv-import-flow)
    - [📥 Match Bulk CSV Import Flow](#-match-bulk-csv-import-flow)
    - [📥 Match Competitor Bulk CSV Import Flow](#-match-competitor-bulk-csv-import-flow)
    - [📥 Shooter Log Period Bulk CSV Import Flow](#-shooter-log-period-bulk-csv-import-flow)
- [✅ Quality Attributes](#-quality-attributes)
- [🔬 CI/CD & Quality Gates](#-cicd--quality-gates)
- [🛠️ Development Guidelines](#-development-guidelines)

---

## ⚙️ Technology Stack

| Component         | Technology                                                                                               |
|-------------------|----------------------------------------------------------------------------------------------------------|
| Framework         | Spring Boot (see `pom.xml` for the pinned version)                                                       |
| Language          | Java (see `<java.version>` in `pom.xml`)                                                                 |
| Build             | Maven, via the provided `./mvnw` wrapper                                                                 |
| Security          | Spring Security OAuth2 resource server: JWT bearer tokens (env vars `JWT_ISSUER_URI` / `JWT_AUDIENCE`)   |
| Database (prod)   | MySQL (profile `prod`; env vars `MYSQL_USER` / `MYSQL_PASSWORD`)                                         |
| Database (test)   | H2 in-memory (`create-drop`, profile `test`)                                                             |
| ORM               | Spring Data JPA, Hibernate                                                                               |
| Schema migrations | Flyway (`src/main/resources/db/migration/`), applied at startup                                          |
| Data processing   | Jackson (JSON/CSV)                                                                                       |
| API documentation | SpringDoc OpenAPI (Swagger UI at `/hpsc-web/swagger-ui/index.html`, served only under the `dev` profile) |
| Validation        | Hibernate Validator, Jakarta Validation                                                                  |
| Health checks     | Spring Boot Actuator (`/hpsc-web/actuator/health`)                                                       |
| Testing           | JUnit, Mockito, Spring Test                                                                              |
| Code coverage     | JaCoCo (Maven `coverage` profile)                                                                        |
| Code generation   | Lombok                                                                                                   |
| Containerisation  | Docker (`Dockerfile`), Docker Compose with MySQL (`docker-compose.yml`)                                  |
| Port / context    | `8080` / `/hpsc-web`                                                                                     |

---

## 📁 Project Structure

```text
├───.claude/
│   └───skills/                 # Claude Code skill definitions, one SKILL.md per skill
├───.github/
│   ├───dependabot.yml          # Dependabot version updates (Maven, GitHub Actions) targeting develop
│   └───workflows/              # GitHub Actions — CI/CD, security and static analysis, dependency submission and automated review
├───.mvn/wrapper/               # Maven wrapper
├───documentation/
│   ├───archive/                # Frozen archives of earlier releases, one folder per version range
│   ├───history/                # Release notes and PR descriptions by major version for the recent releases
│   ├───legacy/                 # Release archive from before Semantic Versioning was adopted
│   ├───recommendations/        # Fuller rationale/examples behind condensed AGENTS.md conventions
│   └───roadmap/                # improvement-plan.md and its checkbox-level task breakdown
├───src/
│   ├───main/java/za/co/hpsc/web/
│   │   ├───configs/            # Spring configuration (ControllerAdvice)
│   │   ├───constants/          # Application-wide constants
│   │   ├───controllers/        # REST controllers
│   │   ├───converters/         # Custom JPA AttributeConverters for all enum fields
│   │   ├───domain/             # JPA entities (database tables)
│   │   ├───enums/              # Domain enumerations
│   │   ├───exceptions/         # Custom exception hierarchy + ControllerAdvice mapping
│   │   ├───helpers/            # Domain-specific normalisation helpers
│   │   ├───mappers/            # Request-to-entity mappers that resolve lookups (clubs, competitors, enums)
│   │   ├───models/             # DTOs, request/response models
│   │   │   ├───award/          # Award request/response/shared models
│   │   │   ├───image/          # Image gallery request/response models
│   │   │   ├───ipsc/
│   │   │   │   ├───competitor/request/  # IPSC competitor request DTOs
│   │   │   │   ├───competitor/response/ # IPSC competitor response DTOs
│   │   │   │   ├───match/request/       # IPSC match request DTOs
│   │   │   │   ├───match/response/      # IPSC match response DTOs
│   │   │   │   ├───matchcompetitor/request/  # IPSC match competitor request DTOs
│   │   │   │   ├───matchcompetitor/response/ # IPSC match competitor response DTOs
│   │   │   │   ├───shared/              # Comstock-scoring shared fields (extended by the match competitor requests)
│   │   │   │   ├───shooterlogperiod/request/  # IPSC shooter log period request DTOs
│   │   │   │   ├───shooterlogperiod/response/ # IPSC shooter log period response DTOs
│   │   │   │   ├───competitorlog/response/ # IPSC competitor log response DTOs
│   │   │   │   └───competitorresult/response/ # IPSC competitor result response DTOs
│   │   │   └───(root)          # Top-level request/response wrapper models
│   │   ├───repositories/       # Spring Data JPA interfaces, one per entity
│   │   ├───services/           # Service interfaces
│   │   │   └───impl/           # Service implementations
│   │   └───utils/              # Utility classes
│   └───main/resources/
│       ├───db/migration/       # Flyway migration scripts (V<X>_<Y>_<Z>__description.sql)
│       ├───logback-spring.xml  # Logging configuration
│       ├───banner.txt          # Startup banner
│       └───application*.properties
└───src/test/java/za/co/hpsc/web/
    ├───configs/                # ControllerAdvice tests
    ├───controllers/            # Controller unit tests (Mockito, no Spring context)
    ├───converters/             # AttributeConverter unit tests
    ├───enums/                  # Enum unit tests
    ├───helpers/                # Helper unit tests
    ├───mappers/                # Mapper unit tests
    ├───migrations/             # Flyway migration test against MySQL (runs only when FLYWAY_MYSQL_URL is set)
    ├───models/                 # DTO / model unit tests
    ├───repositories/           # Repository query and JPA mapping integration tests (H2)
    ├───services/               # Service contract unit tests (Mockito) and integration tests (H2)
    │   └───impl/               # Service impl helper unit tests (Mockito)
    └───utils/                  # Utility unit tests
```

---

## 🎯 System Overview

The HPSC Website Backend is a pure REST API server (no frontend) that manages practical shooting club operations. Core
responsibilities:

| Domain                         | Description                                                                                                                                                                                                                                                                                                                                  |
|--------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Award Ceremonies**           | Award data and ceremony grouping, processed from CSV                                                                                                                                                                                                                                                                                         |
| **Image Gallery**              | Image metadata processing from CSV                                                                                                                                                                                                                                                                                                           |
| **IPSC Competitors & Matches** | Full CRUD for competitor and match records, plus bulk CSV import for both, via `IpscCompetitorController`/`IpscMatchController`; a match cannot be rescheduled outside the dates of a shooter log period that covers it, and one already outside them reports it in its `messages` when read or edited                                       |
| **IPSC Match Competitors**     | Full CRUD for a competitor's entry in a match, plus bulk CSV import, via `IpscMatchCompetitorController`                                                                                                                                                                                                                                     |
| **IPSC Competitor Results**    | Calculation of a match's ranked results per firearm type and division, any category, for every competitor, those without points with no percentage or rank, and reading them, via `IpscCompetitorResultController`                                                                                                                           |
| **Shooter Log Periods**        | Full CRUD for shooter log periods (a date range, the matches it covers and an optional best matches count) via `IpscShooterLogPeriodController`, and calculation of each competitor's overall rank and percentage per division, any category, from the log's matches' match competitors, and reading them, via `IpscCompetitorLogController` |

The application follows a strict **N-Tier Layered Architecture** with unidirectional dependencies:

```
HTTP Request
    → Controller
        → Service
            → TransactionService (competitor/match/match competitor writes only)
                → Repository
                    → Database
```

Reads go from a service straight to its repositories; only writes pass through `TransactionService` (see the Service
Layer notes below).

---

## 🏗️ Layered Architecture

### 🌐 1. Presentation Layer (`za.co.hpsc.web.controllers`)

Handles incoming HTTP requests. Does not contain business logic.

| Controller                       | Mapping                        | Responsibility                                 |
|----------------------------------|--------------------------------|------------------------------------------------|
| `AwardController`                | `/awards`                      | Award CSV processing                           |
| `ImageController`                | `/images`                      | Image CSV processing                           |
| `IpscCompetitorController`       | `/ipsc/competitors`            | IPSC competitor CRUD + bulk CSV import         |
| `IpscMatchController`            | `/ipsc/matches`                | IPSC match CRUD + bulk CSV import              |
| `IpscMatchCompetitorController`  | `/ipsc/match-competitors`      | IPSC match competitor CRUD + bulk CSV import   |
| `IpscShooterLogPeriodController` | `/ipsc/shooter-log-periods`    | IPSC shooter log period CRUD + bulk CSV import |
| `IpscCompetitorResultController` | `/ipsc/competitor-results`     | IPSC competitor result calculation and reading |
| `IpscCompetitorLogController`    | `/ipsc/competitor-log-results` | IPSC competitor log calculation and reading    |

All controllers:

- Validate request bodies and path variables at the boundary
- Delegate all processing to the service layer
- Return `ResponseEntity<T>` with typed response models
- Are annotated with full OpenAPI (`@Tag`, `@Operation`, `@ApiResponse`) metadata

`ControllerAdvice` in `za.co.hpsc.web.configs` catches all `FatalException`, `NonFatalException` and
`ValidationException` instances and maps them to RFC 9457 `ProblemDetail` responses (`application/problem+json`) with structured logging. It extends
`ResponseEntityExceptionHandler`, so errors Spring raises itself (a 405, 415, an unreadable body and so on) use the same
format and their own status; any other exception is a 500 with a generic `detail`.

---

### ⚡ 2. Service Layer (`za.co.hpsc.web.services`)

Contains all business logic.

| Interface                     | Implementation                    | Role                                                                                                                                                                                                                                                                                                     |
|-------------------------------|-----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `AwardService`                | `AwardServiceImpl`                | Award CSV processing (deliberately stateless — see below)                                                                                                                                                                                                                                                |
| `ImageService`                | `ImageServiceImpl`                | Image CSV processing (deliberately stateless — see below)                                                                                                                                                                                                                                                |
| `IpscMatchService`            | `IpscMatchServiceImpl`            | IPSC match CRUD + bulk CSV import                                                                                                                                                                                                                                                                        |
| `IpscCompetitorService`       | `IpscCompetitorServiceImpl`       | IPSC competitor CRUD + bulk CSV import                                                                                                                                                                                                                                                                   |
| `IpscMatchCompetitorService`  | `IpscMatchCompetitorServiceImpl`  | IPSC match competitor CRUD + bulk CSV import                                                                                                                                                                                                                                                             |
| `IpscShooterLogPeriodService` | `IpscShooterLogPeriodServiceImpl` | IPSC shooter log period CRUD + bulk CSV import, with the matches a log covers set by ID                                                                                                                                                                                                                  |
| `IpscCompetitorResultService` | `IpscCompetitorResultServiceImpl` | Calculates a match's competitor results (rank and percentage) for every competitor, those without points with no percentage or rank, and reads them                                                                                                                                                      |
| `IpscCompetitorLogService`    | `IpscCompetitorLogServiceImpl`    | Calculates a shooter log period's overall results (rank and percentage) for competitors with a percentage from its matches' competitor results, recording the best matches each was calculated from, deleting the competitor logs of, and refusing, a log with a match outside its dates, and reads them |
| `IpscEntityCompetitorService` | `IpscEntityCompetitorServiceImpl` | Looks up a persisted competitor from the loosely-specified identity in imported data                                                                                                                                                                                                                     |
| `IpscEntityClubService`       | `IpscEntityClubServiceImpl`       | Resolves clubs by code, abbreviation or name; null-safe comparisons of clubs                                                                                                                                                                                                                             |
| `TransactionService`          | `TransactionServiceImpl`          | Commits competitor/match/match competitor/shooter log period/competitor result/competitor log result writes, each in its own transaction                                                                                                                                                                 |

> `AwardService.createAwards()`/`ImageService.createImages()` are stateless by design, not an unfinished persistence
> layer: each parses CSV into response records only, with no repository write — a preview/validation transform
> rather than an import. See the Award/Image CSV Processing Flow below.

> Both IPSC domains support bulk CSV import, each building every row via the same validation/resolution logic
> as its single-item `create` endpoint, then saving it in its own transaction, so a row that fails is reported with the
> values it supplied and skipped while the other rows are still saved:
> `IpscCompetitorController.createCompetitors` (`IpscCompetitorService`/`IpscCompetitorServiceImpl`)
> and `IpscMatchController.createMatches` (`IpscMatchService`/`IpscMatchServiceImpl`).

> `IpscMatchService`/`IpscCompetitorService` declare no `@Transactional`: they validate requests and build or modify
> entities outside any transaction, then hand them to `TransactionService`, which commits each write (and each row of
> a bulk import) in its own explicit `TransactionTemplate` transaction. Everything it returns has the associations
> a response reads already loaded, since `spring.jpa.open-in-view` is disabled.

> Deleting a competitor only removes what it owns — their email addresses; a match owns nothing. A record that
> competitor results or shooter log periods still reference is refused with a `ValidationException` (`400`) rather than
> deleted along with that scoring history.

---

### 🗄️ 3. Persistence Layer (`za.co.hpsc.web.repositories` & `za.co.hpsc.web.domain`)

#### Domain Entities (`za.co.hpsc.web.domain`)

The JPA entities map to database tables:

| Entity             | Table                | Key Relationships                                                                                           |
|--------------------|----------------------|-------------------------------------------------------------------------------------------------------------|
| `Club`             | `club`               | No outgoing references; targeted by `Competitor` and `IpscMatch` below                                      |
| `Competitor`       | `competitor`         | Many-to-one → `Club` (home club, optional)                                                                  |
| `IpscMatch`        | `ipsc_match`         | Many-to-one → `Club`                                                                                        |
| `MatchCompetitor`  | `match_competitor`   | Many-to-one → `Competitor`, `IpscMatch`                                                                     |
| `ShooterLogPeriod` | `shooter_log_period` | Many-to-many → `IpscMatch` (through `shooter_log_period_match`)                                             |
| `CompetitorLog`    | `competitor_log`     | Many-to-one → `ShooterLogPeriod`, `Competitor`; many-to-many → `IpscMatch` (through `competitor_log_match`) |
| `CompetitorResult` | `competitor_result`  | Many-to-one → `IpscMatch`, `Competitor`, `MatchCompetitor`                                                  |

A relationship's owning (child) side declares a `@ManyToOne`/`@JoinColumn`, except `ShooterLogPeriod.matches` and
`CompetitorLog.matches`, which are `@ManyToMany` links kept in the `shooter_log_period_match` and
`competitor_log_match` join tables; all are `FetchType.LAZY` — the queries that build responses load what they
need with `left join fetch` (see Repositories below). Every relationship is unidirectional, with no back-referencing
collection and no cascade, so a record still referenced by results or shooter log periods is refused on delete rather than
cascaded (see the note above).

#### Custom JPA Attribute Converters (`za.co.hpsc.web.converters`)

All enum-typed entity fields use explicit `AttributeConverter` implementations rather than
`@Enumerated(EnumType.STRING)`. This provides testable, type-safe conversion logic:

| Converter                     | Enum                 | DB Column Value     |
|-------------------------------|----------------------|---------------------|
| `ClubIdentifierConverter`     | `ClubIdentifier`     | Abbreviation string |
| `CompetitorCategoryConverter` | `CompetitorCategory` | String              |
| `DivisionConverter`           | `Division`           | String              |
| `FirearmTypeConverter`        | `FirearmType`        | String              |
| `GenderConverter`             | `Gender`             | String              |
| `MatchCategoryConverter`      | `MatchCategory`      | String              |
| `PowerFactorConverter`        | `PowerFactor`        | String              |

#### Repositories (`za.co.hpsc.web.repositories`)

One Spring Data JPA interface per entity, each injected into the service layer. Custom query methods supplement the
standard CRUD operations — the `left join fetch` queries that load everything a response reads, since
`spring.jpa.open-in-view` is disabled (e.g. `IpscMatchRepository.findByIdWithClub`,
`CompetitorRepository.findByIdWithHomeClubAndEmailAddresses`), and the `existsBy…` checks behind the
reject-not-cascade deletes (e.g. `MatchCompetitorRepository.existsByMatchId`).

---

### 🧬 4. Model Layer (`za.co.hpsc.web.models`)

DTOs and request/response models, grouped by feature domain:

#### `models/award/` and `models/image/`

Request/response models for the award and image CSV pipelines. `models/award/shared/` additionally holds
`Placing`, a shared result-placement model.

#### Package root (`za.co.hpsc.web.models`)

`Request` and `Response` base wrappers provide common metadata fields. Errors are not wrapped in a model of their
own: `ControllerAdvice` returns Spring's RFC 9457 `ProblemDetail` (`application/problem+json`).

#### `models/ipsc/match/`, `models/ipsc/competitor/`, `models/ipsc/matchcompetitor/` and `models/ipsc/shared/`

DTOs for the IPSC module rebuild — `MatchRequest`, `MatchPatchRequest` and `MatchResponse` (consumed by `IpscMatchController`'s
single-match CRUD endpoints) and `MatchBulkResponseHolder` (its bulk CSV import endpoint, which reads rows into `MatchRequest` through a Jackson mix-in), `CompetitorRequest`, `CompetitorPatchRequest` and `CompetitorResponse` (consumed by
`IpscCompetitorController`'s single-competitor CRUD endpoints) and `CompetitorBulkResponseHolder`
(its bulk CSV import endpoint, which reads rows into `CompetitorRequest` through a Jackson mix-in), `MatchCompetitorRequest`, `MatchCompetitorPatchRequest` and `MatchCompetitorResponse` (consumed by `IpscMatchCompetitorController`'s single-entry CRUD endpoints), `MatchCompetitorBulkResponse` and `MatchCompetitorBulkResponseHolder` (the per-row outcome of a match competitor bulk import), and the
shared Comstock-scoring fields in `IpscCommonScore`/`IpscMatchScore`/`IpscMatchStageScore`.

#### `models/ipsc/competitorresult/response/`

`CompetitorResultResponse`, `CompetitorMatchResultResponse` and `CompetitorResponseHolder` — a match linked to its competitor
results, consumed by `IpscCompetitorResultController`.

#### `models/ipsc/shooterlogperiod/request/` and `models/ipsc/shooterlogperiod/response/`

`ShooterLogPeriodRequest`, `ShooterLogPeriodPatchRequest` and `ShooterLogPeriodResponse` — a shooter log period's date range and the
matches it covers, consumed by `IpscShooterLogPeriodController`; `ShooterLogPeriodResponse` also identifies the log in
`IpscCompetitorLogController`.

#### `models/ipsc/competitorlog/response/`

`CompetitorLogResponse` and `CompetitorLogResponseHolder` — a shooter log period linked to its
overall results, each listing the identifiers of the matches it was calculated from as `matchIds`, consumed by
`IpscCompetitorLogController`.

---

### 🔧 5. Support Layers

#### Enumerations (`za.co.hpsc.web.enums`)

| Enum                 | Purpose                                            |
|----------------------|----------------------------------------------------|
| `ClubIdentifier`     | Known clubs with name and abbreviation             |
| `CompetitorCategory` | IPSC competitor classification                     |
| `Division`           | IPSC division (per firearm type)                   |
| `FirearmType`        | Firearm classification (Handgun, PCC, Rifle, etc.) |
| `Gender`             | Competitor gender classification                   |
| `MatchCategory`      | Match classification                               |
| `PowerFactor`        | Major / Minor power factor                         |

#### Utilities (`za.co.hpsc.web.utils`)

| Class        | Responsibility                                              |
|--------------|-------------------------------------------------------------|
| `StringUtil` | String normalisation helpers                                |
| `ValueUtil`  | Null-safe default-value helpers (`nullAsEmptyString`, etc.) |

#### Helpers (`za.co.hpsc.web.helpers`)

| Class                    | Responsibility                                                                |
|--------------------------|-------------------------------------------------------------------------------|
| `CompetitorHelpers`      | Competitor detail normalisation (e.g. last name particle case, name cleaning) |
| `MatchCompetitorHelpers` | Describes the required match competitor fields still unset or unresolvable    |

#### Mappers (`za.co.hpsc.web.mappers`)

| Class                      | Responsibility                                                                                             |
|----------------------------|------------------------------------------------------------------------------------------------------------|
| `CompetitorMapper`         | Copies competitor request fields onto a `Competitor`, resolving gender, home club and club number          |
| `MatchMapper`              | Copies match request fields onto an `IpscMatch`, resolving the club, firearm type and match category       |
| `MatchCompetitorMapper`    | Copies match competitor request fields onto a `MatchCompetitor`, resolving the competitor, match and enums |
| `MatchCompetitorRowMapper` | Describes a failed bulk import row by the values already resolved onto its `MatchCompetitor`               |

#### Constants (`za.co.hpsc.web.constants`)

`IpscConstants`, `SystemConstants` — application-wide constant definitions shared across services and converters.

---

### 🛡️ 6. Exception and Error Handling (`za.co.hpsc.web.exceptions`)

Custom exception hierarchy enforces a consistent error-handling contract:

| Exception             | HTTP Mapping                | Use                                  |
|-----------------------|-----------------------------|--------------------------------------|
| `FatalException`      | `500 Internal Server Error` | Unrecoverable processing failures    |
| `NonFatalException`   | `400 Bad Request`           | Recoverable business-rule violations |
| `ValidationException` | `400 Bad Request`           | Input validation failures            |

`ControllerAdvice` (in `configs/`) intercepts all three exception types and translates them to an RFC 9457 `ProblemDetail`
response. Structured logging is applied in every handler — do not catch and re-throw as `RuntimeException`.

### 🔐 7. Security (`za.co.hpsc.web.configs`)

The API is an OAuth2 resource server. It never issues tokens or stores credentials: an external identity provider does
that, and `SecurityConfig` only validates the bearer JWT on each request — signature, issuer
(`JWT_ISSUER_URI`), audience (`JWT_AUDIENCE`), expiry and the `RS256` algorithm. Both variables are required, so the
application will not start without them.

Access is deny-by-default:

| Request                                                              | Needs                                 |
|----------------------------------------------------------------------|---------------------------------------|
| `GET` / `HEAD` under `/ipsc/**` (the published club results)         | Nothing (public)                      |
| `/actuator/health` and `/error`                                      | Nothing (public)                      |
| `/v3/api-docs` and Swagger UI                                        | Nothing, but only when switched on (`dev`) |
| Everything else: every create, update, delete and CSV import         | A token whose roles claim has `ADMIN` |

The roles claim is named by `hpsc.security.roles-claim` (default `roles`); each entry becomes a `ROLE_*` authority.
Scopes are not mapped to authorities. The API is stateless and cookie-free, so CSRF protection is off, and form login,
HTTP Basic and logout are disabled. A missing or invalid token is a `401` and a token without `ADMIN` is a `403`, both
written by `SecurityProblemHandler` as the same RFC 9457 problem details as `ControllerAdvice` (with the
`WWW-Authenticate` challenge). Tests authenticate with Spring Security's `jwt()` post-processor, so no identity provider
is needed, and the `test` profile sets placeholder issuer and audience values.

---

## 🧭 Key Design Patterns

| Pattern                   | Where Used                                                                                                   |
|---------------------------|--------------------------------------------------------------------------------------------------------------|
| **Layered Architecture**  | Controller → Service → Repository → DB — no layer may skip the one below it                                  |
| **Repository Pattern**    | Spring Data JPA repos abstract all DB access                                                                 |
| **Service Layer Pattern** | All business logic lives in service classes; controllers and repos are kept thin                             |
| **DTO Pattern**           | `models/` DTOs decouple external API contracts from JPA entities                                             |
| **Transaction Boundary**  | `TransactionService` alone commits competitor/match/match competitor writes, each in an explicit transaction |
| **Custom JPA Converters** | `AttributeConverter` implementations replace `@Enumerated` for type-safe, testable enum persistence          |
| **Global Error Handling** | `ControllerAdvice` translates domain exceptions to HTTP responses with structured logging                    |
| **Resource Server**       | `SecurityConfig` validates JWTs from an external identity provider; the application issues no tokens         |

---

## 🔃 Data Flow

### 📈 Typical Request-Response Flow

```
Client → HTTP Request
    → Controller (validate input, extract body/path vars)
        → Service (business logic)
            → Repository (reads, via fetch-join queries where the response needs associations)
            → TransactionService (writes, each committed in its own explicit transaction)
                → Repository
                    → Database
            ← Domain model
        ← Service result (response DTO)
    ← Controller wraps in ResponseEntity<T>
← HTTP Response (JSON)
```

### 📥 Award / Image CSV Processing Flow

Handled by `AwardController` and `ImageController` — deliberately stateless by design, parsing CSV into response
records without persisting anything. Every bulk CSV flow below sends the CSV text as the request body with
`Content-Type: text/plain`:

```
Client uploads CSV (Content-Type: text/plain)
    → AwardController / ImageController
        → AwardService.createAwards() / ImageService.createImages()
            (parses CSV via Jackson CsvMapper, maps to response records — deliberately no persistence)
        ← AwardCeremonyResponseHolder / ImageResponseHolder
    ← ResponseEntity<...>
← JSON response
```

### 📥 Competitor Bulk CSV Import Flow

Handled by `IpscCompetitorController` — unlike the Award/Image flow above, the rows are actually persisted:

```
Client uploads CSV (Content-Type: text/plain)
    → IpscCompetitorController.createCompetitors
        → IpscCompetitorService.createCompetitors
            (parses CSV via Jackson CsvMapper into CompetitorRequest rows)
            → for each row, on its own:
                build it with the same validation/gender/home-club-resolution logic the single-competitor
                    endpoint uses, refusing a club number an earlier row of the file already imported
                    → TransactionService.saveCompetitor (in its own transaction; a row that fails, or conflicts with
                    an existing record, is reported as failed, with the values it supplied)
        ← CompetitorBulkResponseHolder (one CompetitorBulkResponse per row)
    ← ResponseEntity<...>
← JSON response
```

A competitor's `isVerified` flag does not affect competitor results or competitor log results.
Verification is deliberately never defaulted: a row without an `IsVerified` value is stored with it unset, and so is a
competitor created through the single-competitor endpoint without one. Such a competitor can be marked verified through `PUT` or `PATCH /ipsc/competitors/{competitorId}`, or, for many at once, through
`POST /ipsc/competitors/verify`, which takes a list of competitor IDs, verifies each one that exists in a single
transaction and reports an unknown ID in its own result. A row whose club number is an existing competitor's updates that competitor
with the row's data and verifies it instead of creating another; a row without a club number always creates a
competitor, as neither a name nor an ID number is enough to tell two people apart. The response lists the created or
updated competitors and a result for every row.
Apart from the competitor endpoints, the
Competitor import is the only way to verify anyone: the Match and Match Competitor imports below never set
`isVerified`.

### 📥 Match Bulk CSV Import Flow

Handled by `IpscMatchController` — same shape as the Competitor flow above:

```
Client uploads CSV (Content-Type: text/plain)
    → IpscMatchController.createMatches
        → IpscMatchService.createMatches
            (parses CSV via Jackson CsvMapper into MatchRequest rows)
            → for each row, on its own:
                build it with the same validation/club/firearm-type/category-resolution logic the single-match
                    endpoint uses
                    → TransactionService.saveMatch (in its own transaction; a row that fails, or conflicts with
                    an existing record, is reported as failed, with the values it supplied)
        ← MatchBulkResponseHolder (one MatchBulkResponse per row)
    ← ResponseEntity<...>
← JSON response
```

### 📥 Match Competitor Bulk CSV Import Flow

Handled by `IpscMatchCompetitorController` — same shape as the flows above, except that each row is its own unit of work: a row that fails is reported and skipped while the rest are still saved, and an optional `club` query parameter limits the import to one club (HPSC's own club by default):

```
Client uploads CSV (Content-Type: text/plain, optional ?club=...)
    → IpscMatchCompetitorController.createMatchCompetitors
        → IpscMatchCompetitorService.createMatchCompetitors
            (parses CSV via Jackson CsvMapper into MatchCompetitorRequest rows)
            → for each row, on its own:
                a row for another club (its match club, else its competitor's home club, via IpscEntityClubService)
                    → reported as skipped
                otherwise: validate → resolve the competitor (by ID, else through
                    IpscEntityCompetitorService) and match → resolve the enums
                    → save in its own transaction (a duplicate row, or one with missing or unresolvable fields, is
                    reported as failed, with the values it supplied)
        ← MatchCompetitorBulkResponseHolder (one MatchCompetitorBulkResponse per row)
    ← ResponseEntity<...> (201, or 422 if every row failed)
← JSON response
```

The import only looks up existing competitors; it never creates one and never verifies one. A row for a competitor
who is not verified is still imported as a match competitor and is included in results like any other.

### 📥 Shooter Log Period Bulk CSV Import Flow

Handled by `IpscShooterLogPeriodController` — each row is its own unit of work, like the match competitor import above: a
row that fails is reported with the values it supplied and skipped while the rest are still saved:

```
Client uploads CSV (Content-Type: text/plain, columns StartDate, EndDate and MatchIds)
    → IpscShooterLogPeriodController.createShooterLogPeriods
        → IpscShooterLogPeriodService.createShooterLogPeriods
            (parses CSV via Jackson CsvMapper into ShooterLogPeriodRequest rows; MatchIds are separated by ";")
            → for each row, on its own:
                validate (both dates present, end not before start, no null match ID)
                    → resolve the matches by ID → check each is scheduled within the row's dates
                    → TransactionService.saveShooterLogPeriod (its own transaction)
                a row that fails any step is reported as failed, with the values it supplied
        ← ShooterLogPeriodBulkResponseHolder (one ShooterLogPeriodBulkResponse per row)
    ← ResponseEntity<...> (201, or 422 if every row failed)
← JSON response
```

`PUT /ipsc/shooter-log-periods/bulk` and `PATCH /ipsc/shooter-log-periods/bulk` change existing logs the same way, one row at a time,
with an added `ShooterLogPeriodId` column naming the log; a row without one, or naming an unknown log, is reported as failed.
Each row is read as a `ShooterLogPeriodBulkRequest` and handed to `updateShooterLogPeriod`, so both dates are required and an empty
`MatchIds` clears the log's matches, or to `patchShooterLogPeriod`, where a column left empty leaves that field unchanged, a
non-empty `MatchIds` replaces the log's matches in full, and `AddMatchIds` and `RemoveMatchIds` add and remove matches
without restating the rest. Both return `200`, or `422` if every row failed.

---

## ✅ Quality Attributes

| Attribute           | How It Is Achieved                                                                                                                    |
|---------------------|---------------------------------------------------------------------------------------------------------------------------------------|
| **Scalability**     | Stateless REST design; database-backed persistence allows horizontal scaling                                                          |
| **Maintainability** | Strict layering, package-by-feature model structure, Javadoc and CLAUDE.md guidance                                                   |
| **Robustness**      | Multi-layered validation (controller, service, entity), global exception mapping, `ValueUtil` null-safe helpers                       |
| **Testability**     | Interface-based design, Mockito-based unit tests for controllers and services, H2 integration tests for the full persistence pipeline |
| **Extensibility**   | Firearm-type enums + division mappings, enum `AttributeConverter`s with `fromX` lookups                                               |
| **Data Integrity**  | Reject-not-cascade deletes, `TransactionService` commits, attribute converters                                                        |
| **Type Safety**     | Custom `AttributeConverter` implementations for all enum-typed columns replace `@Enumerated(EnumType.STRING)`                         |

---

## 🔬 CI/CD & Quality Gates

| Gate                      | Tool                                                                                                      | Trigger                                                                                  |
|---------------------------|-----------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| **Security Analysis**     | CodeQL                                                                                                    | Push to any GitFlow branch / PR to `main` / `develop`; weekly schedule                   |
| **Static Analysis**       | Qodana (`JetBrains/qodana-action`), via `.github/workflows/code_quality.yml`                              | Push to any GitFlow branch / PR to `main` / `develop`; manual dispatch                   |
| **Build & Tests**         | Maven (`./mvnw verify -Pcoverage`), via `.github/workflows/build.yml`                                     | Push / PR to `main` / `develop`; H2 in-memory — no external DB required                  |
| **Migrations**            | Flyway on MySQL 8.4 (`FlywayMysqlMigrationTest`), via the `migrations` job in `build.yml`                 | Push / PR to `main` / `develop`; a throwaway MySQL service container                     |
| **Code Coverage**         | JaCoCo, minimum 97% line and branch coverage (`jacoco-maven-plugin`'s `check` goal, `coverage` profile)   | Enforced automatically as part of the `Build & Tests` gate above                         |
| **Docker Image**          | `docker/build-push-action` (build only, never pushed), via `.github/workflows/docker.yml`                 | Push / PR to `main` / `develop`                                                          |
| **Dependency Submission** | `advanced-security/maven-dependency-submission-action`, via `.github/workflows/dependency-submission.yml` | Push to any GitFlow branch; manual dispatch                                              |
| **Automated Code Review** | Claude Code's `code-review` plugin, via `.github/workflows/claude-code-review.yml`                        | Every PR opened, updated, marked ready or reopened, Dependabot's included; advisory only |
| **AI Assistant**          | Claude Code, via `.github/workflows/claude.yml`                                                           | An `@claude` mention in an issue, PR comment or PR review                                |

Both Claude Code workflows run `anthropics/claude-code-action` and authenticate with the `CLAUDE_CODE_OAUTH_TOKEN`
repository secret, which must stay provisioned for them to run. The review posts inline comments on the PR but
doesn't block merging. It also reviews Dependabot's PRs (`allowed_bots: 'dependabot'`); since Dependabot-triggered
runs can only read Dependabot secrets, the same token must also be stored as a Dependabot secret for those reviews to
run.

The Dependency Submission workflow feeds the Maven dependency tree, resolved with the project's own JDK and Maven
wrapper, into GitHub's dependency graph, where Dependabot alerts read it. It replaces GitHub's built-in automatic
dependency submission, which must stay turned off in the repository's Code security settings so snapshots aren't
submitted twice. It reports rather than gates: nothing fails when a vulnerable dependency is found.

---

## 🛠️ Development Guidelines

Refer to [AGENTS.md](AGENTS.md) for AI-assistant-oriented guidance, [README.md](README.md) for local setup, build
commands and coding standards, and [CONTRIBUTING.md](CONTRIBUTING.md#-database-profiles) for database profiles. See
README.md's [📚 Documentation](README.md#-documentation) section for a full map of this project's documentation.

**Key rules enforced by convention:**

- Controllers must not contain business logic — delegate to services only
- All exceptions must extend `FatalException`, `NonFatalException` or `ValidationException`
- Test class names: `<ClassName>Test`; test method names: `test<Scenario>_when<Condition>_then<Expectation>`
- JUnit Jupiter's `Assertions` for assertions; Mockito for mocking in unit tests; H2 + `test` profile for integration
  tests
