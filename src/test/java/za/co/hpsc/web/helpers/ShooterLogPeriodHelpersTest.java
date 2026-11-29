package za.co.hpsc.web.helpers;

import org.junit.jupiter.api.Test;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ShooterLogPeriodHelpersTest {

    // validateMatchesWithinDates()
    @Test
    void testValidateMatchesWithinDates_whenLogHasNoMatches_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        // Act & Assert
        assertDoesNotThrow(() -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenMatchesAreNotLoaded_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        shooterLogPeriod.setMatches(null);

        // Act & Assert
        assertDoesNotThrow(() -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenLogHasNoStartDate_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(null, LocalDate.of(2026, 9, 30), match(10L, LocalDate.of(2026, 12, 1)));

        // Act & Assert
        assertDoesNotThrow(() -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenLogHasNoEndDate_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), null, match(10L, LocalDate.of(2026, 12, 1)));

        // Act & Assert
        assertDoesNotThrow(() -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenMatchesAreOnTheBoundaryDates_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                match(10L, LocalDate.of(2026, 9, 1)), match(11L, LocalDate.of(2026, 9, 30)));

        // Act & Assert
        assertDoesNotThrow(() -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
    }

    @Test
    void testValidateMatchesWithinDates_whenAMatchIsAfterTheEndDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                match(10L, LocalDate.of(2026, 9, 12)), match(11L, LocalDate.of(2026, 10, 1)));

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class,
                () -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
        assertTrue(exception.getMessage().contains("11"));
    }

    @Test
    void testValidateMatchesWithinDates_whenAMatchIsBeforeTheStartDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                match(10L, LocalDate.of(2026, 8, 31)));

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class,
                () -> ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod));
        assertTrue(exception.getMessage().contains("10"));
        assertTrue(exception.getMessage().contains("2026-08-31"));
    }

    // isWithinDates()
    @Test
    void testIsWithinDates_whenMatchIsOnTheBoundaryDates_thenReturnsTrue() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        // Act & Assert
        assertTrue(ShooterLogPeriodHelpers.isWithinDates(match(10L, LocalDate.of(2026, 9, 1)), shooterLogPeriod));
        assertTrue(ShooterLogPeriodHelpers.isWithinDates(match(11L, LocalDate.of(2026, 9, 30)), shooterLogPeriod));
    }

    @Test
    void testIsWithinDates_whenMatchIsOutsideTheDates_thenReturnsFalse() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        // Act & Assert
        assertFalse(ShooterLogPeriodHelpers.isWithinDates(match(10L, LocalDate.of(2026, 8, 31)), shooterLogPeriod));
        assertFalse(ShooterLogPeriodHelpers.isWithinDates(match(11L, LocalDate.of(2026, 10, 1)), shooterLogPeriod));
    }

    @Test
    void testIsWithinDates_whenLogHasNoStartOrEndDate_thenReturnsTrue() {
        // Arrange
        IpscMatch match = match(10L, LocalDate.of(2030, 1, 1));

        // Act & Assert
        assertTrue(ShooterLogPeriodHelpers.isWithinDates(match, shooterLogPeriod(null, LocalDate.of(2026, 9, 30))));
        assertTrue(ShooterLogPeriodHelpers.isWithinDates(match, shooterLogPeriod(LocalDate.of(2026, 9, 1), null)));
    }

    // describeOutsideDates()
    @Test
    void testDescribeOutsideDates_whenTheMatchIsWithinTheLogsDates_thenReturnsEmpty() {
        // Arrange
        IpscMatch match = match(1L, LocalDate.of(2026, 9, 12));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        // Act
        Optional<String> warning = ShooterLogPeriodHelpers.describeOutsideDates(match, shooterLogPeriod);

        // Assert
        assertTrue(warning.isEmpty());
    }

    @Test
    void testDescribeOutsideDates_whenTheMatchIsOutsideTheLogsDates_thenNamesTheMatchDateAndTheLog() {
        // Arrange
        IpscMatch match = match(1L, LocalDate.of(2026, 10, 12));
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        shooterLogPeriod.setId(7L);

        // Act
        Optional<String> warning = ShooterLogPeriodHelpers.describeOutsideDates(match, shooterLogPeriod);

        // Assert
        assertTrue(warning.isPresent());
        assertTrue(warning.get().contains("2026-10-12"));
        assertTrue(warning.get().contains("2026-09-01 to 2026-09-30"));
        assertTrue(warning.get().contains("shooter log period with ID 7"));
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
        IpscMatch match = new IpscMatch();
        match.setId(id);
                match.setScheduledDate(date.atStartOfDay());
        return match;
    }
}
