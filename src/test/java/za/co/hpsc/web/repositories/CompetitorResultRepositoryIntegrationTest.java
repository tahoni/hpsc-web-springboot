package za.co.hpsc.web.repositories;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Spring-context integration test for {@link CompetitorResultRepository}'s {@code findMatchIdsWithoutDateCalculated}
 * query, against the H2 {@code test} profile database.
 */
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class CompetitorResultRepositoryIntegrationTest {

    @Autowired
    private CompetitorResultRepository competitorResultRepository;

    @Autowired
    private EntityManager entityManager;

    // findMatchIdsWithoutDateCalculated()
    @Test
    void testFindMatchIdsWithoutDateCalculated_whenOnlySomeMatchesHaveAnUncalculatedResult_thenReturnsThoseOnce() {
        // Arrange
        IpscMatch uncalculated = ScoringFixtures.match(entityManager, "Match A");
        IpscMatch calculated = ScoringFixtures.match(entityManager, "Match B");
        persistResult(uncalculated, "Jane", null);
        persistResult(uncalculated, "John", null);
        persistResult(calculated, "Jill", LocalDateTime.now());
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Long> found = competitorResultRepository.findMatchIdsWithoutDateCalculated();

        // Assert
        assertTrue(found.contains(uncalculated.getId()));
        assertFalse(found.contains(calculated.getId()));
        assertEquals(1, found.stream().filter(uncalculated.getId()::equals).count());
    }

    // findMatchIdsWithoutResultForMatchCompetitor()
    @Test
    void testFindMatchIdsWithoutResultForMatchCompetitor_whenSomeHaveNoResult_thenReturnsTheirMatches() {
        // Arrange
        IpscMatch missing = ScoringFixtures.match(entityManager, "Match A");
        IpscMatch covered = ScoringFixtures.match(entityManager, "Match B");
        IpscMatch unscored = ScoringFixtures.match(entityManager, "Match C");
        persistMatchCompetitor(missing, "Jane", new BigDecimal("80"));
        persistMatchCompetitor(missing, "John", new BigDecimal("90"));
        persistResultFor(persistMatchCompetitor(covered, "Jill", new BigDecimal("70")));
        persistMatchCompetitor(unscored, "Joan", null);
        persistMatchCompetitor(unscored, "Jack", BigDecimal.ZERO);
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Long> found = competitorResultRepository.findMatchIdsWithoutResultForMatchCompetitor();

        // Assert
        assertTrue(found.contains(missing.getId()));
        assertFalse(found.contains(covered.getId()));
        // A competitor without points has no result either, so their match is found as well
        assertTrue(found.contains(unscored.getId()));
        assertEquals(1, found.stream().filter(missing.getId()::equals).count());
    }

    @Test
    void testFindMatchIdsWithoutResultForMatchCompetitor_whenOneCompetitorOfAMatchHasNoResult_thenReturnsTheMatch() {
        // Arrange
        IpscMatch match = ScoringFixtures.match(entityManager, "Match A");
        persistResultFor(persistMatchCompetitor(match, "Jane", new BigDecimal("80")));
        persistMatchCompetitor(match, "John", new BigDecimal("90"));
        entityManager.flush();
        entityManager.clear();

        // Act
        List<Long> found = competitorResultRepository.findMatchIdsWithoutResultForMatchCompetitor();

        // Assert
        assertTrue(found.contains(match.getId()));
    }

    private MatchCompetitor persistMatchCompetitor(IpscMatch match, String firstName, BigDecimal points) {
        Competitor competitor = ScoringFixtures.competitor(entityManager, firstName);
        MatchCompetitor matchCompetitor = ScoringFixtures.matchCompetitor(entityManager, competitor, match);
        matchCompetitor.setPoints(points);
        return matchCompetitor;
    }

    private void persistResultFor(MatchCompetitor matchCompetitor) {
        CompetitorResult result = new CompetitorResult();
        result.setMatch(matchCompetitor.getMatch());
        result.setCompetitor(matchCompetitor.getCompetitor());
        result.setMatchCompetitor(matchCompetitor);
        result.setCompetitorCategory(CompetitorCategory.NONE);
        result.setDivision(Division.OPEN);
        result.setDateCalculated(LocalDateTime.now());
        entityManager.persist(result);
    }

    private void persistResult(IpscMatch match, String firstName, LocalDateTime dateCalculated) {
        Competitor competitor = ScoringFixtures.competitor(entityManager, firstName);
        MatchCompetitor matchCompetitor = ScoringFixtures.matchCompetitor(entityManager, competitor, match);
        CompetitorResult result = new CompetitorResult();
        result.setMatch(match);
        result.setCompetitor(competitor);
        result.setMatchCompetitor(matchCompetitor);
        result.setCompetitorCategory(CompetitorCategory.NONE);
        result.setDivision(Division.OPEN);
        result.setDateCalculated(dateCalculated);
        entityManager.persist(result);
    }
}
