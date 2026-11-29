package za.co.hpsc.web.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import za.co.hpsc.web.configs.StartupRecalculationStatus;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResultResponse;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.services.impl.IpscCompetitorResultServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpscCompetitorResultServiceTest {

    private static final Sort MATCH_ORDER = Sort.by("scheduledDate", "id");

    @Mock
    private CompetitorResultRepository competitorResultRepository;

    @Mock
    private IpscMatchRepository ipscMatchRepository;

    @Mock
    private MatchCompetitorRepository matchCompetitorRepository;

    @Mock
    private TransactionService transactionService;

    @Mock
    private StartupRecalculationStatus startupRecalculationStatus;

    @InjectMocks
    private IpscCompetitorResultServiceImpl ipscCompetitorResultService;

    // calculateMatchCompetitorResult() while the startup recalculation runs
    @Test
    void testCalculateMatchCompetitorResult_whenTheStartupRecalculationIsRunning_thenThrowsAndTouchesNothing() {
        // Arrange
        doThrow(new RecalculationInProgressException("busy")).when(startupRecalculationStatus).ensureNotRunning();

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorResultService.calculateMatchCompetitorResult(2L));
        verifyNoInteractions(ipscMatchRepository, matchCompetitorRepository, competitorResultRepository,
                transactionService);
    }

    // getCompetitorResults() and getAllCompetitorResults() while the startup recalculation runs
    @Test
    void testGetCompetitorResults_whenTheStartupRecalculationIsRunning_thenThrowsAndTouchesNothing() {
        // Arrange
        doThrow(new RecalculationInProgressException("busy")).when(startupRecalculationStatus).ensureNotRunning();

        // Act & Assert
        assertThrows(RecalculationInProgressException.class, () -> ipscCompetitorResultService.getCompetitorResults(2L));
        assertThrows(RecalculationInProgressException.class, () -> ipscCompetitorResultService.getAllCompetitorResults());
        verifyNoInteractions(ipscMatchRepository, competitorResultRepository);
    }

    // calculateMatchCompetitorResult()
    @Test
    void testCalculateMatchCompetitorResult_whenNoCompetitorHasPoints_thenSavesThemWithoutAPercentageOrARank()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor unscored = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L)).thenReturn(List.of(unscored));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, saved.size());
        assertNull(rankOf(saved, unscored));
        assertNull(percentageOf(saved, unscored));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenCompetitorIsNotVerified_thenStillIncludesAndRanksThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor verified = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor unverified = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "100");
        unverified.getCompetitor().setIsVerified(false);
        MatchCompetitor unrecorded = matchCompetitor(3L, FirearmType.HANDGUN, Division.OPEN, "90");
        unrecorded.getCompetitor().setIsVerified(null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(unverified, unrecorded, verified));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(3, saved.size());
        assertEquals(1, rankOf(saved, unverified));
        assertEquals(2, rankOf(saved, unrecorded));
        assertEquals(3, rankOf(saved, verified));
        assertEquals(new BigDecimal("100.00"), percentageOf(saved, unverified));
        assertEquals(new BigDecimal("80.00"), percentageOf(saved, verified));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenCompetitorHasNullPoints_thenSavesThemWithoutAPercentageAndRanksTheOthers()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor scored = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor unscored = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(unscored, scored));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(2, saved.size());
        assertEquals(1, rankOf(saved, scored));
        assertEquals(new BigDecimal("80.00"), percentageOf(saved, scored));
        assertNull(rankOf(saved, unscored));
        assertNull(percentageOf(saved, unscored));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenCompetitorHasZeroPoints_thenSavesThemWithoutAPercentageAndRanksTheOthers()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor scored = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor zero = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "0");
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(zero, scored));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(2, saved.size());
        assertEquals(1, rankOf(saved, scored));
        assertEquals(new BigDecimal("80.00"), percentageOf(saved, scored));
        assertNull(rankOf(saved, zero));
        assertNull(percentageOf(saved, zero));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenPointsWereClearedAfterCalculation_thenClearsTheResultsPercentageAndRank()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor scored = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor cleared = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, null);
        CompetitorResult existingScored = competitorResult(10L, 2L);
        existingScored.setMatchCompetitor(scored);
        CompetitorResult stale = competitorResult(11L, 2L);
        stale.setMatchCompetitor(cleared);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(scored, cleared));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L))
                .thenReturn(List.of(existingScored, stale));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(List.of(existingScored, stale), savedCompetitorResults());
        assertNull(stale.getRankInLog());
        assertNull(stale.getPercentageInLog());
        assertTrue(deletedCompetitorResults().isEmpty());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenResultsBelongToMatchCompetitorsNoLongerInTheMatch_thenDeletesThem()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor removed = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        CompetitorResult stale = competitorResult(10L, 2L);
        stale.setMatchCompetitor(removed);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L)).thenReturn(List.of());
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(stale));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertTrue(savedCompetitorResults().isEmpty());
        assertEquals(List.of(stale), deletedCompetitorResults());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchCompetitorsExist_thenPopulatesEachCompetitorResult()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        CompetitorResult saved = savedCompetitorResults().getFirst();
        assertSame(match, saved.getMatch());
        assertSame(matchCompetitor.getCompetitor(), saved.getCompetitor());
        assertSame(matchCompetitor, saved.getMatchCompetitor());
        assertEquals(CompetitorCategory.JUNIOR, saved.getCompetitorCategory());
        assertEquals(Division.OPEN, saved.getDivision());
        assertEquals(1, saved.getRankInLog());
        assertEquals(new BigDecimal("80.00"), saved.getPercentageInLog());
        assertNotNull(saved.getDateCalculated());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(ipscMatchRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscCompetitorResultService.calculateMatchCompetitorResult(99L));
        verifyNoInteractions(matchCompetitorRepository, transactionService);
    }

    @Test
    void testCalculateMatchCompetitorResult_whenResultAlreadyExists_thenUpdatesItInsteadOfAddingOne()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        matchCompetitor.setDateUpdated(LocalDateTime.of(2026, 10, 2, 8, 0));
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(matchCompetitor);
        existing.setRankInLog(9);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, saved.size());
        assertSame(existing, saved.getFirst());
        assertEquals(1, existing.getRankInLog());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenResultsAreUpToDate_thenReturnsThemWithoutRecalculating()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 9, 30, 8, 0));
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        matchCompetitor.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatch(match);
        existing.setMatchCompetitor(matchCompetitor);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(1, holder.getCompetitorResults().size());
        assertEquals(10L, holder.getCompetitorResults().getFirst().getCompetitorResultId());
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchWasUpdatedAfterCalculation_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 10, 2, 8, 0));
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(matchCompetitor);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(1, savedCompetitorResults().size());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchWasUpdatedLessThanFiveMinutesAfterCalculation_thenDoesNotRecalculate()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 4, 59));
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(matchCompetitor);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchWasUpdatedFiveMinutesAfterCalculation_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 5));
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(matchCompetitor);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(1, savedCompetitorResults().size());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchCompetitorHasNoResultYet_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor withResult = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor withoutResult = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "40");
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(withResult);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(withResult, withoutResult));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(2, savedCompetitorResults().size());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenExistingResultWasNeverCalculated_thenRecalculates()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatchCompetitor(matchCompetitor);
        existing.setDateCalculated(null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertEquals(1, savedCompetitorResults().size());
    }

    @Test
    void testCalculateMatchCompetitorResult_whenMatchHasNoCompetitors_thenReturnsWithoutRecalculating()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L)).thenReturn(List.of());
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        assertTrue(holder.getCompetitorResults().isEmpty());
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCalculateMatchCompetitorResult_whenResultsWereCalculatedAtDifferentTimes_thenComparesAgainstTheOldest()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 10, 1, 7, 0));
        MatchCompetitor newer = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor older = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "40");
        CompetitorResult newerResult = competitorResult(10L, 2L);
        newerResult.setMatchCompetitor(newer);
        newerResult.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorResult olderResult = competitorResult(11L, 2L);
        olderResult.setMatchCompetitor(older);
        olderResult.setDateCalculated(LocalDateTime.of(2026, 10, 1, 7, 30));
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(newer, older));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(newerResult, olderResult));

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCalculateMatchCompetitorResult_whenSeveralCompetitorCategories_thenRanksThemTogetherByDivision()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor junior = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "50");
        MatchCompetitor lady = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "40");
        MatchCompetitor none = matchCompetitor(3L, FirearmType.HANDGUN, Division.OPEN, "30");
        MatchCompetitor otherNone = matchCompetitor(4L, FirearmType.HANDGUN, Division.OPEN, "15");
        lady.setCompetitorCategory(CompetitorCategory.LADY);
        none.setCompetitorCategory(CompetitorCategory.NONE);
        otherNone.setCompetitorCategory(CompetitorCategory.NONE);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(junior, lady, none, otherNone));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, rankOf(saved, junior));
        assertEquals(2, rankOf(saved, lady));
        assertEquals(3, rankOf(saved, none));
        assertEquals(4, rankOf(saved, otherNone));
        assertEquals(new BigDecimal("15.00"), percentageOf(saved, otherNone));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenSeveralFirearmTypesAndDivisions_thenRanksEachGroupSeparately()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor handgunOpen = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "50");
        MatchCompetitor rifleOpen = matchCompetitor(2L, FirearmType.RIFLE, Division.OPEN, "40");
        MatchCompetitor handgunProduction = matchCompetitor(3L, FirearmType.HANDGUN, Division.PRODUCTION, "30");
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(handgunOpen, rifleOpen, handgunProduction));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(3, saved.size());
        for (CompetitorResult competitorResult : saved) {
            assertEquals(1, competitorResult.getRankInLog());
        }
        assertEquals(new BigDecimal("50.00"), percentageOf(saved, handgunOpen));
        assertEquals(new BigDecimal("40.00"), percentageOf(saved, rifleOpen));
        assertEquals(new BigDecimal("30.00"), percentageOf(saved, handgunProduction));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenSharedGroupHasTies_thenRanksTiedCompetitorsEquallyAndSkipsARank()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor first = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "90");
        MatchCompetitor tied = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "90");
        MatchCompetitor third = matchCompetitor(3L, FirearmType.HANDGUN, Division.OPEN, "45");
        MatchCompetitor unscored = matchCompetitor(4L, FirearmType.HANDGUN, Division.OPEN, null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(third, first, unscored, tied));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, rankOf(saved, first));
        assertEquals(1, rankOf(saved, tied));
        assertEquals(3, rankOf(saved, third));
        assertEquals(new BigDecimal("45.00"), percentageOf(saved, third));
        assertEquals(4, saved.size());
        assertNull(rankOf(saved, unscored));
        assertNull(percentageOf(saved, unscored));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenPercentagesDifferFromThePointsOrder_thenRanksByPercentage()
            throws NonFatalException {
        // Arrange: the competitor with more points has the lower percentage
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor morePoints = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "90");
        morePoints.setPercentage(new BigDecimal("0.6125"));
        MatchCompetitor lessPoints = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "70");
        lessPoints.setPercentage(new BigDecimal("0.7999"));
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(morePoints, lessPoints));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert: multiplied by 100 and cut off, not rounded
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, rankOf(saved, lessPoints));
        assertEquals(new BigDecimal("79.99"), percentageOf(saved, lessPoints));
        assertEquals(2, rankOf(saved, morePoints));
        assertEquals(new BigDecimal("61.25"), percentageOf(saved, morePoints));
    }

    @Test
    void testCalculateMatchCompetitorResult_whenCompetitorScoredWithoutAPercentage_thenHasNoPercentageOrRank()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor ranked = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        MatchCompetitor unrecorded = matchCompetitor(2L, FirearmType.HANDGUN, Division.OPEN, "90");
        unrecorded.setPercentage(null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(ranked, unrecorded));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.calculateMatchCompetitorResult(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, rankOf(saved, ranked));
        assertNull(rankOf(saved, unrecorded));
        assertNull(percentageOf(saved, unrecorded));
    }

    // getAllCompetitorResults()
    @Test
    void testGetAllCompetitorResults_whenMatchHasNoResults_thenReturnsItWithNoResults() {
        // Arrange
        CompetitorResult competitorResult = competitorResult(10L, 2L);
        IpscMatch emptyMatch = match(4L, "Empty Match");
        when(competitorResultRepository.findAllWithDetails()).thenReturn(List.of(competitorResult));
        when(ipscMatchRepository.findAll(MATCH_ORDER)).thenReturn(List.of(competitorResult.getMatch(), emptyMatch));
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(competitorResult.getMatch()));
        when(ipscMatchRepository.findById(4L)).thenReturn(Optional.of(emptyMatch));

        // Act
        List<CompetitorResponseHolder> holders = ipscCompetitorResultService.getAllCompetitorResults();

        // Assert
        assertEquals(2, holders.size());
        assertEquals(1, holders.get(0).getCompetitorResults().size());
        assertEquals(4L, holders.get(1).getMatch().getMatchId());
        assertEquals("Empty Match", holders.get(1).getMatch().getMatchName());
        assertTrue(holders.get(1).getCompetitorResults().isEmpty());
    }

    @Test
    void testGetAllCompetitorResults_whenNoMatches_thenReturnsEmptyList() {
        // Arrange
        when(competitorResultRepository.findAllWithDetails()).thenReturn(List.of());
        when(ipscMatchRepository.findAll(MATCH_ORDER)).thenReturn(List.of());

        // Act
        List<CompetitorResponseHolder> holders = ipscCompetitorResultService.getAllCompetitorResults();

        // Assert
        assertTrue(holders.isEmpty());
    }

    @Test
    void testGetAllCompetitorResults_whenResultsExist_thenGroupsThemByMatch() {
        // Arrange
        CompetitorResult first = competitorResult(10L, 2L);
        CompetitorResult second = competitorResult(11L, 2L);
        CompetitorResult other = competitorResult(12L, 3L);
        when(competitorResultRepository.findAllWithDetails()).thenReturn(List.of(first, other, second));
        when(ipscMatchRepository.findAll(MATCH_ORDER)).thenReturn(List.of(first.getMatch(), other.getMatch()));
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(first.getMatch()));
        when(ipscMatchRepository.findById(3L)).thenReturn(Optional.of(other.getMatch()));

        // Act
        List<CompetitorResponseHolder> holders = ipscCompetitorResultService.getAllCompetitorResults();

        // Assert
        assertEquals(2, holders.size());
        assertEquals(2L, holders.get(0).getMatch().getMatchId());
        assertEquals(List.of(10L, 11L),
                holders.get(0).getCompetitorResults().stream().map(CompetitorResultResponse::getCompetitorResultId).toList());
        assertEquals(3L, holders.get(1).getMatch().getMatchId());
        assertEquals(1, holders.get(1).getCompetitorResults().size());
    }

    // getCompetitorResults()
    @Test
    void testGetCompetitorResults_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(ipscMatchRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscCompetitorResultService.getCompetitorResults(99L));
        verifyNoInteractions(competitorResultRepository);
    }

    @Test
    void testGetCompetitorResults_whenResultsAreOutOfDate_thenRecalculatesThemBeforeReturning()
            throws NonFatalException {
        // Arrange: the match competitor has no result yet, so the results are out of date
        IpscMatch match = match(2L, "Club Championship");
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L)).thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        ipscCompetitorResultService.getCompetitorResults(2L);

        // Assert
        List<CompetitorResult> saved = savedCompetitorResults();
        assertEquals(1, saved.size());
        assertEquals(1, rankOf(saved, matchCompetitor));
    }

    @Test
    void testGetCompetitorResults_whenResultsAreUpToDate_thenReturnsThemWithoutRecalculating()
            throws NonFatalException {
        // Arrange
        IpscMatch match = match(2L, "Club Championship");
        match.setDateUpdated(LocalDateTime.of(2026, 9, 30, 8, 0));
        MatchCompetitor matchCompetitor = matchCompetitor(1L, FirearmType.HANDGUN, Division.OPEN, "80");
        matchCompetitor.setDateUpdated(LocalDateTime.of(2026, 10, 1, 8, 0));
        CompetitorResult existing = competitorResult(10L, 2L);
        existing.setMatch(match);
        existing.setMatchCompetitor(matchCompetitor);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match));
        when(matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(2L))
                .thenReturn(List.of(matchCompetitor));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(existing));

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(2L);

        // Assert
        assertEquals(1, holder.getCompetitorResults().size());
        verify(transactionService, never()).replaceCompetitorResults(any(), any());
    }

    @Test
    void testGetCompetitorResults_whenMatchExists_thenMapsEachCompetitorResult() throws NonFatalException {
        // Arrange
        CompetitorResult competitorResult = competitorResult(10L, 2L);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(competitorResult.getMatch()));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(competitorResult));

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(2L);

        // Assert
        assertEquals(2L, holder.getMatch().getMatchId());
        assertEquals("Club Championship", holder.getMatch().getMatchName());
        assertEquals(1, holder.getCompetitorResults().size());
        CompetitorResultResponse result = holder.getCompetitorResults().getFirst();
        assertEquals(10L, result.getCompetitorResultId());
        assertEquals(3, result.getRankInLog());
        assertEquals("87.50", result.getPercentageInLog());
    }

    @Test
    void testGetCompetitorResults_whenMatchHasNoResults_thenReturnsTheMatchWithNoResults() throws NonFatalException {
        // Arrange
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(match(2L, "Club Championship")));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of());

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(2L);

        // Assert
        assertEquals(2L, holder.getMatch().getMatchId());
        assertTrue(holder.getCompetitorResults().isEmpty());
    }

    @Test
    void testGetCompetitorResults_whenNicknameIsAbsent_thenListsOnlyTheFullName() throws NonFatalException {
        // Arrange
        CompetitorResult competitorResult = competitorResult(10L, 2L);
        competitorResult.getCompetitor().setNickName(null);
        when(ipscMatchRepository.findById(2L)).thenReturn(Optional.of(competitorResult.getMatch()));
        when(competitorResultRepository.findAllByMatchIdWithDetails(2L)).thenReturn(List.of(competitorResult));

        // Act
        CompetitorResponseHolder holder = ipscCompetitorResultService.getCompetitorResults(2L);

        // Assert
        assertEquals(List.of("Jane Doe"), holder.getCompetitorResults().getFirst().getCompetitorNames());
    }

    // Helpers
    private MatchCompetitor matchCompetitor(Long id, FirearmType firearmType, Division division, String points) {
        Competitor competitor = new Competitor();
        competitor.setId(id);
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor.setIsVerified(true);

        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setId(id);
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setCompetitorCategory(CompetitorCategory.JUNIOR);
        matchCompetitor.setFirearmType(firearmType);
        matchCompetitor.setDivision(division);
        matchCompetitor.setPoints(points == null ? null : new BigDecimal(points));
        // The percentage is a fraction, so points of 80 give a percentage of 0.80
        matchCompetitor.setPercentage(points == null ? null : new BigDecimal(points).movePointLeft(2));
        return matchCompetitor;
    }

    private Integer rankOf(List<CompetitorResult> competitorResults, MatchCompetitor matchCompetitor) {
        return resultOf(competitorResults, matchCompetitor).getRankInLog();
    }

    private BigDecimal percentageOf(List<CompetitorResult> competitorResults, MatchCompetitor matchCompetitor) {
        return resultOf(competitorResults, matchCompetitor).getPercentageInLog();
    }

    private CompetitorResult resultOf(List<CompetitorResult> competitorResults, MatchCompetitor matchCompetitor) {
        return competitorResults.stream()
                .filter(competitorResult -> competitorResult.getMatchCompetitor() == matchCompetitor)
                .findFirst()
                .orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private List<CompetitorResult> savedCompetitorResults() {
        ArgumentCaptor<List<CompetitorResult>> captor = ArgumentCaptor.forClass(List.class);
        verify(transactionService).replaceCompetitorResults(captor.capture(), anyList());
        return new ArrayList<>(captor.getValue());
    }

    @SuppressWarnings("unchecked")
    private List<CompetitorResult> deletedCompetitorResults() {
        ArgumentCaptor<List<CompetitorResult>> captor = ArgumentCaptor.forClass(List.class);
        verify(transactionService).replaceCompetitorResults(anyList(), captor.capture());
        return new ArrayList<>(captor.getValue());
    }

    private IpscMatch match(Long id, String name) {
        IpscMatch match = new IpscMatch();
        match.setId(id);
        match.setName(name);
        match.setScheduledDate(LocalDateTime.of(2026, 9, 12, 0, 0));
        return match;
    }

    private CompetitorResult competitorResult(Long id, Long matchId) {
        Competitor competitor = new Competitor();
        competitor.setId(1L);
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor.setIsVerified(true);
        competitor.setNickName("JD");
        competitor.setCompetitorNumber(7);

        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setId(5L);

        CompetitorResult competitorResult = new CompetitorResult();
        competitorResult.setId(id);
        competitorResult.setMatch(match(matchId, matchId == 2L ? "Club Championship" : "Other Match"));
        competitorResult.setCompetitor(competitor);
        competitorResult.setMatchCompetitor(matchCompetitor);
        competitorResult.setCompetitorCategory(CompetitorCategory.JUNIOR);
        competitorResult.setDivision(Division.OPEN);
        competitorResult.setRankInLog(3);
        competitorResult.setPercentageInLog(new BigDecimal("87.5"));
        competitorResult.setDateCalculated(LocalDateTime.of(2026, 10, 1, 8, 0));
        return competitorResult;
    }
}
