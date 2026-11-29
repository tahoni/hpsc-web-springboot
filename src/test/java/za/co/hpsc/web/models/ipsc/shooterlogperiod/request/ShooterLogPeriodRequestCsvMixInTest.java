package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import za.co.hpsc.web.constants.SystemConstants;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShooterLogPeriodRequestCsvMixInTest {

    // CSV deserialization
    @Test
    void testCsvDeserialization_whenValidRow_thenMapsAllFields() throws Exception {
        // Arrange
        String csvData = """
                StartDate,EndDate,MatchIds
                2026-09-01,2026-09-30,10;11;12
                """;

        // Act
        List<ShooterLogPeriodRequest> rows = readRows(csvData);

        // Assert
        assertEquals(1, rows.size());
        ShooterLogPeriodRequest row = rows.getFirst();
        assertEquals(LocalDate.of(2026, 9, 1), row.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), row.getEndDate());
        assertEquals(List.of(10L, 11L, 12L), row.getMatchIds());
    }

    @Test
    void testCsvDeserialization_whenRowHasABestMatchesCount_thenMapsIt() throws Exception {
        // Act
        List<ShooterLogPeriodRequest> rows = readRows("""
                StartDate,EndDate,MatchIds,BestMatchesCount
                2026-09-01,2026-09-30,7,4
                """);

        // Assert
        assertEquals(4, rows.getFirst().getBestMatchesCount());
    }

    @Test
    void testCsvDeserialization_whenBestMatchesCountIsOmitted_thenLeavesItNull() throws Exception {
        // Act
        List<ShooterLogPeriodRequest> rows = readRows("""
                StartDate,EndDate
                2026-09-01,2026-09-30
                """);

        // Assert
        org.junit.jupiter.api.Assertions.assertNull(rows.getFirst().getBestMatchesCount());
    }

    @Test
    void testCsvDeserialization_whenRowHasASingleMatchId_thenMapsIt() throws Exception {
        // Act
        List<ShooterLogPeriodRequest> rows = readRows("StartDate,EndDate,MatchIds\n2026-09-01,2026-09-30,7\n");

        // Assert
        assertEquals(List.of(7L), rows.getFirst().getMatchIds());
    }

    @Test
    void testCsvDeserialization_whenMatchIdsAreEmptyOrOmitted_thenLeavesThemEmpty() throws Exception {
        // Act
        List<ShooterLogPeriodRequest> empty = readRows("StartDate,EndDate,MatchIds\n2026-09-01,2026-09-30,\n");
        List<ShooterLogPeriodRequest> omitted = readRows("StartDate,EndDate\n2026-09-01,2026-09-30\n");

        // Assert
        assertTrue(empty.getFirst().getMatchIds().isEmpty());
        assertTrue(omitted.getFirst().getMatchIds().isEmpty());
    }

    @Test
    void testCsvDeserialization_whenADateIsEmptyOrOmitted_thenLeavesItNull() throws Exception {
        // Act
        List<ShooterLogPeriodRequest> emptyStart = readRows("StartDate,EndDate,MatchIds\n,2026-09-30,1\n");
        List<ShooterLogPeriodRequest> omittedEnd = readRows("StartDate,MatchIds\n2026-09-01,1\n");

        // Assert
        assertNull(emptyStart.getFirst().getStartDate());
        assertNull(omittedEnd.getFirst().getEndDate());
    }

    @Test
    void testCsvDeserialization_whenUnknownColumnsAndColumnOrderDiffers_thenIgnoresUnknownAndMapsByName()
            throws Exception {
        // Act
        List<ShooterLogPeriodRequest> rows = readRows("Notes,MatchIds,EndDate,StartDate\nhello,5,2026-09-30,2026-09-01\n");

        // Assert
        ShooterLogPeriodRequest row = rows.getFirst();
        assertEquals(LocalDate.of(2026, 9, 1), row.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), row.getEndDate());
        assertEquals(List.of(5L), row.getMatchIds());
    }

    @Test
    void testCsvDeserialization_whenADateIsNotInIsoFormat_thenFails() {
        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> readRows("StartDate,EndDate,MatchIds\n01/09/2026,2026-09-30,1\n"));
    }

    // Helpers
    private List<ShooterLogPeriodRequest> readRows(String csvData) throws IOException {
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.registerModule(new JavaTimeModule());
        CsvSchema csvSchema = CsvSchema.emptySchema()
                .withArrayElementSeparator(SystemConstants.ARRAY_SEPARATOR)
                .withHeader();
        csvMapper.addMixIn(ShooterLogPeriodRequest.class, ShooterLogPeriodRequestCsvMixIn.class);
        try (MappingIterator<ShooterLogPeriodRequest> iterator =
                     csvMapper.readerFor(ShooterLogPeriodRequest.class).with(csvSchema).readValues(csvData)) {
            return iterator.readAll();
        }
    }
}
