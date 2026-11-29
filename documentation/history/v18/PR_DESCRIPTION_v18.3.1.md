## 🎯 Summary

- Calculated, averaged and formatted percentages, including a shooter log overall's average, are now cut off at their
  scale instead of rounded half up, so a percentage is never rounded up, such as `2` of `3` as `66.66` rather than
  `66.67`
- A shooter log's overall now averages a competitor's best six match percentages instead of the best four, and the
  calculation endpoint's OpenAPI text reads the number from `IpscConstants.SHOOTER_LOG_BEST_MATCHES`
- A migration marks every stored result for recalculation by the new rules, and the startup runner also recalculates a
  match or shooter log with a competitor who scored but has no result at all
- A PATCH release: no endpoint, request field or response field is added, removed or changed, and the only addition is
  a migration, though the percentages and overalls clients read can differ

## 📦 Key Changes

- **Changed:** `NumberUtil.calculatePercentage` cuts off with `RoundingMode.DOWN` and takes the whole before the part,
  and `NumberUtil.formatBigDecimal` rounds down; `IpscShooterLogOverallServiceImpl` cuts an overall's average off;
  `IpscConstants.SHOOTER_LOG_BEST_MATCHES` is raised from 4 to 6;
  `StartupRecalculationRunner` also recalculates a match or log with a scoring competitor who has no result, through
  three new repository queries
- **Added:** `V11_17_0`, which clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`
- **Tests:** `NumberUtilTest` expects percentages to be cut off, the overall tests derive their expectations from
  `SHOOTER_LOG_BEST_MATCHES`, and the runner and repository tests cover a scoring competitor with no result
- **Documentation:** `CHANGELOG.md`, `HISTORY.md`, `EVOLUTION_OVERVIEW.md` and `RELEASE_NOTES.md` cover 18.3.1;
  `flyway-migration-versioning.md` and `ARCHITECTURE.md`'s project structure are brought up to date; no improvement
  plan gap is added
- **Build:** project version bumped to 18.3.1 in `pom.xml` and the OpenAPI annotation

## 🧪 Test Plan

- [x] `./mvnw clean verify -Pcoverage` passes: 1,580 tests, no failures or errors, 3 skipped unless `FLYWAY_MYSQL_URL`
  is set, meeting the 97% line and branch minimums at 98.6% line and 99.5% branch coverage
- [x] `CHANGELOG.md`'s `[Unreleased]` section synced against the branch and renamed to `[18.3.1]`
- [x] Every `pom.xml` version override is still above the version Spring Boot 4.2.0 manages, so none is dropped
- [ ] Run the migrations against MySQL, with `FLYWAY_MYSQL_URL` set, and confirm `V11_17_0` applies
- [ ] Start the application against data calculated before this release and confirm the log reports the recalculation,
  and that a shooter result's percentage is cut off rather than rounded

## 🔗 Related Documentation

- [`RELEASE_NOTES.md`](/RELEASE_NOTES.md)
- [`CHANGELOG.md`](/CHANGELOG.md)
- [`HISTORY.md`](/HISTORY.md)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
