## 🎯 Summary

- Renames shooter results, shooter log overalls and shooter logs to competitor results, competitor logs and shooter log
  periods across code, tables and endpoints
- Removes the match result and its `/ipsc/match-results` endpoints
- Scores competitors by the match competitor's own percentage, per division, with an optional `bestMatchesCount` on the
  shooter log period
- A MAJOR release: three endpoint families are renamed and one is removed, each flagged **Breaking** in the changelog

## 📦 Key Changes

- **Added:** nullable `ShooterLogPeriod.bestMatchesCount` and migrations `V11_19_0` to `V11_25_0`
- **Changed:** `/ipsc/competitor-results`, `/ipsc/competitor-log-results` and `/ipsc/shooter-log-periods` replace the old
  paths, `shooterLogId` becomes `shooterLogPeriodId`, results include every match competitor, competitor logs are
  calculated per division, and the retrieve endpoints calculate first and return `409` during the startup recalculation;
  a period with a match outside its dates has its competitor logs deleted
- **Removed:** `MatchResult`, its service, controller and table, `IpscConstants.SHOOTER_LOG_BEST_MATCHES` and unused
  methods
- **Documentation:** the v17.0.0 – v18.3.1 changelog, history, evolution entries, release notes and PR descriptions
  are archived in `documentation/archive/v17-v18/`

## 🧪 Test Plan

- [x] `./mvnw clean verify -Pcoverage` passes: 1,543 tests, 3 skipped, 98.4% line and 99.5% branch coverage
- [ ] Apply the migrations to a copy of the production database and confirm the startup recalculation completes
- [ ] Check the renamed endpoints and the `409` on the `GET` endpoints during recalculation

## 🔗 Related Documentation

- [`RELEASE_NOTES.md`](/RELEASE_NOTES.md)
- [`CHANGELOG.md`](/CHANGELOG.md)
- [`HISTORY.md`](/HISTORY.md)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
