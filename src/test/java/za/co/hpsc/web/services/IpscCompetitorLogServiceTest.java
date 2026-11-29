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
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponse;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.services.impl.IpscCompetitorLogServiceImpl;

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
class IpscCompetitorLogServiceTest {
    /** The best matches count the test periods are given, unless a test says otherwise. */
    private static final int BEST_MATCHES = 6;

    @Mock
    private ShooterLogPeriodRepository shooterLogPeriodRepository;

    @Mock
    private CompetitorLogRepository competitorLogRepository;

    @Mock
    private CompetitorResultRepository competitorResultRepository;

    @Mock
    private IpscCompetitorResultService ipscCompetitorResultService;

    @Mock
    private TransactionService transactionService;

    @Mock
    private StartupRecalculationStatus startupRecalculationStatus;

    @InjectMocks
    private IpscCompetitorLogServiceImpl ipscCompetitorLogService;

    // calculateCompetitorLog() while the startup recalculation runs
    @Test
    void testCalculateCompetitorLog_whenTheStartupRecalculationIsRunning_thenThrowsAndTouchesNothing() {
        // Arrange
        doThrow(new RecalculationInProgressException("busy")).when(startupRecalculationStatus).ensureNotRunning();

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(1L));
        verifyNoInteractions(shooterLogPeriodRepository, competitorLogRepository, competitorResultRepository, transactionService);
    }

    // getCompetitorLogResults() and getAllCompetitorLogResults() while the startup recalculation runs
    @Test
    void testGetCompetitorLogResults_whenTheStartupRecalculationIsRunning_thenThrowsAndTouchesNothing() {
        // Arrange
        doThrow(new RecalculationInProgressException("busy")).when(startupRecalculationStatus).ensureNotRunning();

        // Act & Assert
        assertThrows(RecalculationInProgressException.class, () -> ipscCompetitorLogService.getCompetitorLogResults(1L));
        assertThrows(RecalculationInProgressException.class, () -> ipscCompetitorLogService.getAllCompetitorLogResults());
        verifyNoInteractions(shooterLogPeriodRepository, competitorLogRepository);
    }

    // calculateCompetitorLog()
    @Test
    void testCalculateCompetitorLog_whenCompetitorHasFewerMatchesThanCount_thenAveragesAllOfThem()
            throws NonFatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L, 1), match(11L, 2));
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, shooterLogPeriod.getMatches().get(0), competitor, "100", Division.OPEN),
                competitorResult(101L, shooterLogPeriod.getMatches().get(1), competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        CompetitorLog saved = savedOverallResults().getFirst();
        assertSame(shooterLogPeriod, saved.getShooterLogPeriod());
        assertSame(competitor, saved.getCompetitor());
        assertEquals(new BigDecimal("90.00"), saved.getPercentageInLog());
        assertEquals(1, saved.getRankInLog());
        assertNotNull(saved.getDateCalculated());
    }

    @Test
    void testCalculateCompetitorLog_whenTheAverageNeedsRounding_thenCutsItOffInsteadOfRoundingUp()
            throws NonFatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L, 1), match(11L, 2), match(12L, 3));
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, shooterLogPeriod.getMatches().get(0), competitor, "100", Division.OPEN),
                competitorResult(101L, shooterLogPeriod.getMatches().get(1), competitor, "100", Division.OPEN),
                competitorResult(102L, shooterLogPeriod.getMatches().get(2), competitor, "99.99", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        // 299.99 / 3 is 99.9966..., which rounds half up to 100.00 but is cut off at 99.99
        assertEquals(new BigDecimal("99.99"), savedOverallResults().getFirst().getPercentageInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenTheLogsMatchesWereNotLoaded_thenCalculatesNothing()
            throws NonFatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        shooterLogPeriod.setMatches(null);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(1L)).thenReturn(List.of());

        // Act
        CompetitorLogResponseHolder holder =
                assertDoesNotThrow(() -> ipscCompetitorLogService.calculateCompetitorLog(1L));

        // Assert
        assertTrue(holder.getCompetitorLogResults().isEmpty());
        verifyNoInteractions(competitorResultRepository);
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorsAreNotVerified_thenStillIncludesAndRanksThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor verified = competitor(5L);
        Competitor unverified = competitor(6L);
        unverified.setIsVerified(false);
        Competitor unrecorded = competitor(7L);
        unrecorded.setIsVerified(null);
        CompetitorLog existingOverall = overall(50L, shooterLogPeriod, unverified, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, match, verified, "100", Division.OPEN),
                competitorResult(101L, match, unverified, "90", Division.OPEN),
                competitorResult(102L, match, unrecorded, "80", Division.OPEN)), List.of(existingOverall));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        ArgumentCaptor<List<CompetitorLog>> savedCaptor = listCaptor();
        ArgumentCaptor<List<CompetitorLog>> deletedCaptor = listCaptor();
        verify(transactionService).replaceCompetitorLogResults(savedCaptor.capture(), deletedCaptor.capture());
        assertEquals(3, savedCaptor.getValue().size());
        assertEquals(1, overallOf(savedCaptor.getValue(), verified).getRankInLog());
        assertEquals(2, overallOf(savedCaptor.getValue(), unverified).getRankInLog());
        assertEquals(3, overallOf(savedCaptor.getValue(), unrecorded).getRankInLog());
        assertTrue(deletedCaptor.getValue().isEmpty());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasMoreMatchesThanCount_thenAveragesOnlyTheBestOnes()
            throws NonFatalException {
        // Arrange: one more match than counts, with the second match the worst, on 10, and the others on 100 less
        // their position
        int best = BEST_MATCHES;
        int droppedIndex = 1;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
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
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, matches.toArray(new IpscMatch[0]));
        stubLog(shooterLogPeriod, results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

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
    void testCalculateCompetitorLog_whenPercentagesAreEqual_thenRecordsTheMostRecentMatchesFirst()
            throws NonFatalException {
        // Arrange: one more match than counts, all on the same percentage
        int best = BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index <= best; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, "80", Division.OPEN));
        }
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, matches.toArray(new IpscMatch[0]));
        stubLog(shooterLogPeriod, results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        // The oldest match is the one dropped, and the rest are recorded most recent first
        List<IpscMatch> expectedMatches = new ArrayList<>(matches.subList(1, matches.size()));
        java.util.Collections.reverse(expectedMatches);
        assertEquals(expectedMatches, savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasExactlyTheCountOfMatches_thenAveragesAllOfThem()
            throws NonFatalException {
        // Arrange
        int best = BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, "70", Division.OPEN));
        }
        stubLog(shooterLogPeriod(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        // Nothing is dropped, so every match is recorded, the most recent first as the percentages are equal
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("70.00"), saved.getPercentageInLog());
        List<IpscMatch> expectedMatches = new ArrayList<>(matches);
        Collections.reverse(expectedMatches);
        assertEquals(expectedMatches, saved.getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasABestMatchesCount_thenAveragesOnlyThatManyOfTheBestMatches()
            throws NonFatalException {
        // Arrange: three matches on 90, 80 and 10, with the log counting its best two
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        String[] percentages = {"90", "80", "10"};
        for (int index = 0; index < percentages.length; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, percentages[index], Division.OPEN));
        }
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, matches.toArray(new IpscMatch[0]));
        shooterLogPeriod.setBestMatchesCount(2);
        stubLog(shooterLogPeriod, results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("85.00"), saved.getPercentageInLog());
        assertEquals(List.of(matches.get(0), matches.get(1)), saved.getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasNoBestMatchesCount_thenAveragesAllOfTheLogsMatches()
            throws NonFatalException {
        // Arrange: eight matches, more than the usual six, on 10 and 90, with no count set on the log
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < 8; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            results.add(competitorResult(100L + index, match, competitor, (index < 2) ? "10" : "90", Division.OPEN));
        }
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, matches.toArray(new IpscMatch[0]));
        shooterLogPeriod.setBestMatchesCount(null);
        stubLog(shooterLogPeriod, results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert: nothing is dropped, so the 10s count as well
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("70.00"), saved.getPercentageInLog());
        assertEquals(8, saved.getMatches().size());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasNoPointsInAnyMatchOfADivision_thenSavesNoRowForIt()
            throws NonFatalException {
        // Arrange: one competitor scored, and two did not, one with zero points and one with none
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor scorer = competitor(5L);
        Competitor zero = competitor(6L);
        Competitor none = competitor(7L);
        CompetitorResult zeroResult = competitorResult(101L, match, zero, "0", Division.OPEN);
        zeroResult.setPercentageInLog(null);
        CompetitorResult noneResult = competitorResult(102L, match, none, null, Division.OPEN);
        noneResult.setPercentageInLog(null);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, match, scorer, "80", Division.OPEN), zeroResult,
                noneResult), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(1, saved.size());
        assertEquals(scorer, saved.getFirst().getCompetitor());
        assertEquals(1, saved.getFirst().getRankInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasNoPointsInOneMatchOfADivision_thenThatMatchCountsAsZero()
            throws NonFatalException {
        // Arrange: no best matches count, so every match counts, one of them without points
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        shooterLogPeriod.setBestMatchesCount(null);
        Competitor competitor = competitor(5L);
        CompetitorResult missed = competitorResult(101L, second, competitor, null, Division.OPEN);
        missed.setPercentageInLog(null);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, first, competitor, "80", Division.OPEN), missed),
                List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert: the competitor scored in the division, so has a row, and the match without points counts as zero
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("40.00"), saved.getPercentageInLog());
        assertEquals(1, saved.getRankInLog());
        assertEquals(2, saved.getMatches().size());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorOnlyScoredInOneOfTwoDivisions_thenSavesOnlyThatDivisionsRow()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        Competitor competitor = competitor(5L);
        CompetitorResult unscored = competitorResult(101L, second, competitor, null, Division.PRODUCTION);
        unscored.setPercentageInLog(null);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, first, competitor, "80", Division.OPEN), unscored),
                List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(1, saved.size());
        assertEquals(Division.OPEN, saved.getFirst().getDivision());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasSeveralMoreMatchesThanCount_thenDropsEveryWorstOne()
            throws NonFatalException {
        // Arrange: three more matches than count, the worst three scattered through the log, on 10, 20 and 30, and the
        // others on 90
        int best = BEST_MATCHES;
        List<Integer> droppedIndexes = List.of(0, 2, 4);
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best + droppedIndexes.size(); index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            int droppedPosition = droppedIndexes.indexOf(index);
            String percentage = (droppedPosition >= 0) ? String.valueOf(10 * (droppedPosition + 1)) : "90";
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLogPeriod(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        CompetitorLog saved = savedOverallResults().getFirst();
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
    void testCalculateCompetitorLog_whenSeveralCompetitorsHaveMoreMatchesThanCount_thenEachDropsItsOwnWorstOnes()
            throws NonFatalException {
        // Arrange: two more matches than count; the first competitor is worst in the first two matches, on 10 and 20,
        // and otherwise on 90, and the second is worst in the last two, on 10 and 20, and otherwise on 80
        int best = BEST_MATCHES;
        int count = best + 2;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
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
        stubLog(shooterLogPeriod(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        CompetitorLog earlyOverall = overallOf(saved, early);
        CompetitorLog lateOverall = overallOf(saved, late);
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
    void testCalculateCompetitorLog_whenPercentagesAreEqualAcrossTheCutOff_thenKeepsTheMostRecentOfThem()
            throws NonFatalException {
        // Arrange: all but one of the counted places go to matches on 100, and three matches share the last place on 50
        int best = BEST_MATCHES;
        int count = best + 2;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < count; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String percentage = (index < best - 1) ? "100" : "50";
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLogPeriod(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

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
    void testCalculateCompetitorLog_whenMatchesWithoutAPercentageExceedTheCount_thenTheyTakeNoPlace()
            throws NonFatalException {
        // Arrange: as many matches on 80 as count, and two more with no percentage
        int best = BEST_MATCHES;
        List<IpscMatch> matches = new ArrayList<>();
        List<CompetitorResult> results = new ArrayList<>();
        Competitor competitor = competitor(5L);
        for (int index = 0; index < best + 2; index++) {
            IpscMatch match = match(10L + index, index + 1);
            matches.add(match);
            String percentage = (index < best) ? "80" : null;
            results.add(competitorResult(100L + index, match, competitor, percentage, Division.OPEN));
        }
        stubLog(shooterLogPeriod(1L, matches.toArray(new IpscMatch[0])), results, List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        // The matches without a percentage are ignored rather than counted, so every match with one is kept
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(new BigDecimal("80.00"), saved.getPercentageInLog());
        assertEquals(best, saved.getMatches().size());
        assertTrue(saved.getMatches().containsAll(matches.subList(0, best)));
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorHasFewerMatchesThanCount_thenRecordsAllOfThemBestFirst()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, first, competitor, "80", Division.OPEN),
                competitorResult(101L, second, competitor, "100", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        assertEquals(List.of(second, first), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenAResultHasNoPercentage_thenItCountsAsZero()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, first, competitor, "90", Division.OPEN),
                competitorResult(101L, second, competitor, null, Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        CompetitorLog saved = savedOverallResults().getFirst();
        assertEquals(List.of(first, second), saved.getMatches());
        assertEquals(new BigDecimal("45.00"), saved.getPercentageInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenNoResultHasAPercentage_thenSavesNoRow()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, match, competitor, null, Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert: there is nothing to save, and nothing to delete
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenTwoResultsAreFromTheSameMatch_thenTheMatchIsRecordedOnce()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, match, competitor, "90", Division.OPEN),
                competitorResult(101L, match, competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        assertEquals(List.of(match), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenTheMatchesClubIsNotLoaded_thenRecordsTheMatchesWithoutLoadingIt()
            throws NonFatalException {
        // Arrange
        // Outside a session a match's club is an unloaded proxy, and IpscMatch's generated equals and hashCode read it
        IpscMatch first = match(10L, 1);
        first.setClub(unloadedClub());
        IpscMatch second = match(11L, 2);
        second.setClub(unloadedClub());
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, first, competitor, "90", Division.OPEN),
                competitorResult(101L, first, competitor, "85", Division.OPEN),
                competitorResult(102L, second, competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<Long> matchIds = savedOverallResults().getFirst().getMatches().stream().map(IpscMatch::getId).toList();
        assertEquals(List.of(10L, 11L), matchIds);
    }

    @Test
    void testCalculateCompetitorLog_whenAnExistingOverallHasDifferentMatches_thenReplacesThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(match(99L, 2))));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        CompetitorLog saved = savedOverallResults().getFirst();
        assertSame(existing, saved);
        assertEquals(List.of(match), saved.getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenAnOverallHasNoRecordedMatches_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(null);
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        assertEquals(List.of(match), savedOverallResults().getFirst().getMatches());
    }

    @Test
    void testCalculateCompetitorLog_whenAnOverallWasCalculatedFromOtherMatches_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(match(99L, 2))));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenAnOverallRecordsTheSameMatchesInAnotherOrder_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        Competitor competitor = competitor(5L);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        existing.setMatches(new ArrayList<>(List.of(second, first)));
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, first, competitor, "100", Division.OPEN),
                competitorResult(101L, second, competitor, "80", Division.OPEN)), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        // The best-first order is first, second; the recorded order is not part of the comparison
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorsAreInTheSameGroup_thenRanksThemByPercentageWithTiesShared()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor first = competitor(5L);
        Competitor second = competitor(6L);
        Competitor third = competitor(7L);
        Competitor fourth = competitor(8L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, match, first, "90", Division.OPEN),
                competitorResult(101L, match, second, "90", Division.OPEN),
                competitorResult(102L, match, third, "80", Division.OPEN),
                competitorResult(103L, match, fourth, "100", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, fourth).getRankInLog());
        assertEquals(2, overallOf(saved, first).getRankInLog());
        assertEquals(2, overallOf(saved, second).getRankInLog());
        assertEquals(4, overallOf(saved, third).getRankInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorsAreInDifferentDivisions_thenRanksEachDivisionSeparately()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor open = competitor(5L);
        Competitor production = competitor(6L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, match, open, "60", Division.OPEN),
                competitorResult(101L, match, production, "100", Division.PRODUCTION)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, open).getRankInLog());
        assertEquals(1, overallOf(saved, production).getRankInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorsAreInDifferentCategories_thenRanksThemTogetherByDivision()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor junior = competitor(5L);
        Competitor none = competitor(6L);
        CompetitorResult juniorResult = competitorResult(100L, match, junior, "60", Division.OPEN);
        juniorResult.setCompetitorCategory(CompetitorCategory.JUNIOR);
        CompetitorResult noneResult = competitorResult(101L, match, none, "100", Division.OPEN);
        stubLog(shooterLogPeriod, List.of(juniorResult, noneResult), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(1, overallOf(saved, none).getRankInLog());
        assertEquals(2, overallOf(saved, junior).getRankInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorShotTwoDivisions_thenSavesOneRowPerDivisionFromThatDivisionsMatches()
            throws NonFatalException {
        // Arrange
        IpscMatch earlier = match(10L, 1);
        IpscMatch later = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, earlier, later);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(
                competitorResult(100L, earlier, competitor, "70", Division.OPEN),
                competitorResult(101L, later, competitor, "90", Division.PRODUCTION)), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert: each division is calculated from its own match alone, and ranked within the division
        List<CompetitorLog> saved = savedOverallResults();
        assertEquals(2, saved.size());
        CompetitorLog open = saved.stream().filter(log -> log.getDivision() == Division.OPEN).findFirst().orElseThrow();
        CompetitorLog production = saved.stream().filter(log -> log.getDivision() == Division.PRODUCTION)
                .findFirst().orElseThrow();
        assertEquals(new BigDecimal("70.00"), open.getPercentageInLog());
        assertEquals(List.of(earlier), open.getMatches());
        assertEquals(1, open.getRankInLog());
        assertEquals(new BigDecimal("90.00"), production.getPercentageInLog());
        assertEquals(List.of(later), production.getMatches());
        assertEquals(1, production.getRankInLog());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorNoLongerShotADivision_thenDeletesThatDivisionsRow()
            throws NonFatalException {
        // Arrange: the competitor has a row for Open and one for Production, but now only has results in Open
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorLog openRow = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        CompetitorLog productionRow = overall(51L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        productionRow.setDivision(Division.PRODUCTION);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, match, competitor, "70", Division.OPEN)),
                List.of(openRow, productionRow));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        ArgumentCaptor<List<CompetitorLog>> savedCaptor = listCaptor();
        ArgumentCaptor<List<CompetitorLog>> deletedCaptor = listCaptor();
        verify(transactionService).replaceCompetitorLogResults(savedCaptor.capture(), deletedCaptor.capture());
        assertEquals(List.of(openRow), savedCaptor.getValue());
        assertEquals(List.of(productionRow), deletedCaptor.getValue());
    }

    @Test
    void testCalculateCompetitorLog_whenCompetitorsResultsAreCalculated_thenCalculatesEachMatchsResultsFirst()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch second = match(11L, 2);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, second);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, first, competitor(5L), "80", Division.OPEN)),
                List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(ipscCompetitorResultService).calculateMatchCompetitorResult(10L);
        verify(ipscCompetitorResultService).calculateMatchCompetitorResult(11L);
    }

    @Test
    void testCalculateCompetitorLog_whenOverallResultsExist_thenUpdatesThemAndDeletesThoseWithoutResults()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor kept = competitor(5L);
        CompetitorLog existing = overall(50L, shooterLogPeriod, kept, LocalDateTime.of(2020, 1, 1, 0, 0));
        CompetitorLog stale = overall(51L, shooterLogPeriod, competitor(6L), LocalDateTime.of(2020, 1, 1, 0, 0));
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, match, kept, "80", Division.OPEN)),
                List.of(existing, stale));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        ArgumentCaptor<List<CompetitorLog>> toSave = listCaptor();
        ArgumentCaptor<List<CompetitorLog>> toDelete = listCaptor();
        verify(transactionService).replaceCompetitorLogResults(toSave.capture(), toDelete.capture());
        assertEquals(1, toSave.getValue().size());
        assertSame(existing, toSave.getValue().getFirst());
        assertEquals(List.of(stale), toDelete.getValue());
    }

    @Test
    void testCalculateCompetitorLog_whenOverallResultsAreUpToDate_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchCompetitorWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenAnOverallWasNeverCalculated_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, null);
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchCompetitorWasUpdatedWithinTheThreshold_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateUpdated(LocalDateTime.of(2026, 10, 1, 9, 2));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenOverallsWereCalculatedAtDifferentTimes_thenComparesAgainstTheOldest()
            throws NonFatalException {
        // Arrange: the overalls are visited in competitor ID order, so the oldest one is neither first nor last
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor first = competitor(5L);
        Competitor second = competitor(6L);
        Competitor third = competitor(7L);
        List<CompetitorResult> results = List.of(
                competitorResult(100L, match, first, "80", Division.OPEN),
                competitorResult(101L, match, second, "70", Division.OPEN),
                competitorResult(102L, match, third, "60", Division.OPEN));
        List<CompetitorLog> existing = List.of(
                overall(50L, shooterLogPeriod, first, LocalDateTime.of(2026, 10, 1, 9, 0)),
                overall(51L, shooterLogPeriod, second, LocalDateTime.of(2026, 10, 1, 10, 0)),
                overall(52L, shooterLogPeriod, third, LocalDateTime.of(2026, 10, 1, 8, 0)));
        stubLog(shooterLogPeriod, results, existing);

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenShooterLogPeriodWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        shooterLogPeriod.setDateUpdated(LocalDateTime.of(2026, 10, 1, 9, 30));
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenShooterLogPeriodWasUpdatedBeforeTheOverall_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        shooterLogPeriod.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 30));
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenMatchIsAfterTheLogsEndDate_thenDeletesCompetitorLogsAndThrowsValidationException() {
        // Arrange
        IpscMatch inside = match(10L, 1);
        IpscMatch outside = match(11L, 2);
        outside.setScheduledDate(LocalDateTime.of(2026, 10, 5, 0, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, inside, outside);
        CompetitorLog stored = overall(50L, shooterLogPeriod, competitor(5L), LocalDateTime.of(2026, 10, 1, 9, 0));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(1L)).thenReturn(List.of(stored));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(1L));
        verify(transactionService).replaceCompetitorLogResults(List.of(), List.of(stored));
        verifyNoInteractions(competitorResultRepository);
    }

    @Test
    void testCalculateCompetitorLog_whenMatchesAreOnTheLogsFirstAndLastDay_thenIncludesThem()
            throws NonFatalException {
        // Arrange
        IpscMatch first = match(10L, 1);
        IpscMatch last = match(11L, 30);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, first, last);
        stubLog(shooterLogPeriod, List.of(), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(competitorResultRepository).findAllByMatchIdInWithDetails(List.of(10L, 11L));
    }

    @Test
    void testCalculateCompetitorLog_whenMatchIsBeforeTheLogsStartDate_thenThrowsValidationException() {
        // Arrange
        IpscMatch before = match(10L, 1);
        before.setScheduledDate(LocalDateTime.of(2026, 8, 31, 0, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, before);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(1L));
        verifyNoInteractions(competitorResultRepository);
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasNoEndDate_thenIncludesEveryMatch() throws NonFatalException {
        // Arrange
        IpscMatch outside = match(10L, 1);
        outside.setScheduledDate(LocalDateTime.of(2027, 1, 5, 0, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, outside);
        shooterLogPeriod.setEndDate(null);
        stubLog(shooterLogPeriod, List.of(), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasNoStartDate_thenIncludesEveryMatch() throws NonFatalException {
        // Arrange
        IpscMatch outside = match(10L, 1);
        outside.setScheduledDate(LocalDateTime.of(2027, 1, 5, 0, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, outside);
        shooterLogPeriod.setStartDate(null);
        stubLog(shooterLogPeriod, List.of(), List.of());

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchWasUpdatedAfterTheOverall_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 10, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenAMatchWasUpdatedBeforeTheOverall_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(10L, 1);
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 30));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        CompetitorResult result = competitorResult(100L, match, competitor, "80", Division.OPEN);
        result.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorLog existing = overall(50L, shooterLogPeriod, competitor, LocalDateTime.of(2026, 10, 1, 9, 0));
        stubLog(shooterLogPeriod, List.of(result), List.of(existing));

        // Act
        ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        verify(transactionService, never()).replaceCompetitorLogResults(any(), any());
    }

    @Test
    void testCalculateCompetitorLog_whenLogHasNoMatches_thenSavesNothingAndDeletesNothing()
            throws NonFatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(1L)).thenReturn(List.of());

        // Act
        CompetitorLogResponseHolder holder = ipscCompetitorLogService.calculateCompetitorLog(1L);

        // Assert
        assertTrue(holder.getCompetitorLogResults().isEmpty());
        verifyNoInteractions(competitorResultRepository, transactionService);
    }

    @Test
    void testCalculateCompetitorLog_whenShooterLogPeriodDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscCompetitorLogService.calculateCompetitorLog(99L));
        verifyNoInteractions(competitorResultRepository, transactionService);
    }

    // getAllCompetitorLogResults()
    @Test
    void testGetAllCompetitorLogResults_whenNoShooterLogPeriods_thenReturnsEmptyList() {
        // Arrange
        when(competitorLogRepository.findAllWithDetails()).thenReturn(List.of());
        when(shooterLogPeriodRepository.findAllWithMatches()).thenReturn(List.of());

        // Act
        List<CompetitorLogResponseHolder> result = ipscCompetitorLogService.getAllCompetitorLogResults();

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetAllCompetitorLogResults_whenSeveralLogs_thenGroupsOverallResultsByLogIncludingLogsWithNone() {
        // Arrange
        ShooterLogPeriod withOverallResults = shooterLogPeriod(1L, match(10L, 1));
        ShooterLogPeriod withoutOverallResults = shooterLogPeriod(2L);
        CompetitorLog overall = overall(50L, withOverallResults, competitor(5L),
                LocalDateTime.of(2026, 10, 1, 9, 0));
        when(competitorLogRepository.findAllWithDetails()).thenReturn(List.of(overall));
        when(shooterLogPeriodRepository.findAllWithMatches()).thenReturn(List.of(withOverallResults, withoutOverallResults));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(withOverallResults));
        when(shooterLogPeriodRepository.findByIdWithMatches(2L)).thenReturn(Optional.of(withoutOverallResults));

        // Act
        List<CompetitorLogResponseHolder> result = ipscCompetitorLogService.getAllCompetitorLogResults();

        // Assert
        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getShooterLogPeriod().getShooterLogPeriodId());
        assertEquals(List.of(10L), result.get(0).getShooterLogPeriod().getMatchIds());
        assertEquals(1, result.get(0).getCompetitorLogResults().size());
        assertEquals(List.of(10L), result.get(0).getCompetitorLogResults().getFirst().getMatchIds());
        assertEquals(2L, result.get(1).getShooterLogPeriod().getShooterLogPeriodId());
        assertTrue(result.get(1).getCompetitorLogResults().isEmpty());
    }

    // getCompetitorLogResults()
    @Test
    void testGetCompetitorLogResults_whenResultsAreOutOfDate_thenRecalculatesThemBeforeReturning()
            throws NonFatalException {
        // Arrange: the competitor has no competitor log yet, so the results are out of date
        IpscMatch match = match(10L, 1);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match);
        Competitor competitor = competitor(5L);
        stubLog(shooterLogPeriod, List.of(competitorResult(100L, match, competitor, "80", Division.OPEN)), List.of());

        // Act
        ipscCompetitorLogService.getCompetitorLogResults(1L);

        // Assert
        assertEquals(competitor, savedOverallResults().getFirst().getCompetitor());
        verify(ipscCompetitorResultService).calculateMatchCompetitorResult(10L);
    }

    @Test
    void testGetCompetitorLogResults_whenAMatchIsOutsideTheLogsDates_thenDeletesTheStoredResultsAndReturnsNone()
            throws NonFatalException {
        // Arrange: the period cannot be calculated, so what is stored is deleted
        IpscMatch outside = match(10L, 1);
        outside.setScheduledDate(LocalDateTime.of(2027, 1, 5, 0, 0));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, outside);
        CompetitorLog stored = overall(50L, shooterLogPeriod, competitor(5L), LocalDateTime.of(2026, 10, 1, 9, 0));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(1L))
                .thenReturn(List.of(stored)).thenReturn(List.of());

        // Act
        CompetitorLogResponseHolder holder = ipscCompetitorLogService.getCompetitorLogResults(1L);

        // Assert
        assertEquals(0, holder.getCompetitorLogResults().size());
        verify(transactionService).replaceCompetitorLogResults(List.of(), List.of(stored));
    }

    @Test
    void testGetCompetitorLogResults_whenShooterLogPeriodDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscCompetitorLogService.getCompetitorLogResults(99L));
        verifyNoInteractions(competitorLogRepository);
    }

    @Test
    void testGetCompetitorLogResults_whenLogHasOverallResults_thenMapsEachToAResponse() throws NonFatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L, 1));
        CompetitorLog overall = overall(50L, shooterLogPeriod, competitor(5L), LocalDateTime.of(2026, 10, 1, 9, 0));
        overall.setRankInLog(3);
        overall.setPercentageInLog(new BigDecimal("87.5"));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(1L)).thenReturn(List.of(overall));

        // Act
        CompetitorLogResponseHolder holder = ipscCompetitorLogService.getCompetitorLogResults(1L);

        // Assert
        assertEquals(1L, holder.getShooterLogPeriod().getShooterLogPeriodId());
        CompetitorLogResponse response = holder.getCompetitorLogResults().getFirst();
        assertEquals(50L, response.getCompetitorLogId());
        assertEquals(5L, response.getCompetitorId());
        assertEquals(List.of("Jane Doe", "JD Doe"), response.getCompetitorNames());
        assertEquals(3, response.getRankInLog());
        assertEquals("87.50", response.getPercentageInLog());
        assertEquals(List.of(10L), response.getMatchIds());
    }

    // Helpers
    private void stubLog(ShooterLogPeriod shooterLogPeriod, List<CompetitorResult> results, List<CompetitorLog> existing)
            throws NonFatalException {
        when(shooterLogPeriodRepository.findByIdWithMatches(shooterLogPeriod.getId())).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorResultRepository.findAllByMatchIdInWithDetails(any())).thenReturn(results);
        when(competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriod.getId())).thenReturn(existing);
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<List<CompetitorLog>> listCaptor() {
        return ArgumentCaptor.forClass(List.class);
    }

    private List<CompetitorLog> savedOverallResults() {
        ArgumentCaptor<List<CompetitorLog>> captor = listCaptor();
        verify(transactionService).replaceCompetitorLogResults(captor.capture(), any());
        return new ArrayList<>(captor.getValue());
    }

    private CompetitorLog overallOf(List<CompetitorLog> overallResults, Competitor competitor) {
        return overallResults.stream()
                .filter(overall -> overall.getCompetitor() == competitor)
                .findFirst()
                .orElseThrow();
    }

    private ShooterLogPeriod shooterLogPeriod(Long id, IpscMatch... matches) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setId(id);
        shooterLogPeriod.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLogPeriod.setEndDate(LocalDate.of(2026, 9, 30));
        shooterLogPeriod.setMatches(List.of(matches));
        shooterLogPeriod.setBestMatchesCount(BEST_MATCHES);
        return shooterLogPeriod;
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

    private CompetitorResult competitorResult(Long id, IpscMatch match, Competitor competitor, String percentage,
                                          Division division) {
        CompetitorResult competitorResult = new CompetitorResult();
        competitorResult.setId(id);
        competitorResult.setMatch(match);
        competitorResult.setCompetitor(competitor);
        competitorResult.setCompetitorCategory(CompetitorCategory.NONE);
        competitorResult.setDivision(division);
        competitorResult.setPercentageInLog(percentage == null ? null : new BigDecimal(percentage));
        competitorResult.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        return competitorResult;
    }

    private CompetitorLog overall(Long id, ShooterLogPeriod shooterLogPeriod, Competitor competitor,
                                      LocalDateTime dateCalculated) {
        CompetitorLog overall = new CompetitorLog();
        overall.setId(id);
        overall.setShooterLogPeriod(shooterLogPeriod);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        // Calculated from all of the log's matches, which holds while a log has no more than the best matches
        overall.setMatches(new ArrayList<>(shooterLogPeriod.getMatches()));
        overall.setDateCalculated(dateCalculated);
        return overall;
    }
}
