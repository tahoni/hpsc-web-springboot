package za.co.hpsc.web.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.services.impl.IpscShooterLogPeriodServiceImpl;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the {@link IpscShooterLogPeriodService} contract, exercised through the interface type with every
 * repository dependency mocked.
 */
@ExtendWith(MockitoExtension.class)
class IpscShooterLogPeriodServiceTest {

    @Mock
    private ShooterLogPeriodRepository shooterLogPeriodRepository;

    @Mock
    private CompetitorLogRepository competitorLogRepository;

    @Mock
    private IpscMatchRepository ipscMatchRepository;

    @Mock
    private TransactionService transactionService;

    private IpscShooterLogPeriodService ipscShooterLogPeriodService;

    @BeforeEach
    void setUp() {
        ipscShooterLogPeriodService = new IpscShooterLogPeriodServiceImpl(shooterLogPeriodRepository, competitorLogRepository,
                ipscMatchRepository, transactionService);
    }

    // createShooterLogPeriod()
    @Test
    void testCreateShooterLogPeriod_whenRequestIsNull_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(null));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenEndDateIsBeforeStartDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 1), null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(10L, 11L));
        when(ipscMatchRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(match(10L)));

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenRequestIsValid_thenSavesTheLogWithItsMatchesAndReturnsIt() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(11L, 10L));
        when(ipscMatchRepository.findAllById(List.of(11L, 10L))).thenReturn(List.of(match(10L), match(11L)));
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class))).thenAnswer(invocation -> {
            ShooterLogPeriod saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(request);

        // Assert
        ArgumentCaptor<ShooterLogPeriod> captor = ArgumentCaptor.forClass(ShooterLogPeriod.class);
        verify(transactionService).saveShooterLogPeriod(captor.capture());
        assertEquals(LocalDate.of(2026, 9, 1), captor.getValue().getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), captor.getValue().getEndDate());
        assertEquals(5L, response.getShooterLogPeriodId());
        assertEquals(List.of(11L, 10L), response.getMatchIds());
    }

    @Test
    void testCreateShooterLogPeriod_whenAMatchIsBeforeTheStartDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(10L));
        when(ipscMatchRepository.findAllById(List.of(10L)))
                .thenReturn(List.of(match(10L, LocalDate.of(2026, 8, 31))));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenAMatchIsAfterTheEndDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(10L));
        when(ipscMatchRepository.findAllById(List.of(10L)))
                .thenReturn(List.of(match(10L, LocalDate.of(2026, 10, 1))));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenMatchesAreOnTheStartAndEndDates_thenSavesTheLog() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(10L, 11L));
        when(ipscMatchRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(
                match(10L, LocalDate.of(2026, 9, 1)), match(11L, LocalDate.of(2026, 9, 30))));
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(request);

        // Assert
        assertEquals(List.of(10L, 11L), response.getMatchIds());
    }

    // deleteShooterLogPeriod()
    @Test
    void testDeleteShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.deleteShooterLogPeriod(99L));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testDeleteShooterLogPeriod_whenLogHasOverallResults_thenThrowsValidationException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod(1L)));
        when(competitorLogRepository.existsByShooterLogPeriodId(1L)).thenReturn(true);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.deleteShooterLogPeriod(1L));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testDeleteShooterLogPeriod_whenLogHasNoDependents_thenDeletesIt() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.existsByShooterLogPeriodId(1L)).thenReturn(false);

        // Act
        assertDoesNotThrow(() -> ipscShooterLogPeriodService.deleteShooterLogPeriod(1L));

        // Assert
        verify(transactionService).deleteShooterLogPeriod(shooterLogPeriod);
    }

    @Test
    void testDeleteShooterLogPeriod_whenReferenceAddedBeforeFlush_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(competitorLogRepository.existsByShooterLogPeriodId(1L)).thenReturn(false);
        doThrow(new DataIntegrityViolationException("FK violation")).when(transactionService)
                .deleteShooterLogPeriod(shooterLogPeriod);

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class,
                () -> ipscShooterLogPeriodService.deleteShooterLogPeriod(1L));
        assertInstanceOf(DataIntegrityViolationException.class, exception.getCause());
    }

    // getAllShooterLogPeriods()
    @Test
    void testGetAllShooterLogPeriods_whenLogsExist_thenMapsEachToAResponse() {
        // Arrange
        when(shooterLogPeriodRepository.findAllWithMatches()).thenReturn(List.of(shooterLogPeriod(1L), shooterLogPeriod(2L)));

        // Act
        List<ShooterLogPeriodResponse> result = ipscShooterLogPeriodService.getAllShooterLogPeriods();

        // Assert
        assertEquals(List.of(1L, 2L), result.stream().map(ShooterLogPeriodResponse::getShooterLogPeriodId).toList());
    }

    @Test
    void testGetAllShooterLogPeriods_whenNoLogs_thenReturnsEmptyList() {
        // Arrange
        when(shooterLogPeriodRepository.findAllWithMatches()).thenReturn(List.of());

        // Act & Assert
        assertTrue(ipscShooterLogPeriodService.getAllShooterLogPeriods().isEmpty());
    }

    // getShooterLogPeriod()
    @Test
    void testGetShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.getShooterLogPeriod(99L));
    }

    @Test
    void testGetShooterLogPeriod_whenLogExists_thenReturnsItsDatesAndMatchIds() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.getShooterLogPeriod(1L);

        // Assert
        assertEquals(1L, response.getShooterLogPeriodId());
        assertEquals(LocalDate.of(2026, 9, 1), response.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), response.getEndDate());
        assertEquals(List.of(10L), response.getMatchIds());
    }

    @Test
    void testCreateShooterLogPeriod_whenRequestHasBestMatchesCount_thenSavesIt() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(), 4);
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(request);

        // Assert
        assertEquals(4, response.getBestMatchesCount());
    }

    @Test
    void testCreateShooterLogPeriod_whenBestMatchesCountIsNegative_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(), -1);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenBestMatchesCountIsNullOrZero_thenUsesTheNumberOfMatches() {
        // Arrange
        when(ipscMatchRepository.findAllById(any())).thenReturn(List.of(match(10L), match(11L), match(12L)));
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        List<Long> matchIds = List.of(10L, 11L, 12L);

        // Act
        ShooterLogPeriodResponse withNull = ipscShooterLogPeriodService.createShooterLogPeriod(
                new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), matchIds, null));
        ShooterLogPeriodResponse withZero = ipscShooterLogPeriodService.createShooterLogPeriod(
                new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), matchIds, 0));

        // Assert
        assertEquals(3, withNull.getBestMatchesCount());
        assertEquals(3, withZero.getBestMatchesCount());
    }

    @Test
    void testCreateShooterLogPeriod_whenBestMatchesCountIsNullAndThereAreNoMatches_thenItIsZero() {
        // Arrange
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(
                new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), List.of(), null));

        // Assert
        assertEquals(0, response.getBestMatchesCount());
    }

    @Test
    void testUpdateShooterLogPeriod_whenBestMatchesCountIsNull_thenUsesTheNumberOfMatches() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        shooterLogPeriod.setBestMatchesCount(6);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(any())).thenReturn(List.of(match(10L), match(11L)));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.updateShooterLogPeriod(1L,
                new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), List.of(10L, 11L), null));

        // Assert
        assertEquals(2, response.getBestMatchesCount());
    }

    @Test
    void testPatchShooterLogPeriod_whenBestMatchesCountIsZero_thenLeavesItUnchanged() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        shooterLogPeriod.setBestMatchesCount(1);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(any())).thenReturn(List.of(match(11L), match(12L)));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(11L, 12L));
        request.setBestMatchesCount(0);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(1, response.getBestMatchesCount());
    }

    // patchShooterLogPeriod()
    @Test
    void testPatchShooterLogPeriod_whenEmptyRequest_thenLeavesTheLogUnchanged() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, new ShooterLogPeriodPatchRequest());

        // Assert
        assertEquals(LocalDate.of(2026, 9, 1), response.getStartDate());
        assertEquals(List.of(10L), response.getMatchIds());
        verifyNoInteractions(ipscMatchRepository);
    }

    @Test
    void testPatchShooterLogPeriod_whenRequestHasBestMatchesCount_thenChangesIt() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        shooterLogPeriod.setBestMatchesCount(6);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setBestMatchesCount(3);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(3, response.getBestMatchesCount());
    }

    @Test
    void testPatchShooterLogPeriod_whenRequestHasNoBestMatchesCount_thenLeavesItUnchanged() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        shooterLogPeriod.setBestMatchesCount(6);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, new ShooterLogPeriodPatchRequest());

        // Assert
        assertEquals(6, response.getBestMatchesCount());
    }

    @Test
    void testPatchShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscShooterLogPeriodService.patchShooterLogPeriod(99L, new ShooterLogPeriodPatchRequest()));
    }

    @Test
    void testPatchShooterLogPeriod_whenEndDateWouldBeBeforeStartDate_thenThrowsValidationException() {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod(1L)));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setEndDate(LocalDate.of(2026, 8, 1));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testPatchShooterLogPeriod_whenLogHasNoStartDate_thenAppliesTheEndDateWithoutComparing() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        shooterLogPeriod.setStartDate(null);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setEndDate(LocalDate.of(2026, 8, 1));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(LocalDate.of(2026, 8, 1), response.getEndDate());
    }

    @Test
    void testPatchShooterLogPeriod_whenLogHasNoEndDate_thenAppliesTheStartDateWithoutComparing() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        shooterLogPeriod.setEndDate(null);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setStartDate(LocalDate.of(2026, 10, 1));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(LocalDate.of(2026, 10, 1), response.getStartDate());
    }

    @Test
    void testPatchShooterLogPeriod_whenMatchIdsAreEmpty_thenClearsTheLogsMatches() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setMatchIds(List.of());

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertTrue(response.getMatchIds().isEmpty());
    }

    @Test
    void testPatchShooterLogPeriod_whenDatesAndMatchIdsProvided_thenAppliesThem() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(List.of(12L))).thenReturn(List.of(match(12L, LocalDate.of(2026, 10, 15))));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setStartDate(LocalDate.of(2026, 10, 1));
        request.setEndDate(LocalDate.of(2026, 10, 31));
        request.setMatchIds(List.of(12L));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(LocalDate.of(2026, 10, 1), response.getStartDate());
        assertEquals(LocalDate.of(2026, 10, 31), response.getEndDate());
        assertEquals(List.of(12L), response.getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriod_whenNewDatesLeaveAnExistingMatchOutside_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setStartDate(LocalDate.of(2026, 10, 1));
        request.setEndDate(LocalDate.of(2026, 10, 31));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testPatchShooterLogPeriod_whenANewMatchIsOutsideTheLogsDates_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(List.of(12L)))
                .thenReturn(List.of(match(12L, LocalDate.of(2026, 10, 15))));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setMatchIds(List.of(12L));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request));
        verifyNoInteractions(transactionService);
    }

    // updateShooterLogPeriod()
    @Test
    void testUpdateShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null);
        when(shooterLogPeriodRepository.findByIdWithMatches(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.updateShooterLogPeriod(99L, request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testUpdateShooterLogPeriod_whenRequestIsInvalid_thenThrowsValidationExceptionBeforeLookingUpTheLog() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(null, LocalDate.of(2026, 9, 30), null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.updateShooterLogPeriod(1L, request));
        verifyNoInteractions(shooterLogPeriodRepository, transactionService);
    }

    @Test
    void testUpdateShooterLogPeriod_whenAMatchIsOutsideTheNewDates_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L);
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(List.of(10L))).thenReturn(List.of(match(10L)));
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31),
                List.of(10L));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.updateShooterLogPeriod(1L, request));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testUpdateShooterLogPeriod_whenRequestIsValid_thenReplacesDatesAndMatches() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(List.of(11L))).thenReturn(List.of(match(11L, LocalDate.of(2026, 10, 15))));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31),
                List.of(11L));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.updateShooterLogPeriod(1L, request);

        // Assert
        assertEquals(LocalDate.of(2026, 10, 1), response.getStartDate());
        assertEquals(List.of(11L), response.getMatchIds());
    }

    // createShooterLogPeriods()
    @Test
    void testCreateShooterLogPeriods_whenRowsAreValid_thenCreatesEachLogWithItsMatches() throws Exception {
        // Arrange
        when(ipscMatchRepository.findAllById(List.of(10L, 11L))).thenReturn(List.of(match(10L), match(11L)));
        List<Long> nextId = new ArrayList<>(List.of(5L, 6L));
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class))).thenAnswer(invocation -> {
            ShooterLogPeriod saved = invocation.getArgument(0);
            saved.setId(nextId.removeFirst());
            return saved;
        });
        String csvData = """
                StartDate,EndDate,MatchIds
                2026-09-01,2026-09-30,10;11
                2026-09-01,2026-09-30,
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        // Assert
        assertEquals(2, holder.getShooterLogPeriodResults().size());
        ShooterLogPeriodBulkResponse first = holder.getShooterLogPeriodResults().get(0);
        ShooterLogPeriodBulkResponse second = holder.getShooterLogPeriodResults().get(1);
        assertEquals(1, first.getRowNumber());
        assertEquals(2, second.getRowNumber());
        assertTrue(first.isSuccess());
        assertEquals("", first.getMessage());
        assertNull(first.getShooterLogPeriodRow());
        assertEquals(5L, first.getShooterLogPeriod().getShooterLogPeriodId());
        assertEquals(List.of(10L, 11L), first.getShooterLogPeriod().getMatchIds());
        assertTrue(second.isSuccess());
        assertEquals(6L, second.getShooterLogPeriod().getShooterLogPeriodId());
        assertEquals(List.of(), second.getShooterLogPeriod().getMatchIds());
    }

    @Test
    void testCreateShooterLogPeriods_whenRowsFail_thenReportsEachWithItsValuesAndStillCreatesTheOthers()
            throws Exception {
        // Arrange
        when(ipscMatchRepository.findAllById(List.of(10L))).thenReturn(List.of(match(10L)));
        when(ipscMatchRepository.findAllById(List.of(99L))).thenReturn(List.of());
        when(ipscMatchRepository.findAllById(List.of(12L)))
                .thenReturn(List.of(match(12L, LocalDate.of(2026, 10, 5))));
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class))).thenAnswer(invocation -> {
            ShooterLogPeriod saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });
        String csvData = """
                StartDate,EndDate,MatchIds
                2026-09-01,2026-09-30,10
                2026-09-01,2026-09-30,99
                2026-09-01,2026-09-30,12
                ,2026-09-30,10
                2026-09-30,2026-09-01,10
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        // Assert
        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        assertEquals(5, results.size());
        assertEquals(List.of(1, 2, 3, 4, 5), results.stream().map(ShooterLogPeriodBulkResponse::getRowNumber).toList());
        assertTrue(results.get(0).isSuccess());

        assertFalse(results.get(1).isSuccess());
        assertTrue(results.get(1).getMessage().contains("99"));
        assertNull(results.get(1).getShooterLogPeriod());
        assertEquals("2026-09-01", results.get(1).getShooterLogPeriodRow().getStartDate());
        assertEquals("2026-09-30", results.get(1).getShooterLogPeriodRow().getEndDate());
        assertEquals("99", results.get(1).getShooterLogPeriodRow().getMatchIds());

        assertFalse(results.get(2).isSuccess());
        assertTrue(results.get(2).getMessage().contains("12"));

        assertFalse(results.get(3).isSuccess());
        assertFalse(results.get(3).getMessage().isBlank());
        assertEquals("", results.get(3).getShooterLogPeriodRow().getStartDate());

        assertFalse(results.get(4).isSuccess());
        assertFalse(results.get(4).getMessage().isBlank());
        verify(transactionService).saveShooterLogPeriod(any(ShooterLogPeriod.class));
    }

    @Test
    void testCreateShooterLogPeriods_whenEveryRowFails_thenReturnsEachAsFailed() throws Exception {
        // Arrange
        String csvData = """
                StartDate,EndDate,MatchIds
                ,2026-09-30,
                2026-09-01,,
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        // Assert
        assertEquals(2, holder.getShooterLogPeriodResults().size());
        assertTrue(holder.getShooterLogPeriodResults().stream().noneMatch(ShooterLogPeriodBulkResponse::isSuccess));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriods_whenCsvHasOnlyAHeader_thenReturnsNoResults() throws Exception {
        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods("StartDate,EndDate,MatchIds\n");

        // Assert
        assertTrue(holder.getShooterLogPeriodResults().isEmpty());
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriods_whenColumnsAreMissingOrUnknown_thenReadsTheOnesThatArePresent() throws Exception {
        // Arrange
        when(transactionService.saveShooterLogPeriod(any(ShooterLogPeriod.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        String csvData = """
                Notes,EndDate,StartDate
                ignored,2026-09-30,2026-09-01
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        // Assert
        ShooterLogPeriodBulkResponse result = holder.getShooterLogPeriodResults().getFirst();
        assertTrue(result.isSuccess());
        assertEquals(LocalDate.of(2026, 9, 1), result.getShooterLogPeriod().getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), result.getShooterLogPeriod().getEndDate());
    }

    @Test
    void testCreateShooterLogPeriods_whenCsvIsNullOrBlank_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriods(null));
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriods("  \t\n "));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriods_whenADateCannotBeParsed_thenThrowsValidationException() {
        // Arrange
        String csvData = """
                StartDate,EndDate,MatchIds
                not-a-date,2026-09-30,10
                """;

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriods(csvData));
        verifyNoInteractions(transactionService);
    }

    @Test
    void testCreateShooterLogPeriod_whenAMatchIdIsNull_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                java.util.Arrays.asList(10L, null));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
        verifyNoInteractions(ipscMatchRepository, transactionService);
    }

    // patchShooterLogPeriods()
    @Test
    void testPatchShooterLogPeriods_whenARowListsMatchIds_thenReplacesTheLogsMatches() throws Exception {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(ipscMatchRepository.findAllById(List.of(11L))).thenReturn(List.of(match(11L)));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        String csvData = """
                ShooterLogPeriodId,MatchIds
                1,11
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        assertTrue(holder.getShooterLogPeriodResults().getFirst().isSuccess());
        assertEquals(List.of(11L), holder.getShooterLogPeriodResults().getFirst().getShooterLogPeriod().getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriods_whenARowLeavesMatchIdsEmpty_thenLeavesTheLogsMatchesUnchanged() throws Exception {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(1L, match(10L));
        when(shooterLogPeriodRepository.findByIdWithMatches(1L)).thenReturn(Optional.of(shooterLogPeriod));
        when(transactionService.saveShooterLogPeriod(shooterLogPeriod)).thenReturn(shooterLogPeriod);
        String csvData = """
                ShooterLogPeriodId,StartDate,MatchIds
                1,2026-09-02,
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        assertTrue(holder.getShooterLogPeriodResults().getFirst().isSuccess());
        assertEquals(List.of(10L), holder.getShooterLogPeriodResults().getFirst().getShooterLogPeriod().getMatchIds());
        assertEquals(LocalDate.of(2026, 9, 2), holder.getShooterLogPeriodResults().getFirst().getShooterLogPeriod().getStartDate());
    }

    @Test
    void testPatchShooterLogPeriods_whenARowFailsAfterListingMatchesToAddAndRemove_thenReportsThoseIdsInTheRow()
            throws Exception {
        // Arrange
        when(shooterLogPeriodRepository.findByIdWithMatches(999L)).thenReturn(Optional.empty());
        String csvData = """
                ShooterLogPeriodId,AddMatchIds,RemoveMatchIds
                999,10;11,12
                """;

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        ShooterLogPeriodBulkResponse result = holder.getShooterLogPeriodResults().getFirst();
        assertFalse(result.isSuccess());
        assertEquals("999", result.getShooterLogPeriodRow().getShooterLogPeriodId());
        assertEquals("10;11", result.getShooterLogPeriodRow().getAddMatchIds());
        assertEquals("12", result.getShooterLogPeriodRow().getRemoveMatchIds());
    }

    // Helpers
    private ShooterLogPeriod shooterLogPeriod(Long id, IpscMatch... matches) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setId(id);
        shooterLogPeriod.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLogPeriod.setEndDate(LocalDate.of(2026, 9, 30));
        shooterLogPeriod.setMatches(new ArrayList<>(List.of(matches)));
        return shooterLogPeriod;
    }

    private IpscMatch match(Long id) {
        return match(id, LocalDate.of(2026, 9, 12));
    }

    private IpscMatch match(Long id, LocalDate date) {
        IpscMatch match = new IpscMatch();
        match.setId(id);
        match.setName("Match " + id);
        match.setScheduledDate(date == null ? null : date.atStartOfDay());
        return match;
    }
}
