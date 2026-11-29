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

class ShooterLogPeriodBulkRequestCsvMixInTest {

    // CSV deserialization
    @Test
    void testCsvDeserialization_whenValidRow_thenMapsAllFields() throws Exception {
        // Act
        List<ShooterLogPeriodBulkRequest> rows =
                readRows("ShooterLogPeriodId,StartDate,EndDate,MatchIds\n4,2026-09-01,2026-09-30,10;11\n");

        // Assert
        assertEquals(1, rows.size());
        ShooterLogPeriodBulkRequest row = rows.getFirst();
        assertEquals(4L, row.getShooterLogPeriodId());
        assertEquals(LocalDate.of(2026, 9, 1), row.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), row.getEndDate());
        assertEquals(List.of(10L, 11L), row.getMatchIds());
    }

    @Test
    void testCsvDeserialization_whenAddAndRemoveMatchIdsAreGiven_thenMapsThem() throws Exception {
        // Act
        ShooterLogPeriodBulkRequest row = readRows("ShooterLogPeriodId,AddMatchIds,RemoveMatchIds\n4,10;11,12\n").getFirst();

        // Assert
        assertEquals(List.of(10L, 11L), row.getAddMatchIds());
        assertEquals(List.of(12L), row.getRemoveMatchIds());
    }

    @Test
    void testCsvDeserialization_whenAddAndRemoveMatchIdsAreEmptyOrOmitted_thenLeavesThemEmpty() throws Exception {
        // Act
        ShooterLogPeriodBulkRequest empty = readRows("ShooterLogPeriodId,AddMatchIds,RemoveMatchIds\n4,,\n").getFirst();
        ShooterLogPeriodBulkRequest omitted = readRows("ShooterLogPeriodId\n4\n").getFirst();

        // Assert
        assertTrue(empty.getAddMatchIds().isEmpty());
        assertTrue(empty.getRemoveMatchIds().isEmpty());
        assertTrue(omitted.getAddMatchIds().isEmpty());
        assertTrue(omitted.getRemoveMatchIds().isEmpty());
    }

    @Test
    void testCsvDeserialization_whenColumnsAreEmptyOrOmitted_thenLeavesThemNullOrEmpty() throws Exception {
        // Act
        ShooterLogPeriodBulkRequest empty = readRows("ShooterLogPeriodId,StartDate,EndDate,MatchIds\n,,,\n").getFirst();
        ShooterLogPeriodBulkRequest omitted = readRows("ShooterLogPeriodId\n4\n").getFirst();

        // Assert
        assertNull(empty.getShooterLogPeriodId());
        assertNull(empty.getStartDate());
        assertNull(empty.getEndDate());
        assertTrue(empty.getMatchIds().isEmpty());
        assertEquals(4L, omitted.getShooterLogPeriodId());
        assertNull(omitted.getStartDate());
        assertTrue(omitted.getMatchIds().isEmpty());
    }

    @Test
    void testCsvDeserialization_whenUnknownColumnsAndAnyColumnOrder_thenIgnoresUnknownAndMapsByName() throws Exception {
        // Act
        ShooterLogPeriodBulkRequest row =
                readRows("Notes,MatchIds,EndDate,StartDate,ShooterLogPeriodId\nhello,5,2026-09-30,2026-09-01,8\n").getFirst();

        // Assert
        assertEquals(8L, row.getShooterLogPeriodId());
        assertEquals(LocalDate.of(2026, 9, 1), row.getStartDate());
        assertEquals(List.of(5L), row.getMatchIds());
    }

    @Test
    void testCsvDeserialization_whenADateIsNotInIsoFormat_thenFails() {
        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> readRows("ShooterLogPeriodId,StartDate\n4,01/09/2026\n"));
    }

    // Helpers
    private List<ShooterLogPeriodBulkRequest> readRows(String csvData) throws IOException {
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.registerModule(new JavaTimeModule());
        CsvSchema csvSchema = CsvSchema.emptySchema()
                .withArrayElementSeparator(SystemConstants.ARRAY_SEPARATOR)
                .withHeader();
        csvMapper.addMixIn(ShooterLogPeriodBulkRequest.class, ShooterLogPeriodBulkRequestCsvMixIn.class);
        try (MappingIterator<ShooterLogPeriodBulkRequest> iterator =
                     csvMapper.readerFor(ShooterLogPeriodBulkRequest.class).with(csvSchema).readValues(csvData)) {
            return iterator.readAll();
        }
    }
}
