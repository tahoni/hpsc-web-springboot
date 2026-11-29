package za.co.hpsc.web.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.enums.PowerFactor;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResultResponse;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Spring-context integration test for {@link IpscCompetitorResultService} - exercised through the interface type, with
 * a real Spring-wired {@code IpscCompetitorResultServiceImpl} bean backed by the H2 {@code test} profile database.
 */
@ActiveProfiles("test")
@EnableAutoConfiguration(excludeName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@SpringBootTest
@Transactional
class IpscCompetitorResultServiceIntegrationTest {

    @Autowired
    private IpscCompetitorResultService ipscCompetitorResultService;

    @Autowired
    private CompetitorRepository competitorRepository;

    @Autowired
    private IpscMatchRepository ipscMatchRepository;

    @Autowired
    private MatchCompetitorRepository matchCompetitorRepository;

    @Autowired
    private CompetitorResultRepository competitorResultRepository;

    // calculateMatchCompetitorResult()
    @Test
    void testCalculateMatchCompetitorResult_whenCalledTwice_thenUpdatesTheSameResults() throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        createMatchCompetitor(createCompetitor("HPSC-SR-006"), match, "100");
        createMatchCompetitor(createCompetitor("HPSC-SR-007"), match, "50");
        ipscCompetitorResultService.calculateMatchCompetitorResult(match.getId());

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.calculateMatchCompetitorResult(match.getId());

        // Assert
        assertEquals(2, holder.getCompetitorResults().size());
        assertEquals(2, competitorResultRepository.findAllByMatchIdWithDetails(match.getId()).size());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscCompetitorResultService.calculateMatchCompetitorResult(999_999L));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchHasCompetitors_thenPersistsRanksAndPercentages()
            throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        Competitor winner = createCompetitor("HPSC-SR-008");
        Competitor runnerUp = createCompetitor("HPSC-SR-009");
        createMatchCompetitor(winner, match, "200");
        createMatchCompetitor(runnerUp, match, "150");

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.calculateMatchCompetitorResult(match.getId());

        // Assert
        assertEquals(2, holder.getCompetitorResults().size());
        CompetitorResultResponse first = holder.getCompetitorResults().stream()
                .filter(result -> winner.getId().equals(result.getCompetitorId())).findFirst().orElseThrow();
        CompetitorResultResponse second = holder.getCompetitorResults().stream()
                .filter(result -> runnerUp.getId().equals(result.getCompetitorId())).findFirst().orElseThrow();
        assertEquals(1, first.getRankInLog());
        // The percentage is the match competitor's percentage field, as a percent
        assertEquals("200.00", first.getPercentageInLog());
        assertEquals(2, second.getRankInLog());
        assertEquals("150.00", second.getPercentageInLog());
        assertNotNull(second.getDateCalculated());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenPointsAreLaterCleared_thenClearsTheResultsPercentageAndRank()
            throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        Competitor kept = createCompetitor("HPSC-SR-010");
        Competitor cleared = createCompetitor("HPSC-SR-011");
        createMatchCompetitor(kept, match, "100");
        MatchCompetitor clearedMatchCompetitor = createMatchCompetitor(cleared, match, "50");
        createMatchCompetitor(createCompetitor("HPSC-SR-012"), match, "0");
        assertEquals(3, ipscCompetitorResultService.calculateMatchCompetitorResult(match.getId())
                .getCompetitorResults().size());
        clearedMatchCompetitor.setPoints(null);
        matchCompetitorRepository.saveAndFlush(clearedMatchCompetitor);

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.calculateMatchCompetitorResult(match.getId());

        // Assert
        assertEquals(3, holder.getCompetitorResults().size());
        CompetitorResultResponse keptResult = holder.getCompetitorResults().stream()
                .filter(result -> kept.getId().equals(result.getCompetitorId())).findFirst().orElseThrow();
        CompetitorResultResponse clearedResult = holder.getCompetitorResults().stream()
                .filter(result -> cleared.getId().equals(result.getCompetitorId())).findFirst().orElseThrow();
        assertEquals(1, keptResult.getRankInLog());
        assertEquals("100.00", keptResult.getPercentageInLog());
        assertNull(clearedResult.getRankInLog());
        assertNull(clearedResult.getPercentageInLog());
        assertEquals(3, competitorResultRepository.findAllByMatchIdWithDetails(match.getId()).size());
    }

    // getAllCompetitorResults()
    @Test
    void testGetAllCompetitorResults_whenMatchesHaveDifferentDates_thenOrdersThemByDate() {
        // Arrange
        IpscMatch later = createMatch("Later Match", LocalDate.of(2090, 6, 20));
        IpscMatch earlier = createMatch("Earlier Match", LocalDate.of(2090, 1, 10));

        // Act
        List<Long> matchIds = ipscCompetitorResultService.getAllCompetitorResults().stream()
                .map(holder -> holder.getMatch().getMatchId())
                .toList();

        // Assert
        assertTrue(matchIds.indexOf(earlier.getId()) < matchIds.indexOf(later.getId()));
    }

    @Test
    void testGetAllCompetitorResults_whenSeveralMatches_thenGroupsThemByMatchIncludingOnesWithNoResults() {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        IpscMatch otherMatch = createMatch("Match B", LocalDate.of(2026, 9, 12));
        Competitor competitor = createCompetitor("HPSC-SR-004");
        createCompetitorResult(competitor, match, "80");
        createCompetitorResult(competitor, otherMatch, "70");
        IpscMatch emptyMatch = createMatch("Match C", LocalDate.of(2026, 9, 12));

        // Act
        List<CompetitorResponseHolder> holders = ipscCompetitorResultService.getAllCompetitorResults();

        // Assert
        assertTrue(holders.stream().anyMatch(holder -> match.getId().equals(holder.getMatch().getMatchId())
                && (holder.getCompetitorResults().size() == 1)));
        assertTrue(holders.stream().anyMatch(holder -> otherMatch.getId().equals(holder.getMatch().getMatchId())
                && (holder.getCompetitorResults().size() == 1)));
        assertTrue(holders.stream().anyMatch(holder -> emptyMatch.getId().equals(holder.getMatch().getMatchId())
                && holder.getCompetitorResults().isEmpty()));
    }

    // getCompetitorResults()
    @Test
    void testGetCompetitorResults_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscCompetitorResultService.getCompetitorResults(999_999L));
    }

    @Test
    void testGetCompetitorResults_whenMatchHasNoResults_thenReturnsTheMatchWithNoResults() throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Empty Match", LocalDate.of(2026, 9, 12));

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(match.getId());

        // Assert
        assertEquals(match.getId(), holder.getMatch().getMatchId());
        assertTrue(holder.getCompetitorResults().isEmpty());
    }

    @Test
    void testGetCompetitorResults_whenMatchHasResults_thenReturnsOnlyThatMatchsResults() throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        IpscMatch otherMatch = createMatch("Match B", LocalDate.of(2026, 9, 12));
        Competitor first = createCompetitor("HPSC-SR-001");
        Competitor second = createCompetitor("HPSC-SR-002");
        CompetitorResult firstResult = createCompetitorResult(first, match, "90");
        CompetitorResult secondResult = createCompetitorResult(second, match, "80");
        createCompetitorResult(first, otherMatch, "100");

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(match.getId());

        // Assert
        assertEquals("Match A", holder.getMatch().getMatchName());
        assertEquals(List.of(firstResult.getId(), secondResult.getId()),
                holder.getCompetitorResults().stream().map(CompetitorResultResponse::getCompetitorResultId).toList());
    }

    // Helpers
    private Competitor createCompetitor(String clubNumber) {
        Competitor competitor = new Competitor();
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor.setIsVerified(true);
        competitor.setClubNumber(clubNumber);
        return competitorRepository.save(competitor);
    }

    private IpscMatch createMatch(String name, LocalDate date) {
        IpscMatch match = new IpscMatch();
        match.setName(name);
        match.setScheduledDate(date.atStartOfDay());
        return ipscMatchRepository.save(match);
    }

    private MatchCompetitor createMatchCompetitor(Competitor competitor, IpscMatch match, String points) {
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setMatch(match);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.JUNIOR);
        matchCompetitor.setFirearmType(FirearmType.HANDGUN);
        matchCompetitor.setDivision(Division.OPEN);
        matchCompetitor.setPowerFactor(PowerFactor.MAJOR);
        matchCompetitor.setPoints(new BigDecimal(points));
        // The percentage is a fraction, so points of 80 give a percentage of 0.80
        matchCompetitor.setPercentage(new BigDecimal(points).movePointLeft(2));
        return matchCompetitorRepository.saveAndFlush(matchCompetitor);
    }

    private CompetitorResult createCompetitorResult(Competitor competitor, IpscMatch match, String percentageInLog) {
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setMatch(match);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.JUNIOR);
        matchCompetitor.setFirearmType(FirearmType.HANDGUN);
        matchCompetitor.setDivision(Division.OPEN);
        matchCompetitor.setPowerFactor(PowerFactor.MAJOR);
        matchCompetitorRepository.saveAndFlush(matchCompetitor);

        CompetitorResult competitorResult = new CompetitorResult();
        competitorResult.setMatch(match);
        competitorResult.setCompetitor(competitor);
        competitorResult.setMatchCompetitor(matchCompetitor);
        competitorResult.setCompetitorCategory(CompetitorCategory.JUNIOR);
        competitorResult.setDivision(Division.OPEN);
        competitorResult.setPercentageInLog(new BigDecimal(percentageInLog));
        return competitorResultRepository.saveAndFlush(competitorResult);
    }
}
