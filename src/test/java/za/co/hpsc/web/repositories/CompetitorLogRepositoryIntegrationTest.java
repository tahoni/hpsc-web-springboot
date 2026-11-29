package za.co.hpsc.web.repositories;

import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring-context integration test for {@link CompetitorLogRepository}'s {@code existsByCompetitorId} query — the
 * check behind the reject-not-cascade competitor delete — and the fetch joins of its {@code WithDetails} queries,
 * against the H2 {@code test} profile database. The fetch tests flush and clear the persistence context before reading
 * back, so they observe what the query loaded rather than cached entities.
 */
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class CompetitorLogRepositoryIntegrationTest {

    @Autowired
    private CompetitorLogRepository competitorLogRepository;

    @Autowired
    private EntityManager entityManager;

    // existsByCompetitorId()
    @Test
    void testExistsByCompetitorId_whenCompetitorHasAnOverallRow_thenReturnsTrue() {
        // Arrange
        Competitor competitor = ScoringFixtures.competitor(entityManager, "Jane");
        persistOverall(competitor);

        // Act & Assert
        assertTrue(competitorLogRepository.existsByCompetitorId(competitor.getId()));
    }

    @Test
    void testExistsByCompetitorId_whenOnlyAnotherCompetitorHasAnOverallRow_thenReturnsFalse() {
        // Arrange
        Competitor competitor = ScoringFixtures.competitor(entityManager, "Jane");
        persistOverall(ScoringFixtures.competitor(entityManager, "John"));

        // Act & Assert
        assertFalse(competitorLogRepository.existsByCompetitorId(competitor.getId()));
    }

    // findAllByShooterLogPeriodIdWithDetails()
    @Test
    void testFindAllByShooterLogPeriodIdWithDetails_whenOverallHasMatches_thenFetchesThemOnceWithTheLogAndCompetitor() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = ScoringFixtures.shooterLogPeriod(entityManager);
        IpscMatch first = ScoringFixtures.match(entityManager, "Match A");
        IpscMatch second = ScoringFixtures.match(entityManager, "Match B");
        persistOverall(shooterLogPeriod, ScoringFixtures.competitor(entityManager, "Jane"), first, second);
        flushAndClear();

        // Act
        List<CompetitorLog> found =
                competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriod.getId());

        // Assert
        // The matches are joined one row each, so the overall must still come back once
        assertEquals(1, found.size());
        CompetitorLog overall = found.getFirst();
        assertTrue(Hibernate.isInitialized(overall.getShooterLogPeriod()));
        assertTrue(Hibernate.isInitialized(overall.getCompetitor()));
        assertTrue(Hibernate.isInitialized(overall.getMatches()));
        assertEquals(Set.of(first.getId(), second.getId()), matchIdsOf(overall));
    }

    @Test
    void testFindAllByShooterLogPeriodIdWithDetails_whenOverallHasNoMatches_thenStillReturnsItWithEmptyMatches() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = ScoringFixtures.shooterLogPeriod(entityManager);
        persistOverall(shooterLogPeriod, ScoringFixtures.competitor(entityManager, "Jane"));
        flushAndClear();

        // Act
        List<CompetitorLog> found =
                competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriod.getId());

        // Assert
        assertEquals(1, found.size());
        assertTrue(Hibernate.isInitialized(found.getFirst().getMatches()));
        assertTrue(found.getFirst().getMatches().isEmpty());
    }

    @Test
    void testFindAllByShooterLogPeriodIdWithDetails_whenAnotherLogHasOveralls_thenReturnsOnlyTheRequestedLogsOveralls() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = ScoringFixtures.shooterLogPeriod(entityManager);
        ShooterLogPeriod otherLog = ScoringFixtures.shooterLogPeriod(entityManager);
        IpscMatch match = ScoringFixtures.match(entityManager, "Match A");
        CompetitorLog overall =
                persistOverall(shooterLogPeriod, ScoringFixtures.competitor(entityManager, "Jane"), match);
        persistOverall(otherLog, ScoringFixtures.competitor(entityManager, "John"), match);
        flushAndClear();

        // Act
        List<CompetitorLog> found =
                competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriod.getId());

        // Assert
        assertEquals(List.of(overall.getId()), found.stream().map(CompetitorLog::getId).toList());
    }

    // findAllWithDetails()
    @Test
    void testFindAllWithDetails_whenOverallHasMatches_thenFetchesThemOnceWithTheLogAndCompetitor() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = ScoringFixtures.shooterLogPeriod(entityManager);
        IpscMatch first = ScoringFixtures.match(entityManager, "Match A");
        IpscMatch second = ScoringFixtures.match(entityManager, "Match B");
        CompetitorLog saved =
                persistOverall(shooterLogPeriod, ScoringFixtures.competitor(entityManager, "Jane"), first, second);
        flushAndClear();

        // Act
        List<CompetitorLog> found = competitorLogRepository.findAllWithDetails().stream()
                .filter(overall -> saved.getId().equals(overall.getId())).toList();

        // Assert
        assertEquals(1, found.size());
        CompetitorLog overall = found.getFirst();
        assertTrue(Hibernate.isInitialized(overall.getShooterLogPeriod()));
        assertTrue(Hibernate.isInitialized(overall.getCompetitor()));
        assertTrue(Hibernate.isInitialized(overall.getMatches()));
        assertEquals(Set.of(first.getId(), second.getId()), matchIdsOf(overall));
    }

    @Test
    void testFindAllWithDetails_whenOverallHasNoMatches_thenStillReturnsItWithEmptyMatches() {
        // Arrange
        CompetitorLog saved = persistOverall(ScoringFixtures.shooterLogPeriod(entityManager),
                ScoringFixtures.competitor(entityManager, "Jane"));
        flushAndClear();

        // Act
        List<CompetitorLog> found = competitorLogRepository.findAllWithDetails().stream()
                .filter(overall -> saved.getId().equals(overall.getId())).toList();

        // Assert
        assertEquals(1, found.size());
        assertTrue(Hibernate.isInitialized(found.getFirst().getMatches()));
        assertTrue(found.getFirst().getMatches().isEmpty());
    }

    // findShooterLogPeriodIdsWithoutDateCalculated()
    @Test
    void testFindShooterLogPeriodIdsWithoutDateCalculated_whenOnlySomeLogsHaveAnUncalculatedOverall_thenReturnsThoseOnce() {
        // Arrange
        ShooterLogPeriod uncalculated = ScoringFixtures.shooterLogPeriod(entityManager);
        ShooterLogPeriod calculated = ScoringFixtures.shooterLogPeriod(entityManager);
        persistOverall(uncalculated, ScoringFixtures.competitor(entityManager, "Jane"));
        persistOverall(uncalculated, ScoringFixtures.competitor(entityManager, "John"));
        persistOverall(calculated, ScoringFixtures.competitor(entityManager, "Jill"))
                .setDateCalculated(LocalDateTime.now());
        flushAndClear();

        // Act
        List<Long> found = competitorLogRepository.findShooterLogPeriodIdsWithoutDateCalculated();

        // Assert
        assertTrue(found.contains(uncalculated.getId()));
        assertFalse(found.contains(calculated.getId()));
        assertEquals(1, found.stream().filter(uncalculated.getId()::equals).count());
    }

    private void persistOverall(Competitor competitor) {
        persistOverall(ScoringFixtures.shooterLogPeriod(entityManager), competitor);
    }

    // findShooterLogPeriodIdsWithoutCompetitorLogForScoringCompetitor()
    @Test
    void testFindShooterLogPeriodIdsWithoutCompetitorLogForScoringCompetitor_whenSomeLackAnOverall_thenReturnsThoseLogsOnce() {
        // Arrange
        IpscMatch matchA = ScoringFixtures.match(entityManager, "Match A");
        IpscMatch matchB = ScoringFixtures.match(entityManager, "Match B");
        ShooterLogPeriod missing = persistLog(matchA, matchB);
        ShooterLogPeriod covered = persistLog(matchA);
        ShooterLogPeriod unscored = persistLog(ScoringFixtures.match(entityManager, "Match C"));
        Competitor jane = ScoringFixtures.competitor(entityManager, "Jane");
        Competitor john = ScoringFixtures.competitor(entityManager, "John");
        persistScoring(matchA, jane, new BigDecimal("80"));
        persistScoring(matchB, jane, new BigDecimal("70"));
        persistScoring(matchA, john, new BigDecimal("90"));
        persistOverallIn(covered, jane);
        persistOverallIn(covered, john);
        persistOverallIn(missing, jane);
        persistScoring(unscored.getMatches().getFirst(), jane, null);
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Long> found = competitorLogRepository.findShooterLogPeriodIdsWithoutCompetitorLogForScoringCompetitor();

        // Assert
        // John scored in the missing log's first match but has no overall in it, and the other logs lack nobody
        assertTrue(found.contains(missing.getId()));
        assertFalse(found.contains(covered.getId()));
        // A competitor without points takes no part in the log, so it is not found for them
        assertFalse(found.contains(unscored.getId()));
        assertEquals(1, found.stream().filter(missing.getId()::equals).count());
    }

    private ShooterLogPeriod persistLog(IpscMatch... matches) {
        ShooterLogPeriod shooterLogPeriod = ScoringFixtures.shooterLogPeriod(entityManager);
        shooterLogPeriod.setMatches(new ArrayList<>(List.of(matches)));
        entityManager.persist(shooterLogPeriod);
        return shooterLogPeriod;
    }

    private void persistScoring(IpscMatch match, Competitor competitor, BigDecimal points) {
        MatchCompetitor matchCompetitor = ScoringFixtures.matchCompetitor(entityManager, competitor, match);
        matchCompetitor.setPoints(points);
        // A competitor result, which has a percentage only when the competitor scored
        CompetitorResult competitorResult = new CompetitorResult();
        competitorResult.setMatch(match);
        competitorResult.setCompetitor(competitor);
        competitorResult.setMatchCompetitor(matchCompetitor);
        competitorResult.setCompetitorCategory(matchCompetitor.getCompetitorCategory());
        competitorResult.setDivision(matchCompetitor.getDivision());
        competitorResult.setPercentageInLog(points);
        competitorResult.setDateCalculated(LocalDateTime.now());
        entityManager.persist(competitorResult);
    }

    private void persistOverallIn(ShooterLogPeriod shooterLogPeriod, Competitor competitor) {
        CompetitorLog overall = new CompetitorLog();
        overall.setShooterLogPeriod(shooterLogPeriod);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        overall.setDateCalculated(LocalDateTime.now());
        entityManager.persist(overall);
    }

    private CompetitorLog persistOverall(ShooterLogPeriod shooterLogPeriod, Competitor competitor, IpscMatch... matches) {
        CompetitorLog overall = new CompetitorLog();
        overall.setShooterLogPeriod(shooterLogPeriod);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        overall.setMatches(new ArrayList<>(List.of(matches)));
        entityManager.persist(overall);
        return overall;
    }

    private Set<Long> matchIdsOf(CompetitorLog overall) {
        return overall.getMatches().stream().map(IpscMatch::getId).collect(Collectors.toSet());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
