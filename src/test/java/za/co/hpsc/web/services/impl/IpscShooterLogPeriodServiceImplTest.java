package za.co.hpsc.web.services.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.repositories.IpscMatchRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link IpscShooterLogPeriodServiceImpl}'s impl-only protected helper methods - not declared on
 * {@link za.co.hpsc.web.services.IpscShooterLogPeriodService}. The interface's contract is covered by
 * {@link za.co.hpsc.web.services.IpscShooterLogPeriodServiceTest}.
 */
@ExtendWith(MockitoExtension.class)
class IpscShooterLogPeriodServiceImplTest {

    @Mock
    private IpscMatchRepository ipscMatchRepository;

    private IpscShooterLogPeriodServiceImpl ipscShooterLogPeriodServiceImpl;

    @BeforeEach
    void setUp() {
        ipscShooterLogPeriodServiceImpl = new IpscShooterLogPeriodServiceImpl(null, null, ipscMatchRepository, null);
    }

    // adjustMatches()
    @Test
    void testAdjustMatches_whenTheLogHasNoMatchesLoaded_thenAddsToAnEmptyList() {
        // Arrange
        IpscMatch added = match(10L);
        when(ipscMatchRepository.findAllById(List.of(10L))).thenReturn(List.of(added));

        // Act
        List<IpscMatch> result = ipscShooterLogPeriodServiceImpl.adjustMatches(null, List.of(10L), null);

        // Assert
        assertEquals(List.of(added), result);
    }

    // resolveMatches()
    @Test
    void testResolveMatches_whenIdsAreNull_thenReturnsAnEmptyModifiableList() {
        // Act
        List<IpscMatch> result = ipscShooterLogPeriodServiceImpl.resolveMatches(null);

        // Assert
        assertTrue(result.isEmpty());
        assertDoesNotThrow(() -> result.add(match(1L)));
        verifyNoInteractions(ipscMatchRepository);
    }

    @Test
    void testResolveMatches_whenIdsRepeat_thenReturnsEachMatchOnceInTheOrderGiven() {
        // Arrange
        IpscMatch first = match(10L);
        IpscMatch second = match(11L);
        when(ipscMatchRepository.findAllById(List.of(11L, 10L))).thenReturn(List.of(first, second));

        // Act
        List<IpscMatch> result = ipscShooterLogPeriodServiceImpl.resolveMatches(List.of(11L, 10L, 11L));

        // Assert
        assertEquals(List.of(second, first), result);
    }

    @Test
    void testResolveMatches_whenAMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        when(ipscMatchRepository.findAllById(List.of(10L))).thenReturn(List.of());

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodServiceImpl.resolveMatches(List.of(10L)));
    }

    // validateMatchesWithinDates()
    @Test
    void testValidateMatchesWithinDates_whenLogHasNoMatches_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        // Act & Assert
        assertDoesNotThrow(() -> ipscShooterLogPeriodServiceImpl.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenLogHasNoDates_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(null, null, match(10L, LocalDate.of(2026, 9, 12)));

        // Act & Assert
        assertDoesNotThrow(() -> ipscShooterLogPeriodServiceImpl.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenMatchesAreOnTheBoundaryDates_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                match(10L, LocalDate.of(2026, 9, 1)), match(11L, LocalDate.of(2026, 9, 30)));

        // Act & Assert
        assertDoesNotThrow(() -> ipscShooterLogPeriodServiceImpl.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenAMatchIsAfterTheEndDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                match(10L, LocalDate.of(2026, 9, 12)), match(11L, LocalDate.of(2026, 10, 1)));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogPeriodServiceImpl.validateMatchesWithinDates(shooterLogPeriod));
    }

    // Helpers
    private ShooterLogPeriod shooterLogPeriod(LocalDate startDate, LocalDate endDate, IpscMatch... matches) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setStartDate(startDate);
        shooterLogPeriod.setEndDate(endDate);
        shooterLogPeriod.setMatches(List.of(matches));
        return shooterLogPeriod;
    }

    private IpscMatch match(Long id, LocalDate date) {
        IpscMatch match = match(id);
        match.setScheduledDate(date.atStartOfDay());
        return match;
    }

    private IpscMatch match(Long id) {
        IpscMatch match = new IpscMatch();
        match.setId(id);
        return match;
    }
}
