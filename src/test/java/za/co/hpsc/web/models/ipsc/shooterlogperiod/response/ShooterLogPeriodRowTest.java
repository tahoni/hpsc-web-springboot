package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import org.junit.jupiter.api.Test;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShooterLogPeriodRowTest {

    @Test
    void testConstructor_whenRequestIsNull_thenEveryValueIsEmpty() {
        // Act
        ShooterLogPeriodRow row = new ShooterLogPeriodRow(null);

        // Assert
        assertEquals("", row.getStartDate());
        assertEquals("", row.getEndDate());
        assertEquals("", row.getMatchIds());
    }

    @Test
    void testConstructor_whenRequestSuppliesEverything_thenDescribesItAsText() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(10L, 11L));

        // Act
        ShooterLogPeriodRow row = new ShooterLogPeriodRow(request);

        // Assert
        assertEquals("2026-09-01", row.getStartDate());
        assertEquals("2026-09-30", row.getEndDate());
        assertEquals("10;11", row.getMatchIds());
    }

    @Test
    void testConstructor_whenValuesAreMissing_thenReportsThemAsEmpty() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(null, LocalDate.of(2026, 9, 30),
                Arrays.asList(10L, null, 12L));

        // Act
        ShooterLogPeriodRow row = new ShooterLogPeriodRow(request);

        // Assert
        assertEquals("", row.getStartDate());
        assertEquals("2026-09-30", row.getEndDate());
        assertEquals("10;;12", row.getMatchIds());
    }

    @Test
    void testConstructor_whenMatchIdsAreNull_thenMatchIdsIsEmpty() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest();
        request.setMatchIds(null);

        // Act & Assert
        assertEquals("", new ShooterLogPeriodRow(request).getMatchIds());
    }
}
