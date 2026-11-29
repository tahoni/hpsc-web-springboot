# Flyway Migration Versioning

Recommended practice for choosing the `V<X>_<Y>_<Z>` prefix on a new file under `src/main/resources/db/migration/`.
[`AGENTS.md`](/AGENTS.md)'s Tech Stack section states the current behaviour as fact; this document explains the
reasoning behind it and gives concrete guidance for authoring the next migration.

## Table of Contents

- [📖 Overview](#-overview)
- [🤔 Why Keep It Independent](#-why-keep-it-independent)
- [🔢 Choosing the Next Version](#-choosing-the-next-version)
- [🔍 Current State in This Codebase](#-current-state-in-this-codebase)
- [🔗 Related Documentation](#-related-documentation)

---

## 📖 Overview

This repository has two separate version numbers that happen to share the same `X.Y.Z` shape:

- **The app version** — `pom.xml`'s `<project><version>`, bumped per release per `AGENTS.md`'s Release Checklist.
- **The schema version** — the `V<X>_<Y>_<Z>` prefix on each `db/migration` filename, tracked by Flyway's own schema
  history table.

They are **not the same counter**, and a migration's version number should never be chosen to match the app version
current at the time it's authored. Treat any resemblance between the two as coincidental.

---

## 🤔 Why Keep It Independent

- **Most releases touch no schema at all.** Of this project's releases since v7.0.0, only a handful (v7.1.0, and the
  app release that happened to ship what's now `V7_2_0`) introduced a schema change; the rest — v7.2.0 (the app
  release), v8.0.0, v8.1.0, v8.1.1, v8.3.0, v8.3.1 — shipped none. Tying migration numbers to the app version would
  mean either skipping numbers constantly or inventing awkward sub-versions for releases that touch the schema more
  than once.
- **The two concerns move on different cadences.** Schema evolution is driven by what the domain model needs; app
  releases are driven by everything else (features, fixes, tooling, documentation). Coupling their version numbers
  implies a correlation that doesn't actually exist.
- **The filename and commit history already provide traceability.** A migration's descriptive suffix (e.g.
  `__seed_club_data`) and its `CHANGELOG.md`/`HISTORY.md` entry identify what it does and which release shipped it far
  better than a shared version number would — and without the risk of collision described below.
- **This is the common Flyway convention.** Flyway's own documentation and most real-world adopters use a schema
  version that is simply the next number in its own sequence — not a mirror of the host application's release
  version.

---

## 🔢 Choosing the Next Version

1. List `src/main/resources/db/migration/` and find the highest existing `V<X>_<Y>_<Z>` prefix.
2. Increment it — typically bumping the minor segment (`V7_2_0` → `V7_3_0`) for an ordinary schema change, reserving
   the major segment for a deliberate baseline reset (as `7.0.0` itself was, see below).
3. Ignore `pom.xml`'s current `<version>` entirely when choosing the number — it has no bearing on the migration's
   version.
4. Give the file a descriptive `__snake_case` suffix naming what it does, matching the existing files' style (e.g.
   `__add_competitor_emails`, `__seed_club_data`) — this suffix is what makes the migration searchable and traceable,
   not the version number.
5. Add a row for the new migration to the [Current State](#-current-state-in-this-codebase) table below, following
   the existing rows' shape — the table has drifted behind by several migrations before precisely because this step
   was missing.

---

## 🔍 Current State in This Codebase

| Migration                                                                   | Shipped in app version | Notes                                                                                                                                                                                 |
|-----------------------------------------------------------------------------|------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `V7_0_0__create_schema.sql`                                                 | v7.0.0                 | The Flyway baseline (`spring.flyway.baseline-version=7.0.0`) — chosen to match the app version the hand-built schema was frozen at, not a rule for every migration after it           |
| `V7_1_0__update_shooter_log_schema.sql`                                     | (schema-only change)   | —                                                                                                                                                                                     |
| `V7_2_0__add_competitor_emails.sql`                                         | **v8.2.0**             | The clearest evidence the two counters diverge: there is also a wholly unrelated app release literally named v7.2.0, a hygiene-only pass with no schema change                        |
| `V7_3_0__seed_club_data.sql`                                                | v8.4.0                 | —                                                                                                                                                                                     |
| `V7_4_0__make_club_number_nullable.sql`                                     | v8.4.0                 | Relaxes `club_number` to nullable and backfills existing non-HPSC-home-club rows to `NULL`, since `IpscCompetitorServiceImpl` only requires it for HPSC home-club competitors         |
| `V7_5_0__add_ipsc_match_start_end_time.sql`                                 | v8.5.0                 | —                                                                                                                                                                                     |
| `V7_6_0__add_ipsc_match_url.sql`                                            | v8.6.0                 | —                                                                                                                                                                                     |
| `V7_7_0__change_ipsc_match_start_end_time_to_time.sql`                      | v8.6.0                 | Narrows `start_time`/`end_time` (added in `V7_5_0`) from `DATETIME` to `TIME` — these were always time-of-day-only values                                                             |
| `V7_8_0__add_competitor_paid_up_flags.sql`                                  | v8.9.0                 | —                                                                                                                                                                                     |
| `V7_9_0__drop_ipsc_match_stage.sql`                                         | v9.0.0                 | Drops the match stage tables when `IpscMatchStage` and `MatchStageCompetitor` are removed                                                                                             |
| `V8_0_0__add_shooter_log_competitor_date_calculated.sql`                    | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_0_1__add_shooter_log_competitor_category_and_division.sql`              | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_1_0__update_match_competitor_column_nullability.sql`                    | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_2_0__create_shooter_log_overall.sql`                                    | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_3_0__drop_shooter_log_competitor_match_id.sql`                          | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_4_0__rework_shooter_log_columns.sql`                                    | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_5_0__create_shooter_log_match.sql`                                      | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_6_0__add_shooter_log_competitor_and_overall_links.sql`                  | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_7_0__add_competitor_is_verified.sql`                                    | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_8_0__move_match_competitor_category_to_child_table.sql`                 | v9.1.0                 | —                                                                                                                                                                                     |
| `V8_9_0__move_shooter_log_competitor_category_to_child_table.sql`           | v9.1.0                 | —                                                                                                                                                                                     |
| `V10_0_0__rename_match_competitor_match_points_to_points.sql`               | v10.0.0                | —                                                                                                                                                                                     |
| `V10_1_0__add_match_competitor_overall_scores.sql`                          | v10.0.0                | —                                                                                                                                                                                     |
| `V10_2_0__move_competitor_category_back_to_a_column.sql`                    | v10.0.0                | Reverses `V8_8_0` and `V8_9_0`, collapsing the child tables back into single columns                                                                                                  |
| `V10_3_0__remove_match_competitor_hit_factor.sql`                           | v10.0.0                | Drops the `hit_factor` column `V10_1_0` added                                                                                                                                         |
| `V11_0_0__rename_competitor_nickname_to_nick_name.sql`                      | v11.0.0                | Renames `competitor.nickname` to `nick_name`                                                                                                                                          |
| `V11_1_0__change_competitor_number_to_int.sql`                              | v11.0.0                | Changes `competitor.competitor_number` from `VARCHAR(255)` to `INT`; refused if a value is not a whole number                                                                         |
| `V11_2_0__make_match_competitor_firearm_type_and_power_factor_required.sql` | v13.0.0                | Makes `match_competitor.firearm_type` and `power_factor` `NOT NULL` (reversing `V8_1_0`'s `firearm_type` change); refused if any row has a `NULL`                                     |
| `V11_3_0__add_match_competitor_date_calculated.sql`                         | v13.0.0                | Adds the optional `match_competitor.date_calculated` column, placed before `date_created`                                                                                             |
| `V11_4_0__make_non_handgun_division_names_unique.sql`                       | v13.0.0                | Renames the stored `division` of `match_competitor` and `shooter_log_competitor` to the renamed `Division` names (non-handgun, semi auto rifle and shotgun standard manual divisions) |
| `V11_5_0__rename_lady_senior_competitor_category.sql`                       | v13.0.0                | Renames the stored competitor category `Lady, Senior` to `Lady Senior` in `match_competitor`, `shooter_log_competitor` and `shooter_log_overall`                                      |
| `V11_6_0__add_competitor_paid_up_ngpsa.sql`                                 | v13.3.0                | Adds the optional `competitor.paid_up_ngpsa` boolean column, placed after `paid_up_sapsa`                                                                                             |
| `V11_7_0__drop_division_suffix_from_division_names.sql`                     | v14.0.0                | Renames the stored `division` in the three division tables to the new `Division` names (no " Division" suffix)                                                                        |
| `V11_8_0__remove_match_competitor_rankings.sql`                             | v15.0.0                | Drops the `overall_ranking` and `club_ranking` columns from `match_competitor`                                                                                                        |
| `V11_9_0__rename_shooter_log_points_to_percentage_in_log.sql`               | v15.0.0                | Renames `points` to `percentage_in_log` in `shooter_log_competitor` and `shooter_log_overall`                                                                                         |
| `V11_10_0__create_shooter_result.sql`                                       | v15.0.0                | Creates `shooter_result`, linked to `ipsc_match`, `competitor` and `match_competitor`, unique per match and match competitor                                                          |
| `V11_11_0__rename_semi_auto_rifle_division_names.sql`                       | v16.0.0                | Renames the stored `division` "Rifle Open" and "Rifle Standard" in the three division tables to "Rifle Semi Auto Open" and "Rifle Semi Auto Standard"                                 |
| `V11_12_0__drop_shooter_log_competitor.sql`                                 | v16.1.0                | Drops the `shooter_log_competitor` table, along with the `ShooterLogCompetitor` entity                                                                                                |
| `V11_13_0__create_shooter_log_overall_match.sql`                            | v18.0.0                | Creates the `shooter_log_overall_match` join table linking `shooter_log_overall` to `ipsc_match`, backing `ShooterLogOverall.matches`                                                 |
| `V11_14_0__create_match_result.sql`                                         | v18.1.0                | Creates the `match_result` table, backing the `MatchResult` entity, with foreign keys to `ipsc_match`, `competitor` and `match_competitor`                                            |
| `V11_15_0__mark_shooter_results_for_recalculation.sql`                      | v18.2.0                | Clears `date_calculated` on `shooter_result` and `shooter_log_overall`, so their ranks are recalculated without competitor category                                                   |
| `V11_16_0__mark_results_for_recalculation.sql`                              | v18.3.0                | Clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`, so their results are calculated again, including unverified competitors                       |
| `V11_17_0__mark_results_for_recalculation_by_new_rules.sql`                 | v18.3.1                | Clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`, so their results are calculated again by the new rounding and best-match rules                |
| `V11_18_0__drop_match_result.sql`                                           | Unreleased             | Drops the `match_result` table, along with the `MatchResult` entity                                                                                                                   |
| `V11_19_0__add_shooter_log_best_matches_count.sql`                          | Unreleased             | Adds the nullable `best_matches_count` column to `shooter_log`, backing `ShooterLog.bestMatchesCount`                                                                                 |
| `V11_20_0__rename_shooter_result_to_competitor_result.sql`                  | Unreleased             | Renames `shooter_result` to `competitor_result`, backing the renamed `CompetitorResult` entity                                                                                        |
| `V11_21_0__truncate_competitor_result_and_rename_keys.sql`                  | Unreleased             | Empties `competitor_result`, and renames its foreign keys and unique key from `fk_sr_`/`uk_sr_` to `fk_cr_`/`uk_cr_`                                                                  |
| `V11_22_0__rename_shooter_log_overall_to_competitor_log.sql`                | Unreleased             | Renames `shooter_log_overall` to `competitor_log` and `shooter_log_overall_match` to `competitor_log_match`, with their keys                                                          |
| `V11_23_0__truncate_competitor_log_and_add_division_to_unique_key.sql`      | Unreleased             | Empties `competitor_log`, and makes it unique per `shooter_log_id`, `competitor_id` and `division`                                                                                    |
| `V11_24_0__rename_shooter_log_to_shooter_log_period.sql`                    | Unreleased             | Renames `shooter_log` to `shooter_log_period` and `shooter_log_match` to `shooter_log_period_match`, with their keys                                                                  |
| `V11_25_0__mark_competitor_results_and_logs_for_recalculation.sql`          | Unreleased             | Clears `date_calculated` on `competitor_result` and `competitor_log`, so they are calculated again by the new percentage rules                                                        |

---

## 🔗 Related Documentation

- [`AGENTS.md`](/AGENTS.md) — the Tech Stack section's short factual note on this convention, and the Release
  Checklist these migrations ship alongside.
- [`CONTRIBUTING.md`](/CONTRIBUTING.md) — the Database Profiles section covering where Flyway sits (schema source of
  truth for MySQL prod/dev; bypassed entirely by the `test` profile's H2 `create-drop`) and how each runtime profile
  applies (or skips) these migrations.
