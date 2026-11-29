package za.co.hpsc.web.configs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.repositories.MatchResultRepository;
import za.co.hpsc.web.repositories.ShooterLogOverallRepository;
import za.co.hpsc.web.repositories.ShooterResultRepository;
import za.co.hpsc.web.services.IpscMatchResultService;
import za.co.hpsc.web.services.IpscShooterLogOverallService;
import za.co.hpsc.web.services.IpscShooterResultService;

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
    private ShooterResultRepository shooterResultRepository;

    @Mock
    private MatchResultRepository matchResultRepository;

    @Mock
    private ShooterLogOverallRepository shooterLogOverallRepository;

    @Mock
    private IpscShooterResultService ipscShooterResultService;

    @Mock
    private IpscMatchResultService ipscMatchResultService;

    @Mock
    private IpscShooterLogOverallService ipscShooterLogOverallService;

    @Mock
    private StartupRecalculationStatus startupRecalculationStatus;

    @InjectMocks
    private StartupRecalculationRunner runner;

    @Test
    void testRecalculate_whenNothingIsUncalculated_thenCalculatesNothing() {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of());

        // Act
        runner.recalculate();

        // Assert
        verifyNoInteractions(ipscShooterResultService, ipscMatchResultService, ipscShooterLogOverallService);
    }

    @Test
    void testRecalculate_whenMatchesAndLogsAreUncalculated_thenCalculatesEachMatchBeforeTheLogs()
            throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));

        // Act
        runner.recalculate();

        // Assert
        var order = inOrder(ipscShooterResultService, ipscShooterLogOverallService);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(1L);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(2L);
        order.verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenMatchResultsAreUncalculated_thenCalculatesThemBetweenTheShooterResultsAndTheLogs()
            throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L));
        when(matchResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 3L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));

        // Act
        runner.recalculate();

        // Assert
        var order = inOrder(ipscShooterResultService, ipscMatchResultService, ipscShooterLogOverallService);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(1L);
        order.verify(ipscMatchResultService).calculateMatchResults(1L);
        order.verify(ipscMatchResultService).calculateMatchResults(3L);
        order.verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenAMatchResultFails_thenStillCalculatesTheOthersAndTheLogs() throws NonFatalException {
        // Arrange
        when(matchResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));
        doThrow(new IllegalStateException("boom")).when(ipscMatchResultService).calculateMatchResults(1L);

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verify(ipscMatchResultService).calculateMatchResults(2L);
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenScoringCompetitorsHaveNoResultAtAll_thenRecalculatesTheirMatchesAndLogs()
            throws NonFatalException {
        // Arrange: nothing is marked as not yet calculated, but some scoring competitors have no row to mark
        when(shooterResultRepository.findMatchIdsWithoutResultForScoringCompetitor()).thenReturn(List.of(4L));
        when(matchResultRepository.findMatchIdsWithoutResultForScoringCompetitor()).thenReturn(List.of(5L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor())
                .thenReturn(List.of(8L));

        // Act
        runner.recalculate();

        // Assert
        verify(ipscShooterResultService).calculateMatchShooterResult(4L);
        verify(ipscMatchResultService).calculateMatchResults(5L);
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(8L);
    }

    @Test
    void testRecalculate_whenAMatchIsBothUncalculatedAndMissingAResult_thenCalculatesItOnce()
            throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterResultRepository.findMatchIdsWithoutResultForScoringCompetitor()).thenReturn(List.of(2L, 3L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor())
                .thenReturn(List.of(7L));

        // Act
        runner.recalculate();

        // Assert
        var order = inOrder(ipscShooterResultService, ipscShooterLogOverallService);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(1L);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(2L);
        order.verify(ipscShooterResultService).calculateMatchShooterResult(3L);
        order.verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
        verify(ipscShooterResultService, times(1)).calculateMatchShooterResult(2L);
        verify(ipscShooterLogOverallService, times(1)).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenAMatchFails_thenStillCalculatesTheOthersAndTheLogs() throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L, 2L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L));
        doThrow(new NonFatalException("No IPSC match found with ID 1"))
                .when(ipscShooterResultService).calculateMatchShooterResult(1L);

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verify(ipscShooterResultService).calculateMatchShooterResult(2L);
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(7L);
    }

    @Test
    void testRecalculate_whenALogFailsUnexpectedly_thenStillCalculatesTheOtherLogsWithoutThrowing()
            throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of(7L, 8L));
        doThrow(new IllegalStateException("boom")).when(ipscShooterLogOverallService).calculateShooterLogOverall(7L);

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verify(ipscShooterLogOverallService).calculateShooterLogOverall(8L);
        verify(ipscShooterResultService, never()).calculateMatchShooterResult(anyLong());
    }

    @Test
    void testRecalculate_whenTheQueryFails_thenDoesNotThrow() {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated())
                .thenThrow(new IllegalStateException("database unavailable"));

        // Act & Assert
        assertDoesNotThrow(() -> runner.recalculate());
        verifyNoInteractions(ipscShooterResultService, ipscMatchResultService, ipscShooterLogOverallService);
    }

    @Test
    void testRun_whenMatchesAreUncalculated_thenCalculatesThemOnAnotherThread() throws NonFatalException {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of(1L));
        when(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated()).thenReturn(List.of());

        // Act
        runner.run(null);

        // Assert
        verify(ipscShooterResultService, timeout(5000)).calculateMatchShooterResult(1L);
    }

    @Test
    void testRun_whenItRuns_thenMarksTheRecalculationRunningBeforeTheThreadAndFinishedAfterIt() {
        // Arrange
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated()).thenReturn(List.of());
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
        when(shooterResultRepository.findMatchIdsWithoutDateCalculated())
                .thenThrow(new IllegalStateException("database unavailable"));

        // Act
        runner.run(null);

        // Assert
        verify(startupRecalculationStatus, timeout(5000)).end();
    }
}
