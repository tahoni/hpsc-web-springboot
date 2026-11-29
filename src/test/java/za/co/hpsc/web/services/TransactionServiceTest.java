package za.co.hpsc.web.services;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.services.impl.TransactionServiceImpl;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the {@link TransactionService} contract, exercised entirely through the
 * interface type, with its repositories and {@link PlatformTransactionManager} mocked, so each
 * test also checks that the work was committed (or rolled back) through the transaction manager.
 * See {@link TransactionServiceIntegrationTest} for the same contract exercised against a real
 * H2-backed Spring context.
 */
@ExtendWith(MockitoExtension.class)
public class TransactionServiceTest {

    @Mock
    private CompetitorRepository competitorRepository;

    @Mock
    private IpscMatchRepository ipscMatchRepository;

    @Mock
    private MatchCompetitorRepository matchCompetitorRepository;

    @Mock
    private CompetitorResultRepository competitorResultRepository;

    @Mock
    private CompetitorLogRepository competitorLogRepository;

    @Mock
    private ShooterLogPeriodRepository shooterLogPeriodRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private TransactionStatus transactionStatus;

    private TransactionService transactionService;

    @BeforeEach
    void setUp() {
        transactionService = new TransactionServiceImpl(competitorRepository, ipscMatchRepository,
                matchCompetitorRepository, competitorResultRepository, competitorLogRepository,
                shooterLogPeriodRepository, transactionManager);
    }

