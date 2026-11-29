package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import za.co.hpsc.web.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShooterLogPeriodRequestTest {

    // JSON deserialization
    @Test
    void testJsonDeserialization_whenAllFieldsProvided_thenMapsOntoFields() throws Exception {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String json = """
                {
                  "startDate": "2026-09-01",
                  "endDate": "2026-09-30",
                  "matchIds": [10, 11]
                }
                """;

        // Act
        ShooterLogPeriodRequest request = mapper.readValue(json, ShooterLogPeriodRequest.class);

        // Assert
        assertEquals(LocalDate.of(2026, 9, 1), request.getStartDate());
        assertEquals(LocalDate.of(2026, 9, 30), request.getEndDate());
        assertEquals(List.of(10L, 11L), request.getMatchIds());
    }

    @Test
    void testJsonDeserialization_whenMatchIdsOmitted_thenDefaultsToAnEmptyList() throws Exception {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String json = """
                {
                  "startDate": "2026-09-01",
                  "endDate": "2026-09-30"
                }
                """;

        // Act
        ShooterLogPeriodRequest request = mapper.readValue(json, ShooterLogPeriodRequest.class);

        // Assert
        assertNotNull(request.getMatchIds());
        assertTrue(request.getMatchIds().isEmpty());
    }

    @Test
    void testJsonDeserialization_whenStartDateOmitted_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String json = """
                {
                  "endDate": "2026-09-30"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class, () -> mapper.readValue(json, ShooterLogPeriodRequest.class));
    }

    // validate()
    @Test
    void testValidate_whenEndDateIsBeforeStartDate_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 9, 1), null);

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, request::validate);
        assertFalse(exception.getMessage().isBlank());
    }

    @Test
    void testValidate_whenEndDateIsMissing_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), null, null);

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, request::validate);
        assertFalse(exception.getMessage().isBlank());
    }

    @Test
    void testValidate_whenStartDateIsMissing_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(null, LocalDate.of(2026, 9, 30), null);

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class, request::validate);
        assertFalse(exception.getMessage().isBlank());
    }

    @Test
    void testValidate_whenMatchIdsAreNull_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null);
        request.setMatchIds(null);

        // Act & Assert
        assertDoesNotThrow(request::validate);
    }

    @Test
    void testValidate_whenAMatchIdIsNull_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                java.util.Arrays.asList(10L, null));

        // Act & Assert
        assertThrows(ValidationException.class, request::validate);
    }

    @Test
    void testValidate_whenStartAndEndDateAreTheSameDay_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 1), null);

        // Act & Assert
        assertDoesNotThrow(request::validate);
    }
}
