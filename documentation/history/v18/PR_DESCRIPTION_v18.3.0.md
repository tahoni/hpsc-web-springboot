## 🎯 Summary

- A shooter log's overall results are now calculated from the log's matches' match competitors, using their match
  percentage, instead of from shooter results, and are recalculated by the same five-minute update rule the other
  results use
- Shooter results, match results and overall results now include every competitor who scored, whether or not they are
  verified, so the bulk match competitor import no longer warns about an unverified competitor
- A migration marks every stored result for recalculation, and the startup runner now recalculates match results too,
  so existing data includes unverified competitors without a request
- A MINOR release: no request or response field is added, removed or changed, but the match result calculation
  endpoint gains a `409 Conflict` response while the startup recalculation runs, an externally visible addition
- Two `pom.xml` version pins that Spring Boot 4.2.0 now manages at the same version are dropped

## 📦 Key Changes

- **Changed:** `IpscShooterLogOverallServiceImpl` reads `match_competitor` rows through the new
  `MatchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch` and recalculates when a match competitor, a match
  or the log was updated at least five minutes after the oldest overall; `StartupRecalculationRunner` also recalculates
  match results, and the match result calculation answers `409` while it runs; the three result services no longer
  filter on a competitor being verified; `createMatchCompetitors` no longer adds a message for an unverified
  competitor
- **Added:** `V11_16_0`, which clears `date_calculated` on `shooter_result`, `match_result` and `shooter_log_overall`,
  and `MatchResultRepository.findMatchIdsWithoutDateCalculated`
- **Configuration:** `pom.xml` drops the `h2.version` override and the pinned `mysql-connector-j` version
- **Tests:** overall tests cover match competitors and the threshold, result tests expect unverified competitors to be
  ranked, and message assertions check IDs and dates instead of exact wording
- **Documentation:** the Javadoc and OpenAPI text, `README.md` and `ARCHITECTURE.md` describe the new behaviour;
  `CHANGELOG.md`, `HISTORY.md`, `EVOLUTION_OVERVIEW.md` and `RELEASE_NOTES.md` cover 18.3.0; improvement plan Gap #58 is
  added and closed
- **Build:** project version bumped to 18.3.0 in `pom.xml` and the OpenAPI annotation

## 🧪 Test Plan

- [x] `./mvnw clean verify -Pcoverage` passes: 1,559 tests, no failures or errors, 3 skipped unless `FLYWAY_MYSQL_URL`
  is set, meeting the 97% line and branch minimums at 98.6% line and 99.5% branch coverage
- [x] `CHANGELOG.md`'s `[Unreleased]` section synced against the branch and renamed to `[18.3.0]`
- [x] `./mvnw dependency:list` still resolves `h2` to 2.5.252 and `mysql-connector-j` to 26.10.0
- [x] Run the migrations against MySQL, with `FLYWAY_MYSQL_URL` set, and confirm `V11_16_0` applies
- [ ] Start the application against data calculated before this release and confirm the log reports the recalculation,
  including match results, and that a `POST /ipsc/match-results/matches/{matchId}` during it answers `409`
- [ ] Calculate a match that has an unverified competitor with points and confirm they are ranked in
  `GET /ipsc/shooter-results/matches/{matchId}` and `GET /ipsc/match-results/matches/{matchId}`
- [ ] Calculate a shooter log's overall results with an unverified competitor in it and confirm they are ranked, and
  that a second calculation straight afterwards returns the same results without recalculating
- [ ] Import a match competitor for an unverified competitor and confirm the row's `message` is empty

## 🔗 Related Documentation

- [`RELEASE_NOTES.md`](/RELEASE_NOTES.md)
- [`CHANGELOG.md`](/CHANGELOG.md)
- [`HISTORY.md`](/HISTORY.md)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
