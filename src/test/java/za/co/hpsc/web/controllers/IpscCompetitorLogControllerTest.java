package za.co.hpsc.web.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.RecalculationInProgressException;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;
import za.co.hpsc.web.services.IpscCompetitorLogService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpscCompetitorLogControllerTest {

    @Mock
    private IpscCompetitorLogService ipscCompetitorLogService;

    @InjectMocks
    private IpscCompetitorLogController ipscCompetitorLogController;

    // createCompetitorLogResults()
    @Test
    void testCreateCompetitorLogResults_whenServiceSucceeds_thenReturns200WithServiceBody()
            throws NonFatalException {
        // Arrange
        CompetitorLogResponseHolder response = new CompetitorLogResponseHolder();
        when(ipscCompetitorLogService.calculateCompetitorLog(1L)).thenReturn(response);

        // Act
        ResponseEntity<CompetitorLogResponseHolder> result =
                ipscCompetitorLogController.createCompetitorLogResults(1L);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // getAllCompetitorLogResults()
    @Test
    void testGetAllCompetitorLogResults_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        List<CompetitorLogResponseHolder> response = List.of(new CompetitorLogResponseHolder());
        when(ipscCompetitorLogService.getAllCompetitorLogResults()).thenReturn(response);

        // Act
        ResponseEntity<List<CompetitorLogResponseHolder>> result =
                ipscCompetitorLogController.getAllCompetitorLogResults();

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    @Test
    void testGetAllCompetitorLogResults_whenRecalculationIsRunning_thenPropagatesTheConflict() {
        // Arrange
        when(ipscCompetitorLogService.getAllCompetitorLogResults())
                .thenThrow(new RecalculationInProgressException("busy"));

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorLogController.getAllCompetitorLogResults());
    }

    @Test
    void testGetCompetitorLogResults_whenRecalculationIsRunning_thenPropagatesTheConflict() throws NonFatalException {
        // Arrange
        when(ipscCompetitorLogService.getCompetitorLogResults(1L))
                .thenThrow(new RecalculationInProgressException("busy"));

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorLogController.getCompetitorLogResults(1L));
    }

    // getCompetitorLogResults()
    @Test
    void testGetCompetitorLogResults_whenServiceSucceeds_thenReturns200WithServiceBody() throws NonFatalException {
        // Arrange
        CompetitorLogResponseHolder response = new CompetitorLogResponseHolder();
        when(ipscCompetitorLogService.getCompetitorLogResults(1L)).thenReturn(response);

        // Act
        ResponseEntity<CompetitorLogResponseHolder> result =
                ipscCompetitorLogController.getCompetitorLogResults(1L);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }
}
