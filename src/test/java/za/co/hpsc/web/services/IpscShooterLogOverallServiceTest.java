package za.co.hpsc.web.services;

import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import za.co.hpsc.web.configs.StartupRecalculationStatus;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.Club;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLog;
import za.co.hpsc.web.domain.ShooterLogOverall;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.shooterlogoverall.response.ShooterLogOverallResponse;
import za.co.hpsc.web.models.ipsc.shooterlogoverall.response.ShooterLogOverallResponseHolder;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.ShooterLogOverallRepository;
import za.co.hpsc.web.repositories.ShooterLogRepository;
import za.co.hpsc.web.services.impl.IpscShooterLogOverallServiceImpl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpscShooterLogOverallServiceTest {

    @Mock
    private ShooterLogRepository shooterLogRepository;

    @Mock
    private ShooterLogOverallRepository shooterLogOverallRepository;

    @Mock
    private MatchCompetitorRepository matchCompetitorRepository;

    @Mock
    private TransactionService transactionService;

    @Mock
    private StartupRecalculationStatus startupRecalculationStatus;

    @InjectMocks
    private IpscShooterLogOverallServiceImpl ipscShooterLogOverallService;

    // calculateShooterLogOverall() while the startup recalculation runs
    @Test
    void testCalculateShooterLogOverall_whenTheStartupRecalculationIsRunning_thenThrowsAndTouchesNothing() {
        // Arrange
        doThrow(new RecalculationInProgressException("busy")).when(startupRecalculationStatus).ensureNotRunning();

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscShooterLogOverallService.calculateShooterLogOverall(1L));
        verifyNoInteractions(shooterLogRepository, shooterLogOverallRepository, matchCompetitorRepository, transactionService);
    }

    // calculateShooterLogOverall()
    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasFewerMatchesThanCount_thenAveragesAllOfThem()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = shooterLog(1L, match(10L, 1), match(11L, 2));
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, shooterLog.getMatches().get(0), competitor, "100", Division.OPEN),
                competitorResult(101L, shooterLog.getMatches().get(1), competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertSame(shooterLog, saved.getShooterLog());
        assertSame(competitor, saved.getCompetitor());
        assertEquals(new BigDecimal("90.00"), saved.getPercentageInLog());
        assertEquals(1, saved.getRankInLog());
        assertNotNull(saved.getDateCalculated());
    }

    @Test
    void testCalculateShooterLogOverall_whenTheAverageNeedsRounding_thenCutsItOffInsteadOfRoundingUp()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = shooterLog(1L, match(10L, 1), match(11L, 2), match(12L, 3));
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, shooterLog.getMatches().get(0), competitor, "100", Division.OPEN),
                competitorResult(101L, shooterLog.getMatches().get(1), competitor, "100", Division.OPEN),
                competitorResult(102L, shooterLog.getMatches().get(2), competitor, "99.99", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // 299.99 / 3 is 99.9966..., which rounds half up to 100.00 but is cut off at 99.99
        assertEquals(new BigDecimal("99.99"), savedOverallResults().getFirst().getPercentageInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenTheLogsMatchesWereNotLoaded_thenCalculatesNothing()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = shooterLog(1L);
        shooterLog.setMatches(null);
        when(shooterLogRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLog));
        when(shooterLogOverallRepository.findAllByShooterLogIdWithDetails(1L)).thenReturn(List.of());

        // Act
        ShooterLogOverallResponseHolder holder =
                assertDoesNotThrow(() -> ipscShooterLogOverallService.calculateShooterLogOverall(1L));

        // Assert
        assertTrue(holder.getShooterLogOverallResults().isEmpty());
        verifyNoInteractions(matchCompetitorRepository);
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorsAreNotVerified_thenStillIncludesAndRanksThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor verified = competitor(5L);
        Competitor unverified = competitor(6L);
        unverified.setIsVerified(false);
        Competitor unrecorded = competitor(7L);
        unrecorded.setIsVerified(null);
        ShooterLogOverall existingOverall = overall(50L, shooterLog, unverified, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(
                competitorResult(100L, match, verified, "100", Division.OPEN),
                competitorResult(101L, match, unverified, "90", Division.OPEN),
                competitorResult(102L, match, unrecorded, "80", Division.OPEN)), List.of(existingOverall));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ArgumentCaptor<List<ShooterLogOverall>> savedCaptor = listCaptor();
        ArgumentCaptor<List<ShooterLogOverall>> deletedCaptor = listCaptor();
        verify(transactionService).replaceShooterLogOverallResults(savedCaptor.capture(), deletedCaptor.capture());
        assertEquals(3, savedCaptor.getValue().size());
        assertEquals(1, overallOf(savedCaptor.getValue(), verified).getRankInLog());
        assertEquals(2, overallOf(savedCaptor.getValue(), unverified).getRankInLog());
        assertEquals(3, overallOf(savedCaptor.getValue(), unrecorded).getRankInLog());
        assertTrue(deletedCaptor.getValue().isEmpty());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasMoreMatchesThanCount_thenAveragesOnlyTheBestOnes()
            throws NonFatalException {
        // Arrange: one more match than counts, with the second match the worst, on 10, and the others on 100 less
        // their position
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        int droppedIndex = 1;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        BigDecimal sumOfBest = BigDecimal.ZERO;
        for (int index = 0; index <= best; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String percentage = (index == droppedIndex) ? "10" : String.valueOf(100 - index);
            if (index != droppedIndex) {
                sumOfBest = sumOfBest.add(new BigDecimal(percentage));
            }
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        ShooterLog shooterLog = shooterLog(1L, matches.toArray(new IpscMatch[0]));
        stubLog(shooterLog, results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // The worst percentage is dropped and the rest averaged
        assertEquals(sumOfBest.divide(BigDecimal.valueOf(best), IpscConstants.PERCENTAGE_SCALE, RoundingMode.DOWN),
                savedOverallResults().getFirst().getPercentageInLog());
        // The overall records the matches it was calculated from, best first, without the dropped one
        List<IpscMatch> expectedMatches = new ArrayList<>(matches);
        expectedMatches.remove(droppedIndex);
        assertEquals(expectedMatches, savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenPercentagesAreEqual_thenRecordsTheMostRecentMatchesFirst()
            throws NonFatalException {
        // Arrange: one more match than counts, all on the same percentage
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index <= best; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, "80", Division.OPEN));
        }
        ShooterLog shooterLog = shooterLog(1L, matches.toArray(new IpscMatch[0]));
        stubLog(shooterLog, results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // The oldest match is the one dropped, and the rest are recorded most recent first
        List<IpscMatch> expectedMatches = new ArrayList<>(matches.subList(1, matches.size()));
        java.util.Collections.reverse(expectedMatches);
        assertEquals(expectedMatches, savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasExactlyTheCountOfMatches_thenAveragesAllOfThem()
            throws NonFatalException {
        // Arrange
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, "70", Division.OPEN));
        }
        stubLog(shooterLog(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // Nothing is dropped, so every match is recorded, the most recent first as the percentages are equal
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("70.00"), saved.getPercentageInLog());
        List<IpscMatch> expectedMatches = new ArrayList<>(matches);
        Collections.reverse(expectedMatches);
        assertEquals(expectedMatches, saved.getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenLogHasABestMatchesCount_thenAveragesOnlyThatManyOfTheBestMatches()
            throws NonFatalException {
        // Arrange: three matches on 90, 80 and 10, with the log counting its best two
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        String[] percentages = {"90", "80", "10"};
        for (int index = 0; index < percentages.length; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, percentages[index], Division.OPEN));
        }
        ShooterLog shooterLog = shooterLog(1L, matches.toArray(new IpscMatch[0]));
        shooterLog.setBestMatchesCount(2);
        stubLog(shooterLog, results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("85.00"), saved.getPercentageInLog());
        assertEquals(List.of(matches.get(0), matches.get(1)), saved.getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasSeveralMoreMatchesThanCount_thenDropsEveryWorstOne()
            throws NonFatalException {
        // Arrange: three more matches than count, the worst three scattered through the log, on 10, 20 and 30, and the
        // others on 90
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        List<Integer> droppedIndexes = List.of(0, 2, 4);
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best + droppedIndexes.size(); index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            int droppedPosition = droppedIndexes.indexOf(index);
            String percentage = (droppedPosition >= 0) ? String.valueOf(10 * (droppedPosition + 1)) : "90";
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLog(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("90.00"), saved.getPercentageInLog());
        assertEquals(best, saved.getMatches().size());
        List<IpscMatch> expectedMatches = new ArrayList<>();
        for (int index = matches.size() - 1; index >= 0; index--) {
            if (!droppedIndexes.contains(index)) {
                expectedMatches.add(matches.get(index));
            }
        }
        assertEquals(expectedMatches, saved.getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenSeveralCompetitorsHaveMoreMatchesThanCount_thenEachDropsItsOwnWorstOnes()
            throws NonFatalException {
        // Arrange: two more matches than count; the first competitor is worst in the first two matches, on 10 and 20,
        // and otherwise on 90, and the second is worst in the last two, on 10 and 20, and otherwise on 80
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        int count = best + 2;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor early = competitor(5L);
        Competitor late = competitor(6L);
        for (int index = 0; index < count; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String earlyPercentage = (index < 2) ? String.valueOf(10 * (index + 1)) : "90";
            String latePercentage = (index >= count - 2) ? String.valueOf(10 * (count - index)) : "80";
            results.add(competitorResult(100L + index, match, early, earlyPercentage, Division.OPEN));
            results.add(competitorResult(200L + index, match, late, latePercentage, Division.OPEN));
        }
        stubLog(shooterLog(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        List<ShooterLogOverall> saved = savedOverallResults();
        ShooterLogOverall earlyOverall = overallOf(saved, early);
        ShooterLogOverall lateOverall = overallOf(saved, late);
        assertEquals(new BigDecimal("90.00"), earlyOverall.getPercentageInLog());
        assertEquals(new BigDecimal("80.00"), lateOverall.getPercentageInLog());
        assertEquals(1, earlyOverall.getRankInLog());
        assertEquals(2, lateOverall.getRankInLog());
        // Each records the matches it kept, the most recent first as its kept percentages are equal
        List<IpscMatch> earlyExpected = new ArrayList<>(matches.subList(2, count));
        Collections.reverse(earlyExpected);
        assertEquals(earlyExpected, earlyOverall.getMatches());
        List<IpscMatch> lateExpected = new ArrayList<>(matches.subList(0, count - 2));
        Collections.reverse(lateExpected);
        assertEquals(lateExpected, lateOverall.getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenPercentagesAreEqualAcrossTheCutOff_thenKeepsTheMostRecentOfThem()
            throws NonFatalException {
        // Arrange: all but one of the counted places go to matches on 100, and three matches share the last place on 50
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        int count = best + 2;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < count; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String percentage = (index < best - 1) ? "100" : "50";
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLog(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // The tied matches on 50 compete for one place, which goes to the most recent of them
        List<IpscMatch> recorded = savedOverallResults().getFirst().getMatches();
        assertEquals(best, recorded.size());
        assertEquals(matches.get(count - 1), recorded.getLast());
        assertTrue(recorded.containsAll(matches.subList(0, best - 1)));
        assertFalse(recorded.contains(matches.get(best - 1)));
        assertFalse(recorded.contains(matches.get(best)));
    }

    @Test
    void testCalculateShooterLogOverall_whenMatchesWithoutAPercentageExceedTheCount_thenTheyTakeNoPlace()
            throws NonFatalException {
        // Arrange: as many matches on 80 as count, and two more with no percentage
        int best = IpscConstants.SHOOTER_LOG_BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<MatchCompetitor> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best + 2; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String percentage = (index < best) ? "80" : null;
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLog(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // The matches without a percentage are ignored rather than counted, so every match with one is kept
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("80.00"), saved.getPercentageInLog());
        assertEquals(best, saved.getMatches().size());
        assertTrue(saved.getMatches().containsAll(matches.subList(0, best)));
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasFewerMatchesThanCount_thenRecordsAllOfThemBestFirst()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLog shooterLog = shooterLog(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, first, competitor, "80", Division.OPEN),
                competitorResult(101L, second, competitor, "100", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        assertEquals(List.of(second, first), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenAResultHasNoPercentage_thenItsMatchIsNotRecorded()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLog shooterLog = shooterLog(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, first, competitor, "90", Division.OPEN),
                competitorResult(101L, second, competitor, null, Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertEquals(List.of(first), saved.getMatches());
        assertEquals(new BigDecimal("90.00"), saved.getPercentageInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenNoResultHasAPercentage_thenNoMatchesAreRecorded()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(competitorResult(100L, match, competitor, null, Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertTrue(saved.getMatches().isEmpty());
        assertNull(saved.getPercentageInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenTwoResultsAreFromTheSameMatch_thenTheMatchIsRecordedOnce()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, match, competitor, "90", Division.OPEN),
                competitorResult(101L, match, competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        assertEquals(List.of(match), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenTheMatchesClubIsNotLoaded_thenRecordsTheMatchesWithoutLoadingIt()
            throws NonFatalException {
        // Arrange
        // Outside a session a match's club is an unloaded proxy, and IpscMatch's generated equals and hashCode read it
        IpscMatch first = match(10L, 1);
        first.setClub(unloadedClub());
        IpscMatch second = match(11L, 2);
        second.setClub(unloadedClub());
        ShooterLog shooterLog = shooterLog(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, first, competitor, "90", Division.OPEN),
                competitorResult(101L, first, competitor, "85", Division.OPEN),
                competitorResult(102L, second, competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        List<Long> matchIds = savedOverallResults().getFirst().getMatches().stream().map(IpscMatch::getId).toList();
        assertEquals(List.of(10L, 11L), matchIds);
    }

    @Test
    void testCalculateShooterLogOverall_whenAnExistingOverallHasDifferentMatches_thenReplacesThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(match(99L, 2))));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertSame(existing, saved);
        assertEquals(List.of(match), saved.getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenAnOverallHasNoRecordedMatches_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(null);
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        assertEquals(List.of(match), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateShooterLogOverall_whenAnOverallWasCalculatedFromOtherMatches_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(match(99L, 2))));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenAnOverallRecordsTheSameMatchesInAnotherOrder_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLog shooterLog = shooterLog(1L, first, second);
        Competitor competitor = competitor(5L);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(second, first)));
        stubLog(shooterLog, List.of(
                competitorResult(100L, first, competitor, "100", Division.OPEN),
                competitorResult(101L, second, competitor, "80", Division.OPEN)), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        // The best-first order is first, second; the recorded order is not part of the comparison
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorsAreInTheSameGroup_thenRanksThemByPercentageWithTiesShared()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor first = competitor(5L);
        Competitor second = competitor(6L);
        Competitor third = competitor(7L);
        Competitor fourth = competitor(8L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, match, first, "90", Division.OPEN),
                competitorResult(101L, match, second, "90", Division.OPEN),
                competitorResult(102L, match, third, "80", Division.OPEN),
                competitorResult(103L, match, fourth, "100", Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        List<ShooterLogOverall> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, fourth).getRankInLog());
        assertEquals(2, overallOf(saved, first).getRankInLog());
        assertEquals(2, overallOf(saved, second).getRankInLog());
        assertEquals(4, overallOf(saved, third).getRankInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorsAreInDifferentDivisions_thenRanksEachDivisionSeparately()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor open = competitor(5L);
        Competitor production = competitor(6L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, match, open, "60", Division.OPEN),
                competitorResult(101L, match, production, "100", Division.PRODUCTION)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        List<ShooterLogOverall> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, open).getRankInLog());
        assertEquals(1, overallOf(saved, production).getRankInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorsAreInDifferentCategories_thenRanksThemTogetherByDivision()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor junior = competitor(5L);
        Competitor none = competitor(6L);
        MatchCompetitor juniorResult = competitorResult(100L, match, junior, "60", Division.OPEN);
        juniorResult.setCompetitorCategory(CompetitorCategory.JUNIOR);
        MatchCompetitor noneResult = competitorResult(101L, match, none, "100", Division.OPEN);
        stubLog(shooterLog, List.of(juniorResult, noneResult), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        List<ShooterLogOverall> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, none).getRankInLog());
        assertEquals(2, overallOf(saved, junior).getRankInLog());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorChangedDivision_thenUsesTheMostRecentMatchsDivision()
            throws NonFatalException {
        // Arrange
        IpscMatch earlier = match(10L, 1);
        IpscMatch later = match(11L, 2);
        ShooterLog shooterLog = shooterLog(1L, earlier, later);
        Competitor competitor = competitor(5L);
        stubLog(shooterLog, List.of(
                competitorResult(100L, earlier, competitor, "70", Division.OPEN),
                competitorResult(101L, later, competitor, "90", Division.PRODUCTION)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        assertEquals(Division.PRODUCTION, savedOverallResults().getFirst().getDivision());
    }

    @Test
    void testCalculateShooterLogOverall_whenCompetitorHasNoPercentage_thenLeavesRankAndPercentageNull()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        stubLog(shooterLog, List.of(competitorResult(100L, match, competitor(5L), null, Division.OPEN)), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ShooterLogOverall saved = savedOverallResults().getFirst();
        assertNull(saved.getRankInLog());
        assertNull(saved.getPercentageInLog());
        assertNotNull(saved.getDateCalculated());
    }

    @Test
    void testCalculateShooterLogOverall_whenOverallResultsExist_thenUpdatesThemAndDeletesThoseWithoutResults()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor kept = competitor(5L);
        ShooterLogOverall existing = overall(50L, shooterLog, kept, LocalDateTime.of(2020, 1, 1, 0, 0));
        ShooterLogOverall stale = overall(51L, shooterLog, competitor(6L), LocalDateTime.of(2020, 1, 1, 0, 0));
        stubLog(shooterLog, List.of(competitorResult(100L, match, kept, "80", Division.OPEN)),
                List.of(existing, stale));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        ArgumentCaptor<List<ShooterLogOverall>> toSave = listCaptor();
        ArgumentCaptor<List<ShooterLogOverall>> toDelete = listCaptor();
        verify(transactionService).replaceShooterLogOverallResults(toSave.capture(), toDelete.capture());
        assertEquals(1, toSave.getValue().size());
        assertSame(existing, toSave.getValue().getFirst());
        assertEquals(List.of(stale), toDelete.getValue());
    }

    @Test
    void testCalculateShooterLogOverall_whenOverallResultsAreUpToDate_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenAMatchCompetitorWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenAnOverallWasNeverCalculated_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, null);
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenAMatchCompetitorWasUpdatedWithinTheThreshold_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 9, 2));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenOverallsWereCalculatedAtDifferentTimes_thenComparesAgainstTheOldest()
            throws NonFatalException {
        // Arrange: the overalls are visited in competitor ID order, so the oldest one is neither first nor last
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor first = competitor(5L);
        Competitor second = competitor(6L);
        Competitor third = competitor(7L);
        List<MatchCompetitor> results = List.of(
                competitorResult(100L, match, first, "80", Division.OPEN),
                competitorResult(101L, match, second, "70", Division.OPEN),
                competitorResult(102L, match, third, "60", Division.OPEN));
        List<ShooterLogOverall> existing = List.of(
                overall(50L, shooterLog, first, LocalDateTime.of(2026, 10, 1, 9, 0)),
                overall(51L, shooterLog, second, LocalDateTime.of(2026, 10, 1, 10, 0)),
                overall(52L, shooterLog, third, LocalDateTime.of(2026, 10, 1, 8, 0)));
        stubLog(shooterLog, results, existing);

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenShooterLogWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        shooterLog.setDateUpdated(LocalDateTime.of(2026, 10, 1, 9, 30));
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenShooterLogWasUpdatedBeforeTheOverall_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLog shooterLog = shooterLog(1L, match);
        shooterLog.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 30));
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenMatchIsAfterTheLogsEndDate_thenThrowsValidationException() {
        // Arrange
        IpscMatch inside = match(10L, 1);
        IpscMatch outside = match(11L, 2);
        outside.setScheduledDate(LocalDateTime.of(2026, 10, 5, 0, 0));
        ShooterLog shooterLog = shooterLog(1L, inside, outside);
        when(shooterLogRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLog));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogOverallService.calculateShooterLogOverall(1L));
        verifyNoInteractions(matchCompetitorRepository, shooterLogOverallRepository,
                transactionService);
    }

    @Test
    void testCalculateShooterLogOverall_whenMatchesAreOnTheLogsFirstAndLastDay_thenIncludesThem()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch last = match(11L, 30);
        ShooterLog shooterLog = shooterLog(1L, first, last);
        stubLog(shooterLog, List.of(), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(matchCompetitorRepository).findAllByMatchIdInWithCompetitorAndMatch(List.of(10L, 11L));
    }

    @Test
    void testCalculateShooterLogOverall_whenMatchIsBeforeTheLogsStartDate_thenThrowsValidationException() {
        // Arrange
        IpscMatch before = match(10L, 1);
        before.setScheduledDate(LocalDateTime.of(2026, 8, 31, 0, 0));
        ShooterLog shooterLog = shooterLog(1L, before);
        when(shooterLogRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLog));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogOverallService.calculateShooterLogOverall(1L));
        verifyNoInteractions(matchCompetitorRepository, transactionService);
    }

    @Test
    void testCalculateShooterLogOverall_whenLogHasNoEndDate_thenIncludesEveryMatch() throws NonFatalException {
        // Arrange
        IpscMatch outside = match(10L, 1);
        outside.setScheduledDate(LocalDateTime.of(2027, 1, 5, 0, 0));
        ShooterLog shooterLog = shooterLog(1L, outside);
        shooterLog.setEndDate(null);
        stubLog(shooterLog, List.of(), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
    }

    @Test
    void testCalculateShooterLogOverall_whenLogHasNoStartDate_thenIncludesEveryMatch() throws NonFatalException {
        // Arrange
        IpscMatch outside = match(10L, 1);
        outside.setScheduledDate(LocalDateTime.of(2027, 1, 5, 0, 0));
        ShooterLog shooterLog = shooterLog(1L, outside);
        shooterLog.setStartDate(null);
        stubLog(shooterLog, List.of(), List.of());

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
    }

    @Test
    void testCalculateShooterLogOverall_whenAMatchWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenAMatchWasUpdatedBeforeTheOverall_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 30));
        ShooterLog shooterLog = shooterLog(1L, match);
        Competitor competitor = competitor(5L);
        MatchCompetitor result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        ShooterLogOverall existing = overall(50L, shooterLog, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLog, List.of(result), List.of(existing));

        // Act
        ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        verify(transactionService, never()).replaceShooterLogOverallResults(any(), any());
    }

    @Test
    void testCalculateShooterLogOverall_whenLogHasNoMatches_thenSavesNothingAndDeletesNothing()
            throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = shooterLog(1L);
        when(shooterLogRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLog));
        when(shooterLogOverallRepository.findAllByShooterLogIdWithDetails(1L)).thenReturn(List.of());

        // Act
        ShooterLogOverallResponseHolder holder = ipscShooterLogOverallService.calculateShooterLogOverall(1L);

        // Assert
        assertTrue(holder.getShooterLogOverallResults().isEmpty());
        verifyNoInteractions(matchCompetitorRepository, transactionService);
    }

    @Test
    void testCalculateShooterLogOverall_whenShooterLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscShooterLogOverallService.calculateShooterLogOverall(99L));
        verifyNoInteractions(matchCompetitorRepository, transactionService);
    }

    // getAllShooterLogOverallResults()
    @Test
    void testGetAllShooterLogOverallResults_whenNoShooterLogs_thenReturnsEmptyList() {
        // Arrange
        when(shooterLogOverallRepository.findAllWithDetails()).thenReturn(List.of());
        when(shooterLogRepository.findAllWithMatches()).thenReturn(List.of());

        // Act
        List<ShooterLogOverallResponseHolder> result = ipscShooterLogOverallService.getAllShooterLogOverallResults();

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetAllShooterLogOverallResults_whenSeveralLogs_thenGroupsOverallResultsByLogIncludingLogsWithNone() {
        // Arrange
        ShooterLog withOverallResults = shooterLog(1L, match(10L, 1));
        ShooterLog withoutOverallResults = shooterLog(2L);
        ShooterLogOverall overall = overall(50L, withOverallResults, competitor(5L),
                LocalDateTime.of(2026, 10, 1, 9, 0));
        when(shooterLogOverallRepository.findAllWithDetails()).thenReturn(List.of(overall));
        when(shooterLogRepository.findAllWithMatches()).thenReturn(List.of(withOverallResults, withoutOverallResults));

        // Act
        List<ShooterLogOverallResponseHolder> result = ipscShooterLogOverallService.getAllShooterLogOverallResults();

        // Assert
        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getShooterLog().getShooterLogId());
        assertEquals(List.of(10L), result.get(0).getShooterLog().getMatchIds());
        assertEquals(1, result.get(0).getShooterLogOverallResults().size());
        assertEquals(List.of(10L), result.get(0).getShooterLogOverallResults().getFirst().getMatchIds());
        assertEquals(2L, result.get(1).getShooterLog().getShooterLogId());
        assertTrue(result.get(1).getShooterLogOverallResults().isEmpty());
    }

    // getShooterLogOverallResults()
    @Test
    void testGetShooterLogOverallResults_whenShooterLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogOverallService.getShooterLogOverallResults(99L));
        verifyNoInteractions(shooterLogOverallRepository);
    }

    @Test
    void testGetShooterLogOverallResults_whenLogHasOverallResults_thenMapsEachToAResponse() throws NonFatalException {
        // Arrange
        ShooterLog shooterLog = shooterLog(1L, match(10L, 1));
        ShooterLogOverall overall = overall(50L, shooterLog, competitor(5L), LocalDateTime.of(2026, 10, 1, 9, 0));
        overall.setRankInLog(3);
        overall.setPercentageInLog(new BigDecimal("87.5"));
        when(shooterLogRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLog));
        when(shooterLogOverallRepository.findAllByShooterLogIdWithDetails(1L)).thenReturn(List.of(overall));

        // Act
        ShooterLogOverallResponseHolder holder = ipscShooterLogOverallService.getShooterLogOverallResults(1L);

        // Assert
        assertEquals(1L, holder.getShooterLog().getShooterLogId());
        ShooterLogOverallResponse response = holder.getShooterLogOverallResults().getFirst();
        assertEquals(50L, response.getShooterLogOverallId());
        assertEquals(5L, response.getCompetitorId());
        assertEquals(List.of("Jane Doe", "JD Doe"), response.getCompetitorNames());
        assertEquals(3, response.getRankInLog());
        assertEquals("87.50", response.getPercentageInLog());
        assertEquals(List.of(10L), response.getMatchIds());
    }

    // Helpers
    private void stubLog(ShooterLog shooterLog, List<MatchCompetitor> results, List<ShooterLogOverall> existing)
            throws NonFatalException {
        when(shooterLogRepository.findByIdWithMatches(shooterLog.getId())).thenReturn(Optional.of(shooterLog));
        when(matchCompetitorRepository.findAllByMatchIdInWithCompetitorAndMatch(any())).thenReturn(results);
        when(shooterLogOverallRepository.findAllByShooterLogIdWithDetails(shooterLog.getId())).thenReturn(existing);
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<List<ShooterLogOverall>> listCaptor() {
        return ArgumentCaptor.forClass(List.class);
    }

    private List<ShooterLogOverall> savedOverallResults() {
        ArgumentCaptor<List<ShooterLogOverall>> captor = listCaptor();
        verify(transactionService).replaceShooterLogOverallResults(captor.capture(), any());
        return new ArrayList<>(captor.getValue());
    }

    private ShooterLogOverall overallOf(List<ShooterLogOverall> overallResults, Competitor competitor) {
        return overallResults.stream()
                .filter(overall -> overall.getCompetitor() == competitor)
                .findFirst()
                .orElseThrow();
    }

    private ShooterLog shooterLog(Long id, IpscMatch... matches) {
        ShooterLog shooterLog = new ShooterLog();
        shooterLog.setId(id);
        shooterLog.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLog.setEndDate(LocalDate.of(2026, 9, 30));
        shooterLog.setMatches(List.of(matches));
        return shooterLog;
    }

    /** A club that fails the way an unloaded Hibernate proxy does when it is read outside a session. */
    private Club unloadedClub() {
        return new Club() {
            @Override
            public int hashCode() {
                throw new LazyInitializationException("Could not initialize proxy - no session");
            }

            @Override
            public boolean equals(Object other) {
                throw new LazyInitializationException("Could not initialize proxy - no session");
            }
        };
    }

    private IpscMatch match(Long id, int day) {
        IpscMatch match = new IpscMatch();
        match.setId(id);
        match.setName("Match " + id);
        match.setScheduledDate(LocalDateTime.of(2026, 9, day, 0, 0));
        return match;
    }

    private Competitor competitor(Long id) {
        Competitor competitor = new Competitor();
        competitor.setId(id);
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor.setIsVerified(true);
        competitor.setNickName("JD");
        return competitor;
    }

    private MatchCompetitor competitorResult(Long id, IpscMatch match, Competitor competitor, String percentage,
                                          Division division) {
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setId(id);
        matchCompetitor.setMatch(match);
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.NONE);
        matchCompetitor.setDivision(division);
        matchCompetitor.setPoints(new BigDecimal("100"));
        matchCompetitor.setPercentage(percentage == null ? null : new BigDecimal(percentage));
        matchCompetitor.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        return matchCompetitor;
    }

    private ShooterLogOverall overall(Long id, ShooterLog shooterLog, Competitor competitor,
                                      LocalDateTime dateCalculated) {
        ShooterLogOverall overall = new ShooterLogOverall();
        overall.setId(id);
        overall.setShooterLog(shooterLog);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        // Calculated from all of the log's matches, which holds while a log has no more than the best matches
        overall.setMatches(new ArrayList<>(shooterLog.getMatches()));
        overall.setDateCalculated(dateCalculated);
        return overall;
    }
}
