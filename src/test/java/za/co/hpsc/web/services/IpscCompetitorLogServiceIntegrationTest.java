package za.co.hpsc.web.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.Club;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLog;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.enums.PowerFactor;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponse;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;
import za.co.hpsc.web.repositories.ClubRepository;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Spring-context integration test for {@link IpscCompetitorLogService} - exercised through the interface type,
 * with a real Spring-wired {@code IpscCompetitorLogServiceImpl} bean backed by the H2 {@code test} profile
 * database.
 */
@ActiveProfiles("test")
@EnableAutoConfiguration(excludeName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@SpringBootTest
@Transactional
class IpscCompetitorLogServiceIntegrationTest {

    @Autowired
    private IpscCompetitorLogService ipscCompetitorLogService;

    @Autowired
    private CompetitorRepository competitorRepository;

    @Autowired
    private IpscMatchRepository ipscMatchRepository;

    @Autowired
    private MatchCompetitorRepository matchCompetitorRepository;

    @Autowired
    private ShooterLogRepository shooterLogRepository;

    @Autowired
    private CompetitorLogRepository competitorLogRepository;

    @Autowired
    private ClubRepository clubRepository;

    @Autowired
    private CompetitorResultRepository competitorResultRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // calculateCompetitorLog()
    @Test
    void testCalculateCompetitorLog_whenCalledTwice_thenUpdatesTheSameOverallResults() throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        ShooterLog shooterLog = createShooterLog(match);
        createMatchCompetitor(createCompetitor("HPSC-SLO-001"), match, "100");
        createMatchCompetitor(createCompetitor("HPSC-SLO-002"), match, "50");
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        assertEquals(2, holder.getCompetitorLogResults().size());
        assertEquals(2, competitorLogRepository.findAllByShooterLogIdWithDetails(shooterLog.getId()).size());
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasSeveralMatches_thenAveragesAndRanksAcrossThem()
            throws NonFatalException {
        // Arrange
        IpscMatch first = createMatch("Match A", LocalDate.of(2026, 9, 12));
        IpscMatch second = createMatch("Match B", LocalDate.of(2026, 9, 19));
        ShooterLog shooterLog = createShooterLog(first, second);
        Competitor consistent = createCompetitor("HPSC-SLO-003");
        Competitor streaky = createCompetitor("HPSC-SLO-004");
        createMatchCompetitor(consistent, first, "90");
        createMatchCompetitor(streaky, first, "100");
        createMatchCompetitor(consistent, second, "100");
        createMatchCompetitor(streaky, second, "60");

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        // consistent: (90 / 100 * 100 + 100) / 2 = 95.00; streaky: (100 + 60 / 100 * 100) / 2 = 80.00
        CompetitorLogResponse consistentOverall = overallOf(holder, consistent);
        CompetitorLogResponse streakyOverall = overallOf(holder, streaky);
        assertEquals("95.00", consistentOverall.getPercentageInLog());
        assertEquals(1, consistentOverall.getRankInLog());
        assertEquals("80.00", streakyOverall.getPercentageInLog());
        assertEquals(2, streakyOverall.getRankInLog());
        assertNotNull(streakyOverall.getDateCalculated());
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchIsLaterRescheduledOutsideTheLog_thenThrowsAndKeepsTheOverallResults()
            throws NonFatalException {
        // Arrange
        IpscMatch first = createMatch("Match A", LocalDate.of(2026, 9, 12));
        IpscMatch second = createMatch("Match B", LocalDate.of(2026, 9, 19));
        ShooterLog shooterLog = createShooterLog(first, second);
        Competitor shooter = createCompetitor("HPSC-SLO-005");
        Competitor rival = createCompetitor("HPSC-SLO-006");
        createMatchCompetitor(shooter, first, "50");
        createMatchCompetitor(rival, first, "100");
        createMatchCompetitor(shooter, second, "80", "100");
        // shooter: (50 / 100 * 100 + 100) / 2 = 75.00, as the only competitor in the second match
        assertEquals("75.00", overallOf(ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId()),
                shooter).getPercentageInLog());
        second.setScheduledDate(LocalDate.of(2026, 10, 5).atStartOfDay());
        ipscMatchRepository.saveAndFlush(second);

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId()));
        assertTrue(exception.getMessage().contains(String.valueOf(second.getId())));
        assertTrue(exception.getMessage().contains("2026-10-05"));
        assertEquals("75.00", overallOf(ipscCompetitorLogService.getCompetitorLogResults(shooterLog.getId()),
                shooter).getPercentageInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchIsRescheduledWithinTheLog_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch first = createMatch("Match A", LocalDate.of(2026, 9, 12));
        IpscMatch second = createMatch("Match B", LocalDate.of(2026, 9, 19));
        ShooterLog shooterLog = createShooterLog(first, second);
        Competitor shooter = createCompetitor("HPSC-SLO-007");
        createMatchCompetitor(shooter, first, "50");
        createMatchCompetitor(createCompetitor("HPSC-SLO-008"), first, "100");
        createMatchCompetitor(shooter, second, "80", "100");
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());
        second.setScheduledDate(LocalDate.of(2026, 9, 25).atStartOfDay());
        ipscMatchRepository.saveAndFlush(second);

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        assertEquals("75.00", overallOf(holder, shooter).getPercentageInLog());
        assertEquals(2, holder.getCompetitorLogResults().size());
    }
    @Test
    void testCalculateCompetitorLog_whenShooterLogDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(999_999L));
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasNoMatches_thenReturnsTheLogWithNoOverallResults()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = createShooterLog();

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        assertEquals(shooterLog.getId(), holder.getShooterLog().getShooterLogId());
        assertTrue(holder.getCompetitorLogResults().isEmpty());
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasMoreMatchesThanCount_thenRecordsEachCompetitorsBestMatches()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = createLogWithOneMoreMatchThanCountedAndTwoCompetitors();
        List<IpscMatch> matches = shooterLog.getMatches();
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        Competitor shooter = competitorRepository.findAll().stream()
                .filter(competitor -> "HPSC-SLO-101".equals(competitor.getClubNumber())).findFirst().orElseThrow();
        Competitor rival = competitorRepository.findAll().stream()
                .filter(competitor -> "HPSC-SLO-102".equals(competitor.getClubNumber())).findFirst().orElseThrow();

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        // The shooter's best matches are the first ones, as the percentages fall, dropping the last
        assertEquals(matches.subList(0, best).stream().map(IpscMatch::getId).collect(Collectors.toSet()),
                Set.copyOf(overallOf(holder, shooter).getMatchIds()));
        // The rival is on 100 in every match, so the oldest match is the one dropped
        assertEquals(matches.subList(1, best + 1).stream().map(IpscMatch::getId).collect(Collectors.toSet()),
                Set.copyOf(overallOf(holder, rival).getMatchIds()));
    }

    @Test
    void testCalculateCompetitorLog_whenCalledAgainAfterMatchesWereRecorded_thenDoesNotDuplicateThem()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = createLogWithOneMoreMatchThanCountedAndTwoCompetitors();
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Assert
        assertEquals(2, holder.getCompetitorLogResults().size());
        holder.getCompetitorLogResults().forEach(overall ->
                assertEquals(IpscConstants.SHOOTER_LOG_BEST_MATCHES, overall.getMatchIds().size()));
        assertEquals(2L * IpscConstants.SHOOTER_LOG_BEST_MATCHES, countOverallMatchRows(shooterLog));
        // Fetching the matches joins one row per match, so each overall must still be returned once
        assertEquals(2, competitorLogRepository.findAllByShooterLogIdWithDetails(shooterLog.getId()).size());
        assertEquals(2, competitorLogRepository.findAllWithDetails().stream()
                .filter(overall -> shooterLog.getId().equals(overall.getShooterLog().getId())).count());
    }

    @Test
    void testCalculateCompetitorLog_whenAnOverallIsDeleted_thenItsMatchRowsAreRemoved()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = createLogWithOneMoreMatchThanCountedAndTwoCompetitors();
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());
        assertEquals(2L * IpscConstants.SHOOTER_LOG_BEST_MATCHES, countOverallMatchRows(shooterLog));

        // Act
        competitorLogRepository.deleteAll(competitorLogRepository.findAllByShooterLogId(shooterLog.getId()));
        competitorLogRepository.flush();

        // Assert
        assertEquals(0, countOverallMatchRows(shooterLog));
    }

    // Without a surrounding transaction
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testCalculateCompetitorLog_whenNoTransactionIsActive_thenCalculatesAndReadsBackWithoutAnOpenSession()
            throws NonFatalException {
        // Without this test's usual rolled-back transaction a match's club, and the matches of an overall, are lazy
        // associations that can no longer be loaded once a service call returns, so nothing may read them afterwards.
        Club club = null;
        List<IpscMatch> matches = new ArrayList<>();
        List<Competitor> competitors = new ArrayList<>();
        List<MatchCompetitor> matchCompetitors = new ArrayList<>();
        ShooterLog shooterLog = null;
        try {
            // Arrange
            club = new Club();
            club.setName("Overall Test Club");
            club.setIdentifier(IpscConstants.HOME_CLUB_IDENTIFIER);
            club = clubRepository.save(club);
            for (int index = 0; index <= IpscConstants.SHOOTER_LOG_BEST_MATCHES; index++) {
                IpscMatch match = new IpscMatch();
                match.setName("Match " + (index + 1));
                match.setScheduledDate(LocalDate.of(2026, 9, 1).plusDays(index).atStartOfDay());
                match.setClub(club);
                matches.add(ipscMatchRepository.save(match));
            }
            shooterLog = createShooterLog(matches.toArray(new IpscMatch[0]));
            Competitor shooter = createCompetitor("HPSC-SLO-NT-1");
            Competitor rival = createCompetitor("HPSC-SLO-NT-2");
            competitors.add(shooter);
            competitors.add(rival);
            for (int index = 0; index < matches.size(); index++) {
                matchCompetitors.add(createMatchCompetitor(shooter, matches.get(index), pointsAt(index)));
                matchCompetitors.add(createMatchCompetitor(rival, matches.get(index), "100"));
            }
            Long shooterLogId = shooterLog.getId();

            // Act
            CompetitorLogResponseHolder calculated = ipscCompetitorLogService.calculateCompetitorLog(shooterLogId);
            CompetitorLogResponseHolder recalculated = ipscCompetitorLogService.calculateCompetitorLog(shooterLogId);
            CompetitorLogResponseHolder read = ipscCompetitorLogService.getCompetitorLogResults(shooterLogId);
            List<CompetitorLogResponseHolder> all = ipscCompetitorLogService.getAllCompetitorLogResults();

            // Assert
            for (CompetitorLogResponseHolder holder : List.of(calculated, recalculated, read)) {
                assertEquals(2, holder.getCompetitorLogResults().size());
                holder.getCompetitorLogResults()
                        .forEach(overall -> assertEquals(IpscConstants.SHOOTER_LOG_BEST_MATCHES,
                                overall.getMatchIds().size()));
            }
            assertTrue(all.stream().anyMatch(holder -> shooterLogId.equals(holder.getShooterLog().getShooterLogId())
                    && (holder.getCompetitorLogResults().size() == 2)));
        } finally {
            if (shooterLog != null) {
                competitorLogRepository.deleteAll(competitorLogRepository.findAllByShooterLogId(shooterLog.getId()));
            }
            matches.forEach(match -> competitorResultRepository.deleteAll(
                    competitorResultRepository.findAllByMatchIdWithDetails(match.getId())));
            if (shooterLog != null) {
                shooterLogRepository.deleteById(shooterLog.getId());
            }
            matchCompetitorRepository.deleteAll(matchCompetitors);
            ipscMatchRepository.deleteAll(matches);
            competitorRepository.deleteAll(competitors);
            if (club != null) {
                clubRepository.delete(club);
            }
        }
    }

    // getAllCompetitorLogResults()
    @Test
    void testGetAllCompetitorLogResults_whenOverallsWereCalculated_thenIncludesTheirMatchIds()
            throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        ShooterLog shooterLog = createShooterLog(match);
        createMatchCompetitor(createCompetitor("HPSC-SLO-103"), match, "80");
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Act
        List<CompetitorLogResponseHolder> holders = ipscCompetitorLogService.getAllCompetitorLogResults();

        // Assert
        CompetitorLogResponseHolder holder = holders.stream()
                .filter(candidate -> shooterLog.getId().equals(candidate.getShooterLog().getShooterLogId()))
                .findFirst().orElseThrow();
        assertEquals(List.of(match.getId()), holder.getCompetitorLogResults().getFirst().getMatchIds());
    }

    @Test
    void testGetAllCompetitorLogResults_whenSeveralLogs_thenGroupsThemByLogIncludingOnesWithNoOverallResults()
            throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        ShooterLog calculated = createShooterLog(match);
        createMatchCompetitor(createCompetitor("HPSC-SLO-005"), match, "80");
        ipscCompetitorLogService.calculateCompetitorLog(calculated.getId());
        ShooterLog empty = createShooterLog();

        // Act
        List<CompetitorLogResponseHolder> holders = ipscCompetitorLogService.getAllCompetitorLogResults();

        // Assert
        assertTrue(holders.stream().anyMatch(holder -> calculated.getId().equals(holder.getShooterLog()
                .getShooterLogId()) && (holder.getCompetitorLogResults().size() == 1)));
        assertTrue(holders.stream().anyMatch(holder -> empty.getId().equals(holder.getShooterLog().getShooterLogId())
                && holder.getCompetitorLogResults().isEmpty()));
    }

    // getCompetitorLogResults()
    @Test
    void testGetCompetitorLogResults_whenOverallWasCalculated_thenIncludesItsMatchIds()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = createLogWithOneMoreMatchThanCountedAndTwoCompetitors();
        ipscCompetitorLogService.calculateCompetitorLog(shooterLog.getId());

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.getCompetitorLogResults(shooterLog.getId());

        // Assert
        assertEquals(2, holder.getCompetitorLogResults().size());
        holder.getCompetitorLogResults().forEach(overall ->
                assertEquals(IpscConstants.SHOOTER_LOG_BEST_MATCHES, overall.getMatchIds().size()));
    }

    @Test
    void testGetCompetitorLogResults_whenShooterLogDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscCompetitorLogService.getCompetitorLogResults(999_999L));
    }

    @Test
    void testGetCompetitorLogResults_whenLogHasOverallResults_thenReturnsOnlyThatLogsOverallResults()
            throws NonFatalException {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 9, 12));
        ShooterLog shooterLog = createShooterLog(match);
        ShooterLog otherLog = createShooterLog(match);
        Competitor competitor = createCompetitor("HPSC-SLO-006");
        CompetitorLog overall = createCompetitorLog(shooterLog, competitor);
        createCompetitorLog(otherLog, competitor);

        // Act
        CompetitorLogResponseHolder holder =
                ipscCompetitorLogService.getCompetitorLogResults(shooterLog.getId());

        // Assert
        assertEquals(shooterLog.getId(), holder.getShooterLog().getShooterLogId());
        assertEquals(List.of(match.getId()), holder.getShooterLog().getMatchIds());
        assertEquals(List.of(overall.getId()),
                holder.getCompetitorLogResults().stream().map(CompetitorLogResponse::getCompetitorLogId)
                        .toList());
    }

    // Helpers
    /**
     * A log of one more match than counts towards an overall, a day apart, with two competitors in each: the shooter on
     * 95, 90, 85 and so on, falling by five a match, against a rival on 100 in every match. The first competitor's club
     * number is HPSC-SLO-101 and the rival's is HPSC-SLO-102.
     */
    private ShooterLog createLogWithOneMoreMatchThanCountedAndTwoCompetitors() {
        List<IpscMatch> matches = new ArrayList<>();
        for (int index = 0; index <= IpscConstants.SHOOTER_LOG_BEST_MATCHES; index++) {
            matches.add(createMatch("Match " + (index + 1), LocalDate.of(2026, 9, 1).plusDays(index)));
        }
        ShooterLog shooterLog = createShooterLog(matches.toArray(new IpscMatch[0]));
        Competitor shooter = createCompetitor("HPSC-SLO-101");
        Competitor rival = createCompetitor("HPSC-SLO-102");
        for (int index = 0; index < matches.size(); index++) {
            createMatchCompetitor(shooter, matches.get(index), pointsAt(index));
            createMatchCompetitor(rival, matches.get(index), "100");
        }
        return shooterLog;
    }

    /** The shooter's points in the match at the given position, falling by five a match from 95. */
    private String pointsAt(int index) {
        return String.valueOf(95 - (5 * index));
    }

    private long countOverallMatchRows(ShooterLog shooterLog) {
        return ((Number) entityManager.createNativeQuery("select count(*) from competitor_log_match "
                        + "where competitor_log_id in "
                        + "(select id from competitor_log where shooter_log_id = :shooterLogId)")
                .setParameter("shooterLogId", shooterLog.getId())
                .getSingleResult()).longValue();
    }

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
        // The rival in each match scores 100, so each competitor's match percentage equals their points
        return createMatchCompetitor(competitor, match, points, points);
    }

    private MatchCompetitor createMatchCompetitor(Competitor competitor, IpscMatch match, String points,
                                                  String percentage) {
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setMatch(match);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.JUNIOR);
        matchCompetitor.setFirearmType(FirearmType.HANDGUN);
        matchCompetitor.setDivision(Division.OPEN);
        matchCompetitor.setPowerFactor(PowerFactor.MAJOR);
        matchCompetitor.setPoints(new BigDecimal(points));
        matchCompetitor.setPercentage(new BigDecimal(percentage));
        return matchCompetitorRepository.saveAndFlush(matchCompetitor);
    }

    private ShooterLog createShooterLog(IpscMatch... matches) {
        ShooterLog shooterLog = new ShooterLog();
        shooterLog.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLog.setEndDate(LocalDate.of(2026, 9, 30));
        shooterLog.setMatches(new ArrayList<>(List.of(matches)));
        return shooterLogRepository.saveAndFlush(shooterLog);
    }

    private CompetitorLog createCompetitorLog(ShooterLog shooterLog, Competitor competitor) {
        CompetitorLog overall = new CompetitorLog();
        overall.setShooterLog(shooterLog);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.JUNIOR);
        overall.setDivision(Division.OPEN);
        return competitorLogRepository.saveAndFlush(overall);
    }

    private CompetitorLogResponse overallOf(CompetitorLogResponseHolder holder, Competitor competitor) {
        return holder.getCompetitorLogResults().stream()
                .filter(overall -> competitor.getId().equals(overall.getCompetitorId()))
                .findFirst()
                .orElseThrow();
    }
}
