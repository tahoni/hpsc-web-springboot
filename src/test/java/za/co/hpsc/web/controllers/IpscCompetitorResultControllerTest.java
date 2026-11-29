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
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;
import za.co.hpsc.web.services.IpscCompetitorResultService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpscCompetitorResultControllerTest {

    @Mock
    private IpscCompetitorResultService ipscCompetitorResultService;

    @InjectMocks
    private IpscCompetitorResultController ipscCompetitorResultController;

    // createCompetitorResults()
    @Test
    void testCreateCompetitorResults_whenServiceSucceeds_thenReturns200WithServiceBody() throws NonFatalException {
        // Arrange
        CompetitorResponseHolder response = new CompetitorResponseHolder();
        when(ipscCompetitorResultService.calculateMatchCompetitorResult(1L)).thenReturn(response);

        // Act
        ResponseEntity<CompetitorResponseHolder> result = ipscCompetitorResultController.createCompetitorResults(1L);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    // getAllCompetitorResults()
    @Test
    void testGetAllCompetitorResults_whenServiceSucceeds_thenReturns200WithServiceBody() {
        // Arrange
        List<CompetitorResponseHolder> response = List.of(new CompetitorResponseHolder());
        when(ipscCompetitorResultService.getAllCompetitorResults()).thenReturn(response);

        // Act
        ResponseEntity<List<CompetitorResponseHolder>> result = ipscCompetitorResultController.getAllCompetitorResults();

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

    @Test
    void testGetAllCompetitorResults_whenRecalculationIsRunning_thenPropagatesTheConflict() {
        // Arrange
        when(ipscCompetitorResultService.getAllCompetitorResults())
                .thenThrow(new RecalculationInProgressException("busy"));

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorResultController.getAllCompetitorResults());
    }

    @Test
    void testGetCompetitorResults_whenRecalculationIsRunning_thenPropagatesTheConflict() throws NonFatalException {
        // Arrange
        when(ipscCompetitorResultService.getCompetitorResults(1L))
                .thenThrow(new RecalculationInProgressException("busy"));

        // Act & Assert
        assertThrows(RecalculationInProgressException.class,
                () -> ipscCompetitorResultController.getCompetitorResults(1L));
    }

    // getCompetitorResults()
    @Test
    void testGetCompetitorResults_whenServiceSucceeds_thenReturns200WithServiceBody() throws NonFatalException {
        // Arrange
        CompetitorResponseHolder response = new CompetitorResponseHolder();
        when(ipscCompetitorResultService.getCompetitorResults(1L)).thenReturn(response);

        // Act
        ResponseEntity<CompetitorResponseHolder> result = ipscCompetitorResultController.getCompetitorResults(1L);

        // Assert
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertSame(response, result.getBody());
    }

}
