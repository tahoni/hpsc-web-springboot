package za.co.hpsc.web.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodRow;
import za.co.hpsc.web.services.IpscShooterLogPeriodService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpscShooterLogPeriodControllerTest {

    @Mock
    private IpscShooterLogPeriodService ipscShooterLogPeriodService;

    @InjectMocks
    private IpscShooterLogPeriodController ipscShooterLogPeriodController;

    // createShooterLogPeriods()
    @Test
    void testCreateShooterLogPeriods_whenSomeRowsSucceed_thenReturns201WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, true, "", new ShooterLogPeriodResponse(), null),
                new ShooterLogPeriodBulkResponse(1, false, "No IPSC match found with ID 9", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.createShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.createShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testCreateShooterLogPeriods_whenEveryRowFails_thenReturns422WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, false, "Shooter log period start date is required.", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.createShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.createShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testCreateShooterLogPeriods_whenThereAreNoRows_thenReturns201() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of());
        when(ipscShooterLogPeriodService.createShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.createShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.CREATED, result.getStatusCode());
    }

    // createShooterLogPeriod()
    @Test
    void testCreateShooterLogPeriod_whenServiceSucceeds_thenReturns201WithServiceBody() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest();
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse();
        when(ipscShooterLogPeriodService.createShooterLogPeriod(request)).thenReturn(response);

        // Act
        ResponseEntity<ShooterLogPeriodResponse> result = ipscShooterLogPeriodController.createShooterLogPeriod(request);

        // Assert
        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // deleteShooterLogPeriod()
    @Test
    void testDeleteShooterLogPeriod_whenServiceSucceeds_thenReturns204() {
        // Act
        ResponseEntity<Void> result = ipscShooterLogPeriodController.deleteShooterLogPeriod(1L);

        // Assert
        assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
        verify(ipscShooterLogPeriodService).deleteShooterLogPeriod(1L);
    }

    // getAllShooterLogPeriods()
    @Test
    void testGetAllShooterLogPeriods_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        List<ShooterLogPeriodResponse> response = List.of(new ShooterLogPeriodResponse());
        when(ipscShooterLogPeriodService.getAllShooterLogPeriods()).thenReturn(response);

        // Act
        ResponseEntity<List<ShooterLogPeriodResponse>> result = ipscShooterLogPeriodController.getAllShooterLogPeriods();

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // getShooterLogPeriod()
    @Test
    void testGetShooterLogPeriod_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse();
        when(ipscShooterLogPeriodService.getShooterLogPeriod(1L)).thenReturn(response);

        // Act
        ResponseEntity<ShooterLogPeriodResponse> result = ipscShooterLogPeriodController.getShooterLogPeriod(1L);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // patchShooterLogPeriod()
    @Test
    void testPatchShooterLogPeriod_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse();
        when(ipscShooterLogPeriodService.patchShooterLogPeriod(1L, request)).thenReturn(response);

        // Act
        ResponseEntity<ShooterLogPeriodResponse> result = ipscShooterLogPeriodController.patchShooterLogPeriod(1L, request);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // updateShooterLogPeriod()
    @Test
    void testUpdateShooterLogPeriod_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest();
        ShooterLogPeriodResponse response = new ShooterLogPeriodResponse();
        when(ipscShooterLogPeriodService.updateShooterLogPeriod(1L, request)).thenReturn(response);

        // Act
        ResponseEntity<ShooterLogPeriodResponse> result = ipscShooterLogPeriodController.updateShooterLogPeriod(1L, request);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // updateShooterLogPeriods()
    @Test
    void testUpdateShooterLogPeriods_whenSomeRowsSucceed_thenReturns200WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, true, "", new ShooterLogPeriodResponse(), null),
                new ShooterLogPeriodBulkResponse(1, false, "No shooter log period found with ID 9", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.updateShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.updateShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testUpdateShooterLogPeriods_whenEveryRowFails_thenReturns422WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, false, "Shooter log period ID is required.", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.updateShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.updateShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testUpdateShooterLogPeriods_whenThereAreNoRows_thenReturns200() throws FatalException {
        // Arrange
        when(ipscShooterLogPeriodService.updateShooterLogPeriods("csv")).thenReturn(new ShooterLogPeriodBulkResponseHolder(List.of()));

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.updateShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
    }

    // patchShooterLogPeriods()
    @Test
    void testPatchShooterLogPeriods_whenSomeRowsSucceed_thenReturns200WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, true, "", new ShooterLogPeriodResponse(), null),
                new ShooterLogPeriodBulkResponse(1, false, "No shooter log period found with ID 9", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.patchShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.patchShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testPatchShooterLogPeriods_whenEveryRowFails_thenReturns422WithServiceBody() throws FatalException {
        // Arrange
        ShooterLogPeriodBulkResponseHolder holder = new ShooterLogPeriodBulkResponseHolder(List.of(
                new ShooterLogPeriodBulkResponse(1, false, "Shooter log period ID is required.", null, new ShooterLogPeriodRow())));
        when(ipscShooterLogPeriodService.patchShooterLogPeriods("csv")).thenReturn(holder);

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.patchShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, result.getStatusCode());
        assertSame(holder, result.getBody());
    }

    @Test
    void testPatchShooterLogPeriods_whenThereAreNoRows_thenReturns200() throws FatalException {
        // Arrange
        when(ipscShooterLogPeriodService.patchShooterLogPeriods("csv")).thenReturn(new ShooterLogPeriodBulkResponseHolder(List.of()));

        // Act
        ResponseEntity<ShooterLogPeriodBulkResponseHolder> result = ipscShooterLogPeriodController.patchShooterLogPeriods("csv");

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
    }
}
