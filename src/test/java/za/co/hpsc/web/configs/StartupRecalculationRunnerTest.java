package za.co.hpsc.web.configs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.repositories.ShooterLogOverallRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.services.IpscShooterLogOverallService;
import za.co.hpsc.web.services.IpscCompetitorResultService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StartupRecalculationRunnerTest {

    @Mock
    private CompetitorResultRepository competitorResultRepository;

    @Mock
    private ShooterLogOverallRepository shooterLogOverallRepository;

    @Mock
    private IpscCompetitorResultService ipscCompetitorResultService;

    @Mock
    private IpscShooterLogOverallService ipscShooterLogOverallService;

    @Mock
    private StartupRecalculationStatus startupRecalculationStatus;

    @InjectMocks
    private StartupRecalculationRunner runner;

    @Test
    void testRecalculate_whenNothingIsUncalculated_thenCalculatesNothing() {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of());

        // Act
        runner.recalculate();

        // Assert
        verifyNoInteractions(ipscCompetitorResultService, ipscShooterLogOverallService);
    }

    @Test
    void testRecalculate_whenMatchesAndLogsAreUncalculated_thenCalculatesEachMatchBeforeTheLogs()
            throws NonFatalException {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));

        // Act
        runner.recalculate();

        // Assert
        var order = inOrder(ipscCompetitorResultService, ipscShooterLogOverallService);
        order.verify(ipscCompetitorResultService).calculateMatchCompetitorResult(1L);
        order.verify(ipscCompetitorResultService).calculateMatchCompetitorResult(2L);
        order.verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenScoringCompetitorsHaveNoResultAtAll_thenRecalculatesTheirMatchesAndLogs()
            throws NonFatalException {
        // Arrange: nothing is marked as not yet calculated, but some scoring competitors have no row to mark
        when(competitorResultRepository.findMatchIdsWithoutResultForScoringCompetitor()).thenReturn(List.of(4L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor())
                .thenReturn(List.of(8L));

        // Act
        runner.recalculate();

        // Assert
        verify(ipscCompetitorResultService).calculateMatchCompetitorResult(4L);
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(8L);
    }

    @Test
    void testRecalculate_whenAMatchIsBothUncalculatedAndMissingAResult_thenCalculatesItOnce()
            throws NonFatalException {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(competitorResultRepository.findMatchIdsWithoutResultForScoringCompetitor()).thenReturn(List.of(2L, 3L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor())
                .thenReturn(List.of(7L));

        // Act
        runner.recalculate();

        // Assert
        var order = inOrder(ipscCompetitorResultService, ipscShooterLogOverallService);
        order.verify(ipscCompetitorResultService).calculateMatchCompetitorResult(1L);
        order.verify(ipscCompetitorResultService).calculateMatchCompetitorResult(2L);
        order.verify(ipscCompetitorResultService).calculateMatchCompetitorResult(3L);
        order.verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
        verify(ipscCompetitorResultService, times(1)).calculateMatchCompetitorResult(2L);
        verify(ipscShooterLogOverallService, times(1)).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenAMatchFails_thenStillCalculatesTheOthersAndTheLogs() throws NonFatalException {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));
        doThrow(new NonFatalException("No IPSC match found with ID 1"))
                .when(ipscCompetitorResultService).calculateMatchCompetitorResult(1L);

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verify(ipscCompetitorResultService).calculateMatchCompetitorResult(2L);
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenALogFailsUnexpectedly_thenStillCalculatesTheOtherLogsWithoutThrowing()
            throws NonFatalException {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L, 8L));
        doThrow(new IllegalStateException("boom")).when(ipscShooterLogOverallService).calculateShooterLogOverall(7L);

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(8L);
        verify(ipscCompetitorResultService, never()).calculateMatchCompetitorResult(anyLong());
    }

    @Test
    void testRecalculate_whenTheQueryFails_thenDoesNotThrow() {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated())
                .thenThrow(new IllegalStateException("database unavailable"));

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verifyNoInteractions(ipscCompetitorResultService, ipscShooterLogOverallService);
    }

    @Test
    void testRun_whenMatchesAreUncalculated_thenCalculatesThemOnAnotherThread() throws NonFatalException {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of());

        // Act
        runner.run(null);

        // Assert
        verify(ipscCompetitorResultService, timeout(5000)).calculateMatchCompetitorResult(1L);
    }

    @Test
    void testRun_whenItRuns_thenMarksTheRecalculationRunningBeforeTheThreadAndFinishedAfterIt() {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of());

        // Act
        runner.run(null);

        // Assert
        var order = inOrder(startupRecalculationStatus);
        order.verify(startupRecalculationStatus).begin();
        order.verify(startupRecalculationStatus, timeout(5000)).attach();
        order.verify(startupRecalculationStatus, timeout(5000)).end();
    }

    @Test
    void testRun_whenTheRecalculationFails_thenStillMarksItFinished() {
        // Arrange
        when(competitorResultRepository.findMatchIdsWithoutDateCalculated())
                .thenThrow(new IllegalStateException("database unavailable"));

        // Act
        runner.run(null);

        // Assert
        verify(startupRecalculationStatus, timeout(5000)).end();
    }
}
