# HPSC Website Backend

The official repository for the Spring Boot backend of the Hartbeespoortdam Practical Shooting Club (HPSC) platform.

## Table of Contents

- [📖 Introduction](#-introduction)
- [🔗 Repository](#-repository)
- [⚙️ Technology](#-technology)
- [✨ Features](#-features)
- [🚀 Instructions](#-instructions)
    - [📋 Prerequisites](#-prerequisites)
    - [🔧 Installation and Execution](#-installation-and-execution)
    - [🐳 Running with Docker](#-running-with-docker)
- [🌐 API Documentation](#-api-documentation)
- [🧪 Testing](#-testing)
- [🏛️ Architecture](#-architecture)
- [📚 Documentation](#-documentation)
    - [🛤️ Roadmap](#-roadmap)
- [📜 Licence](#-licence)
- [👤 Author](#-author)

## 📖 Introduction

The HPSC Website backend is a Spring Boot application designed to manage and serve data for the Hartbeespoortdam
Practical Shooting Club platform. It currently provides RESTful APIs for:

- **Award Ceremonies**: Award data and ceremony grouping, processed from CSV — a stateless transform by design,
  not persisted
- **Image Gallery**: Image metadata processing from CSV — a stateless transform by design, not persisted
- **IPSC Competitors**: Competitor record CRUD, including optional home club, gender and SAPSA/club paid-up status,
  plus bulk CSV import
- **IPSC Matches**: Match CRUD, including firearm type and match category resolution, plus bulk CSV import.
  A match cannot be rescheduled outside the dates of a shooter log period that covers it, and one already outside them
  reports it in its `messages` when it is read or edited
- **IPSC Match Competitors**: CRUD for a competitor's entry in a match, including competitor, match, division and
  category resolution, plus bulk CSV import
- **IPSC Competitor Results**: Calculation of each competitor's rank and percentage within their firearm type, division
  and competitor category in a match, and reading the results. The percentage is the competitor's match percentage multiplied by 100, and the rank is by it, highest
  first. A competitor with no points, or zero, gets no percentage and no rank
- **IPSC Shooter Log Periods**: CRUD for a shooter log period: a date range, the matches it covers, set by match ID, and an optional number of best matches that count towards an overall, plus bulk
  CSV import, replace and update that report each failed row and still save the rest
- **IPSC Competitor Log Results**: Calculation of each competitor's overall rank and percentage within each
  division they shot in, one row per competitor and division, whatever their competitor category, across the matches of a shooter log period, and reading the results. It is calculated from the competitor results of those matches, in which a match without
  points counts as zero for a competitor, and a division they did not score in gets no row, and a calculation is refused if a match falls outside the log's dates

A competitor is verified when `isVerified` is `true`; it is left unset when a competitor is created without it. Only
the competitor endpoints can verify a competitor: set it when creating one (the `isVerified` field of
`POST /ipsc/competitors`, or the `IsVerified` column of `POST /ipsc/competitors/bulk`) or mark an existing competitor
verified with `PUT` or `PATCH /ipsc/competitors/{competitorId}`. A row of `POST /ipsc/competitors/bulk` whose club
number is an existing competitor's updates and verifies that competitor instead of creating another. To verify many
existing competitors at once, post their IDs to `POST /ipsc/competitors/verify`: each ID that matches a competitor is
verified, and one that matches nobody is reported in its own result without failing the others.

The match competitor and match bulk CSV imports never verify anyone. An entry for an unverified competitor is imported
and included in competitor results and competitor log results like any other.

The application emphasises structured data processing and validation, with MySQL-backed persistence via Spring Data JPA
and Hibernate.

## 🔗 Repository

The repository for this project is located at [GitHub](https://github.com/tahoni/hpsc-web-springboot).

Feature requests, suggestions for improvements and bugs can be logged using the
project's [Issues](https://github.com/tahoni/hpsc-web-springboot/issues) page.

## ⚙️ Technology

This is a Spring Boot application built with:

- **Framework**: [Spring Boot](https://spring.io/projects/spring-boot)
- **Language**: [Java](https://www.oracle.com/java/)
- **Build Tool**: [Maven](https://maven.apache.org/) (or the provided `./mvnw` wrapper)
- **Database**: MySQL with Spring Data JPA and Hibernate
- **Schema Migrations**: Flyway
- **Data Processing**: Jackson (JSON, CSV)
- **API Documentation**: SpringDoc OpenAPI (Swagger UI)
- **Validation**: Hibernate Validator with Jakarta Validation
- **Health Checks**: Spring Boot Actuator
- **Testing**: JUnit, Mockito, Spring Test

Bootstrapped using the [Spring Initializr](https://start.spring.io/).

## ✨ Features

- **CSV Data Processing**: Jackson-based CSV parsing for award ceremony and image gallery data, plus bulk competitor
  and match import that persists each row.
- **IPSC Competitor, Match & Match Competitor Management**: Full CRUD for competitors, matches and competitors'
  entries in matches, including club, gender, firearm-type and match-category resolution by name.
- **Match Scoring Domain Model**: JPA entities, repositories, type-safe enum converters and request DTOs for
  shooter log periods and competitor scoring; the match competitor endpoints are built on them, while the shooter-log-period
  service/controller layer is still to come.
- **Firearm Type & Division Management**: Type-safe enumerations and mappings for IPSC divisions across multiple firearm
  types.
- **Modern API Standards**: Fully documented REST endpoints via OpenAPI/Swagger UI.
- **Data Integrity**: Multi-layered validation (controller, service, entity) with detailed error reporting.
- **Comprehensive Testing**: Extensive unit and integration test coverage with Spring Test and Mockito.
- **Modern Tech Stack**: Leveraging current Java language features and the Spring Boot framework.

## 🚀 Instructions

### 📋 Prerequisites

- **Java SDK**: See `<java.version>` in `pom.xml` for the required version
- **Maven**: Use the provided `./mvnw` wrapper (pins its own version automatically), or a compatible local installation
- **MySQL**: Any current version (or a compatible database)
- **Database Configuration**: Configure connection details in `application.properties`

### 🔧 Installation and Execution

1. **Clone the repository**:
   ```bash
   git clone https://github.com/tahoni/hpsc-web-springboot.git
   cd hpsc-web-springboot
   ```

2. **Create a local MySQL database** (e.g. `hpsc_dev`), then export the credentials the application always reads
   from the environment (every profile except `test`, which needs none, and `local` — see `CONTRIBUTING.md`):
   ```bash
   export MYSQL_USER=your_username
   export MYSQL_PASSWORD=your_password
   ```

3. **Build the project**:
   ```bash
   ./mvnw clean install
   ```

4. **Run the application** against the `dev` profile (points at `localhost:3306/hpsc_dev`):
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

The application starts on `http://localhost:8080/hpsc-web`. See
[`CONTRIBUTING.md`](CONTRIBUTING.md#-database-profiles) for the full profile/DDL matrix and other database options.

### 🐳 Running with Docker

The `Dockerfile` builds the application and runs it on a JRE, under the `prod` profile by default. Since that
profile's datasource URL points at `localhost`, supply the database's address along with the credentials:

```bash
docker build -t hpsc-web .
docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/hpsc_prod \
  -e MYSQL_USER=your_username \
  -e MYSQL_PASSWORD=your_password \
  hpsc-web
```

Set `SPRING_PROFILES_ACTIVE` to run under another profile, and `JAVA_OPTS` to pass JVM options. The container
reports its health from `http://localhost:8080/hpsc-web/actuator/health`, which is also `DOWN` when the database is
unreachable.

To run the application together with a MySQL database instead, use `docker-compose.yml`. Copy `.env.example` to
`.env` (gitignored) and set the credentials, then:

```bash
docker compose up --build
```

MySQL's data persists in a named volume, and Flyway creates the schema on first start. The ports default to `8080`
(application) and `3306` (MySQL); set `APP_PORT` or `MYSQL_PORT` in `.env` if either is already in use — e.g.
`MYSQL_PORT=3307` alongside a local MySQL.

## 🌐 API Documentation

Interactive API documentation is generated using SpringDoc OpenAPI. It is served only under the `dev` profile:
`application.properties` turns the OpenAPI document and the Swagger UI off, so they are not available by default or
under `prod`. Under `dev` they can be accessed at:

- **Swagger UI**: `http://localhost:8080/hpsc-web/swagger-ui/index.html`
- **OpenAPI JSON**: `http://localhost:8080/hpsc-web/v3/api-docs`

To serve them under another profile, set `springdoc.api-docs.enabled=true` and `springdoc.swagger-ui.enabled=true`.

The Swagger UI provides a comprehensive, interactive interface for exploring and testing all available REST endpoints.

## 🧪 Testing

The application includes comprehensive test coverage with unit and integration tests.

**Run all tests**:

```bash
./mvnw test
```

**Run tests with coverage report**:

```bash
./mvnw verify -Pcoverage
```

The report is written to `target/site/jacoco/`.

**Test Categories**:

- **Unit Tests**: DTOs, entities, enums, converters, exceptions, utilities, controllers and service logic
- **Integration Tests**: Services and repositories, against an in-memory H2 database
- **Test Frameworks**: JUnit, Mockito, Spring Test

Test coverage includes:

- JPA relationships, cascades and repository queries
- DTO initialisation and mapping logic
- Enum validations and lookups
- Service layer business logic
- Utility methods and helpers

## 🏛️ Architecture

A detailed explanation of the architecture can be found in the [`ARCHITECTURE.md`](ARCHITECTURE.md) file.

## 📚 Documentation

This project's documentation is spread across a few files, each with a distinct purpose.

| File                                             | Purpose                                                                                         |
|--------------------------------------------------|-------------------------------------------------------------------------------------------------|
| [`README.md`](README.md)                         | Project overview, setup and links to the rest of the documentation (this file)                  |
| [`ARCHITECTURE.md`](ARCHITECTURE.md)             | Detailed architectural design, layered structure and CI/CD quality gates                        |
| [`CLAUDE.md`](CLAUDE.md)                         | Thin pointer to `AGENTS.md`, kept for Claude Code's filename discovery                          |
| [`AGENTS.md`](AGENTS.md)                         | Project overview, build/run commands, architecture and cross-tool conventions for AI agents     |
| [`CONTRIBUTING.md`](CONTRIBUTING.md)             | New-developer onboarding: setup, database profiles, testing, workflow                           |
| [`CHANGELOG.md`](CHANGELOG.md)                   | Notable changes per release, in [Keep a Changelog](https://keepachangelog.com/en/1.0.0/) format |
| [`HISTORY.md`](HISTORY.md)                       | Narrative history of the project's evolution across all versions                                |
| [`EVOLUTION_OVERVIEW.md`](EVOLUTION_OVERVIEW.md) | Phase-by-phase narrative of the project's evolution — `HISTORY.md`'s companion                  |
| [`RELEASE_NOTES.md`](RELEASE_NOTES.md)           | Detailed release notes for the current/latest version                                           |
| [`LICENSE.md`](LICENSE.md)                       | MIT License                                                                                     |
| [`HELP.md`](HELP.md)                             | Spring Initializr reference links (Maven, Spring Boot docs, guides)                             |

[`documentation/history/`](documentation/history) holds one of each of the following files per released version from
v19.0.0 onward, so past releases stay individually referenceable as `RELEASE_NOTES.md` and the release PR moves on to
the next version, grouped into one subdirectory per major version (e.g. `documentation/history/vN/`):

| File                       | Purpose                                                    |
|----------------------------|------------------------------------------------------------|
| `RELEASE_NOTES_vX.Y.Z.md`  | Archived snapshot of `RELEASE_NOTES.md` at release time    |
| `PR_DESCRIPTION_vX.Y.Z.md` | The release pull request's body, archived for that version |

[`documentation/archive/`](documentation/archive) holds the frozen archives of the earlier releases, one subdirectory
per range — [`v1-v4/`](documentation/archive/v1-v4), [`v5-v7/`](documentation/archive/v5-v7),
[`v8-v9/`](documentation/archive/v8-v9), [`v10-v13/`](documentation/archive/v10-v13),
[`v14-v16/`](documentation/archive/v14-v16) and [`v17-v18/`](documentation/archive/v17-v18) — each with that range's per-version release notes and pull request
descriptions plus three single files named for the range (e.g. `CHANGELOG_v5-v7.md`):

| File                          | Purpose                                                                                                |
|-------------------------------|--------------------------------------------------------------------------------------------------------|
| `CHANGELOG_vA-vB.md`          | `CHANGELOG.md`'s archive of that range's versions, moved unchanged and not edited by releases          |
| `HISTORY_vA-vB.md`            | `HISTORY.md`'s archive of that range's per-version entries, moved unchanged and not edited by releases |
| `EVOLUTION_OVERVIEW_vA-vB.md` | `EVOLUTION_OVERVIEW.md`'s archive of that range's phases, moved unchanged and not edited by releases   |

[`documentation/legacy/ARCHIVE.md`](documentation/legacy/ARCHIVE.md) is the legacy release archive covering releases
from before the project adopted its current documentation structure (`CHANGELOG.md`, `RELEASE_NOTES.md`, per-version
history). It's a historical record only and isn't maintained going forward.

### 🛤️ Roadmap

[`documentation/roadmap/`](documentation/roadmap) holds in-progress planning documents — not part of the standard
documentation set above, and not required reading to work in this repository:

| File                        | Purpose                                                                                                          |
|-----------------------------|------------------------------------------------------------------------------------------------------------------|
| `improvement-plan.md`       | Synthesised goals/constraints from this project's own docs and configuration, and the resulting gaps and roadmap |
| `improvement-plan-tasks.md` | Concrete, checkbox-level task list broken out from `improvement-plan.md`'s gaps                                  |

This project follows [Semantic Versioning 2.0.0](https://semver.org/) (`MAJOR.MINOR.PATCH`) strictly — see
[`AGENTS.md`'s Semantic Versioning section](AGENTS.md#semantic-versioning) for what counts as a MAJOR, MINOR or PATCH
change here, and [CHANGELOG.md](CHANGELOG.md#-version-policy) for the version policy's history.

## 📜 Licence

The copyright licence can be found in the [`LICENSE.md`](LICENSE.md) file.

## 👤 Author

**Leoni Lubbinge**

- [![Website Badge](https://custom-icon-badges.demolab.com/badge/https%3A%2F%2Ftahoni.info-blue?logo=file-code)](https://www.tahoni.info)
- [![Email Badge](https://custom-icon-badges.demolab.com/badge/leonil%40tahoni.info-blue?logo=mail)](mailto:leonil@tahoni.info)


- [![Gmail Badge](https://img.shields.io/badge/tahoni%40gmail.com-blue?logo=gmail)](mailto:tahoni@gmail.com)
- [![GitHub Badge](https://img.shields.io/badge/Leoni_Lubbinge-blue?logo=github)](https://github.com/tahoni)
- [![LinkedIn Badge](https://custom-icon-badges.demolab.com/badge/Leoni_Lubbinge-blue.svg?logoSource=feather&logo=linkedin)](https://www.linkedin.com/in/leoni-lubbinge-06066b16/)
