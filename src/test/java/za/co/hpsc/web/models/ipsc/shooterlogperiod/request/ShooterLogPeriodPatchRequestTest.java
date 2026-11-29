package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import za.co.hpsc.web.exceptions.ValidationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShooterLogPeriodPatchRequestTest {

    // JSON deserialization
    @Test
    void testJsonDeserialization_whenEmptyObject_thenLeavesEveryFieldNull() throws Exception {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        // Act
        ShooterLogPeriodPatchRequest request = mapper.readValue("{}", ShooterLogPeriodPatchRequest.class);

        // Assert
        assertNull(request.getStartDate());
        assertNull(request.getEndDate());
        assertNull(request.getMatchIds());
    }

    @Test
    void testJsonDeserialization_whenAddAndRemoveMatchIdsAreGiven_thenMapsThem() throws Exception {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        // Act
        ShooterLogPeriodPatchRequest request =
                mapper.readValue("{\"addMatchIds\": [3, 4], \"removeMatchIds\": [5]}", ShooterLogPeriodPatchRequest.class);

        // Assert
        assertEquals(List.of(3L, 4L), request.getAddMatchIds());
        assertEquals(List.of(5L), request.getRemoveMatchIds());
        assertNull(request.getMatchIds());
    }

    @Test
    void testValidate_whenNothingIsAddedOrRemoved_thenDoesNotThrow() {
        // Act & Assert
        assertDoesNotThrow(() -> new ShooterLogPeriodPatchRequest().validate());
    }

    @Test
    void testValidate_whenAddAndRemoveMatchIdsDiffer_thenDoesNotThrow() {
        // Arrange
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(1L, 2L));
        request.setRemoveMatchIds(List.of(3L));

        // Act & Assert
        assertDoesNotThrow(request::validate);
    }

    @Test
    void testValidate_whenAMatchIsBothAddedAndRemoved_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(1L, 2L));
        request.setRemoveMatchIds(List.of(2L));

        // Act & Assert
        assertThrows(ValidationException.class, request::validate);
    }

    @Test
    void testValidate_whenAnAddedOrRemovedMatchIdIsNull_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodPatchRequest withNullAdd = new ShooterLogPeriodPatchRequest();
        withNullAdd.setAddMatchIds(java.util.Arrays.asList(1L, null));
        ShooterLogPeriodPatchRequest withNullRemove = new ShooterLogPeriodPatchRequest();
        withNullRemove.setRemoveMatchIds(java.util.Arrays.asList((Long) null));

        // Act & Assert
        assertThrows(ValidationException.class, withNullAdd::validate);
        assertThrows(ValidationException.class, withNullRemove::validate);
    }

    @Test
    void testJsonDeserialization_whenMatchIdsIsAnEmptyList_thenKeepsItEmptyRatherThanNull() throws Exception {
        // Arrange
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        // Act
        ShooterLogPeriodPatchRequest request = mapper.readValue("{\"matchIds\": []}", ShooterLogPeriodPatchRequest.class);

        // Assert
        assertNotNull(request.getMatchIds());
        assertTrue(request.getMatchIds().isEmpty());
    }

    @Test
    void testValidate_whenBestMatchesCountIsNegative_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setBestMatchesCount(-1);

        // Act & Assert
        org.junit.jupiter.api.Assertions.assertThrows(za.co.hpsc.web.exceptions.ValidationException.class, request::validate);
    }
}