    // saveCompetitor()
    @Test
    void testSaveCompetitor_whenCalled_thenSavesAndCommits() {
        // Arrange
        stubTransaction();
        Competitor competitor = new Competitor();
        when(competitorRepository.save(competitor)).thenReturn(competitor);

        // Act
        Competitor result = transactionService.saveCompetitor(competitor);

        // Assert
        assertSame(competitor, result);
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testSaveCompetitor_whenSaveFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        Competitor competitor = new Competitor();
        when(competitorRepository.save(competitor)).thenThrow(new DataIntegrityViolationException("duplicate"));

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class, () -> transactionService.saveCompetitor(competitor));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any());
    }

    // saveCompetitors()
    @Test
    void testSaveCompetitors_whenCalled_thenSavesEachInOneTransactionInOrder() {
        // Arrange
        stubTransaction();
        Competitor first = new Competitor();
        first.setFirstName("Jane");
        Competitor second = new Competitor();
        second.setFirstName("John");
        when(competitorRepository.save(any(Competitor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        List<Competitor> result = transactionService.saveCompetitors(List.of(first, second));

        // Assert
        assertEquals(List.of(first, second), result);
        verify(transactionManager, times(1)).getTransaction(any());
        verify(transactionManager).commit(transactionStatus);
    }

    // deleteCompetitor()
    @Test
    void testDeleteCompetitor_whenCalled_thenDeletesFlushesAndCommits() {
        // Arrange
        stubTransaction();
        Competitor competitor = new Competitor();

        // Act
        transactionService.deleteCompetitor(competitor);

        // Assert
        verify(competitorRepository).delete(competitor);
        verify(competitorRepository).flush();
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testDeleteCompetitor_whenFlushFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        doThrow(new DataIntegrityViolationException("FK violation")).when(competitorRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.deleteCompetitor(new Competitor()));
        verify(transactionManager).rollback(transactionStatus);
    }

    // deleteMatch()
    @Test
    void testDeleteMatch_whenCalled_thenDeletesFlushesAndCommits() {
        // Arrange
        stubTransaction();
        IpscMatch match = new IpscMatch();

        // Act
        transactionService.deleteMatch(match);

        // Assert
        verify(ipscMatchRepository).delete(match);
        verify(ipscMatchRepository).flush();
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testDeleteMatch_whenFlushFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        doThrow(new DataIntegrityViolationException("FK violation")).when(ipscMatchRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class, () -> transactionService.deleteMatch(new IpscMatch()));
        verify(transactionManager).rollback(transactionStatus);
    }

    // saveMatchCompetitor()
    @Test
    void testSaveMatchCompetitor_whenCalled_thenSavesAndCommits() {
        // Arrange
        stubTransaction();
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        when(matchCompetitorRepository.save(matchCompetitor)).thenReturn(matchCompetitor);

        // Act
        MatchCompetitor result = transactionService.saveMatchCompetitor(matchCompetitor);

        // Assert
        assertSame(matchCompetitor, result);
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testSaveMatchCompetitor_whenSaveFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        when(matchCompetitorRepository.save(matchCompetitor)).thenThrow(new DataIntegrityViolationException("duplicate"));

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.saveMatchCompetitor(matchCompetitor));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any());
    }

    // saveShooterLogPeriod()
    @Test
    void testSaveShooterLogPeriod_whenCalled_thenSavesLoadsMatchesAndCommits() {
        // Arrange
        stubTransaction();
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setMatches(new java.util.ArrayList<>());
        when(shooterLogPeriodRepository.save(shooterLogPeriod)).thenReturn(shooterLogPeriod);

        // Act
        ShooterLogPeriod result = transactionService.saveShooterLogPeriod(shooterLogPeriod);

        // Assert
        assertSame(shooterLogPeriod, result);
        assertTrue(Hibernate.isInitialized(result.getMatches()));
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testSaveShooterLogPeriod_whenSaveFails_thenRollsBackAndPropagates() {
        // Arrange
        stubTransaction();
        when(shooterLogPeriodRepository.save(any(ShooterLogPeriod.class))).thenThrow(new DataIntegrityViolationException("bad"));

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.saveShooterLogPeriod(new ShooterLogPeriod()));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any());
    }

    // replaceCompetitorResults()
    @Test
    void testReplaceCompetitorResults_whenCalled_thenDeletesSavesAndFlushesInOneTransaction() {
        // Arrange
        stubTransaction();
        CompetitorResult toSave = new CompetitorResult();
        CompetitorResult toDelete = new CompetitorResult();
        when(competitorResultRepository.save(any(CompetitorResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        List<CompetitorResult> result = transactionService.replaceCompetitorResults(List.of(toSave), List.of(toDelete));

        // Assert
        assertEquals(List.of(toSave), result);
        verify(competitorResultRepository).deleteAll(List.of(toDelete));
        verify(competitorResultRepository).flush();
        verify(transactionManager, times(1)).getTransaction(any());
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testReplaceCompetitorResults_whenFlushFails_thenRollsBackAndPropagates() {
        // Arrange
        stubTransaction();
        doThrow(new DataIntegrityViolationException("duplicate")).when(competitorResultRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.replaceCompetitorResults(List.of(), List.of(new CompetitorResult())));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any());
    }

    // deleteShooterLogPeriod()
    @Test
    void testDeleteShooterLogPeriod_whenCalled_thenDeletesFlushesAndCommits() {
        // Arrange
        stubTransaction();
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();

        // Act
        transactionService.deleteShooterLogPeriod(shooterLogPeriod);

        // Assert
        verify(shooterLogPeriodRepository).delete(shooterLogPeriod);
        verify(shooterLogPeriodRepository).flush();
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testDeleteShooterLogPeriod_whenFlushFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        doThrow(new DataIntegrityViolationException("FK violation")).when(shooterLogPeriodRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.deleteShooterLogPeriod(new ShooterLogPeriod()));
        verify(transactionManager).rollback(transactionStatus);
    }

    // replaceCompetitorLogResults()
    @Test
    void testReplaceCompetitorLogResults_whenCalled_thenDeletesSavesFlushesAndCommitsInOneTransaction() {
        // Arrange
        stubTransaction();
        CompetitorLog saved = new CompetitorLog();
        CompetitorLog stale = new CompetitorLog();
        when(competitorLogRepository.save(any(CompetitorLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        List<CompetitorLog> result =
                transactionService.replaceCompetitorLogResults(List.of(saved), List.of(stale));

        // Assert
        assertEquals(List.of(saved), result);
        verify(competitorLogRepository).deleteAll(List.of(stale));
        verify(competitorLogRepository).flush();
        verify(transactionManager, times(1)).getTransaction(any());
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testReplaceCompetitorLogResults_whenFlushFails_thenRollsBackAndPropagates() {
        // Arrange
        stubTransaction();
        when(competitorLogRepository.save(any(CompetitorLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new DataIntegrityViolationException("duplicate")).when(competitorLogRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.replaceCompetitorLogResults(List.of(new CompetitorLog()), List.of()));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any());
    }

    // deleteMatchCompetitor()
    @Test
    void testDeleteMatchCompetitor_whenCalled_thenDeletesFlushesAndCommits() {
        // Arrange
        stubTransaction();
        MatchCompetitor matchCompetitor = new MatchCompetitor();

        // Act
        transactionService.deleteMatchCompetitor(matchCompetitor);

        // Assert
        verify(matchCompetitorRepository).delete(matchCompetitor);
        verify(matchCompetitorRepository).flush();
        verify(transactionManager).commit(transactionStatus);
    }

    @Test
    void testDeleteMatchCompetitor_whenFlushFails_thenRollsBackAndRethrows() {
        // Arrange
        stubTransaction();
        doThrow(new DataIntegrityViolationException("FK violation")).when(matchCompetitorRepository).flush();

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> transactionService.deleteMatchCompetitor(new MatchCompetitor()));
        verify(transactionManager).rollback(transactionStatus);
    }

    // Helpers
    private void stubTransaction() {
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
    }
}
