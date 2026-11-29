package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import org.junit.jupiter.api.Test;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShooterLogPeriodResponseTest {

    // ShooterLogPeriodResponse(ShooterLogPeriod)
    @Test
    void testConstructor_whenLogHasMatches_thenListsTheirIds() {
        // Arrange
        IpscMatch first = new IpscMatch();
        first.setId(10L);
        IpscMatch second = new IpscMatch();
        second.setId(11L);
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod();
        shooterLogPeriod.setMatches(List.of(first, second));

        // Act
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse(shooterLogPeriod);

        // Assert
        assertEquals(5L, response.getShooterLogPeriodId());
        assertEquals(LocalDate.of(2026, 9, 1), response.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), response.getEndDate());
        assertEquals(List.of(10L, 11L), response.getMatchIds());
    }

    @Test
    void testConstructor_whenLogsMatchesWereNotLoaded_thenMatchIdsIsEmpty() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod();
        shooterLogPeriod.setMatches(null);

        // Act
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse(shooterLogPeriod);

        // Assert
        assertTrue(response.getMatchIds().isEmpty());
    }

    @Test
    void testConstructor_whenLogHasABestMatchesCount_thenCopiesIt() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = shooterLogPeriod();
        shooterLogPeriod.setBestMatchesCount(4);

        // Act & Assert
        assertEquals(4, new ShooterLogPeriodResponse(shooterLogPeriod).getBestMatchesCount());
    }

    @Test
    void testConstructor_whenLogHasNoBestMatchesCount_thenItIsNull() {
        // Act & Assert
        assertNull(new ShooterLogPeriodResponse(shooterLogPeriod()).getBestMatchesCount());
    }

    // Helpers
    private ShooterLogPeriod shooterLogPeriod() {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setId(5L);
        shooterLogPeriod.setStartDate(LocalDate.of(2026, 9, 1));
        shooterLogPeriod.setEndDate(LocalDate.of(2026, 9, 30));
        return shooterLogPeriod;
    }
}
