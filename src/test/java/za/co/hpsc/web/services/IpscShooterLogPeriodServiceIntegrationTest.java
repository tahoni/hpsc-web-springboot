package za.co.hpsc.web.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Spring-context integration test for {@link IpscShooterLogPeriodService} - exercised through the interface type, with a
 * real Spring-wired {@code IpscShooterLogPeriodServiceImpl} bean backed by the H2 {@code test} profile database.
 */
@ActiveProfiles("test")
@EnableAutoConfiguration(excludeName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@SpringBootTest
@Transactional
class IpscShooterLogPeriodServiceIntegrationTest {

    @Autowired
    private IpscShooterLogPeriodService ipscShooterLogPeriodService;

    @Autowired
    private IpscMatchRepository ipscMatchRepository;

    @Autowired
    private CompetitorRepository competitorRepository;

    @Autowired
    private ShooterLogPeriodRepository shooterLogPeriodRepository;

    @Autowired
    private CompetitorLogRepository competitorLogRepository;

    // createShooterLogPeriod()
    @Test
    void testCreateShooterLogPeriod_whenRequestIsValid_thenPersistsTheLogWithItsMatches() {
        // Arrange
        IpscMatch first = createMatch("Match A");
        IpscMatch second = createMatch("Match B");
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(first.getId(), second.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(request);

        // Assert
        assertNotNull(response.getShooterLogPeriodId());
        assertEquals(List.of(first.getId(), second.getId()), response.getMatchIds());
        assertTrue(shooterLogPeriodRepository.existsByMatchesId(first.getId()));
    }

    @Test
    void testCreateShooterLogPeriod_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(999_999L));

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
    }

    @Test
    void testCreateShooterLogPeriod_whenAMatchIsOutsideTheDates_thenThrowsValidationException() {
        // Arrange
        IpscMatch match = createMatch("Match A", LocalDate.of(2026, 10, 1));
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30),
                List.of(match.getId()));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriod(request));
    }

    @Test
    void testCreateShooterLogPeriod_whenNoMatches_thenCreatesAnEmptyLog() {
        // Arrange
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.createShooterLogPeriod(request);

        // Assert
        assertNotNull(response.getShooterLogPeriodId());
        assertTrue(response.getMatchIds().isEmpty());
    }

    // deleteShooterLogPeriod()
    @Test
    void testDeleteShooterLogPeriod_whenLogHasOverallResults_thenThrowsValidationExceptionAndKeepsTheLog() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod();
        createCompetitorLog(shooterLogPeriod, createCompetitor("HPSC-SL-001"));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.deleteShooterLogPeriod(shooterLogPeriod.getId()));
        assertTrue(shooterLogPeriodRepository.existsById(shooterLogPeriod.getId()));
    }

    @Test
    void testDeleteShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.deleteShooterLogPeriod(999_999L));
    }

    @Test
    void testDeleteShooterLogPeriod_whenLogHasMatchesButNoOverallResults_thenDeletesItAndKeepsTheMatches() {
        // Arrange
        IpscMatch match = createMatch("Match A");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(match);

        // Act
        ipscShooterLogPeriodService.deleteShooterLogPeriod(shooterLogPeriod.getId());

        // Assert
        assertFalse(shooterLogPeriodRepository.existsById(shooterLogPeriod.getId()));
        assertTrue(ipscMatchRepository.existsById(match.getId()));
        assertFalse(shooterLogPeriodRepository.existsByMatchesId(match.getId()));
    }

    // getAllShooterLogPeriods()
    @Test
    void testGetAllShooterLogPeriods_whenLogsExist_thenOrdersThemByStartDate() {
        // Arrange
        ShooterLogPeriod later = createShooterLogPeriod(LocalDate.of(2090, 6, 1));
        ShooterLogPeriod earlier = createShooterLogPeriod(LocalDate.of(2090, 1, 1));

        // Act
        List<Long> ids = ipscShooterLogPeriodService.getAllShooterLogPeriods().stream()
                .map(ShooterLogPeriodResponse::getShooterLogPeriodId)
                .toList();

        // Assert
        assertTrue(ids.indexOf(earlier.getId()) < ids.indexOf(later.getId()));
    }

    // getShooterLogPeriod()
    @Test
    void testGetShooterLogPeriod_whenLogDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscShooterLogPeriodService.getShooterLogPeriod(999_999L));
    }

    @Test
    void testGetShooterLogPeriod_whenLogExists_thenReturnsItsMatchIds() {
        // Arrange
        IpscMatch match = createMatch("Match A");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(match);

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.getShooterLogPeriod(shooterLogPeriod.getId());

        // Assert
        assertEquals(List.of(match.getId()), response.getMatchIds());
    }

    // patchShooterLogPeriod()
    @Test
    void testPatchShooterLogPeriod_whenNewDatesLeaveAMatchOutside_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setStartDate(LocalDate.of(2026, 9, 20));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request));
    }

    @Test
    void testPatchShooterLogPeriod_whenOnlyMatchIdsProvided_thenReplacesTheMatchesAndKeepsTheDates() {
        // Arrange
        IpscMatch original = createMatch("Match A");
        IpscMatch replacement = createMatch("Match B");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(original);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setMatchIds(List.of(replacement.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request);

        // Assert
        assertEquals(List.of(replacement.getId()), response.getMatchIds());
        assertEquals(LocalDate.of(2026, 9, 1), response.getStartDate());
        assertFalse(shooterLogPeriodRepository.existsByMatchesId(original.getId()));
    }

    // updateShooterLogPeriod()
    @Test
    void testUpdateShooterLogPeriod_whenRequestIsValid_thenReplacesDatesAndMatches() {
        // Arrange
        IpscMatch original = createMatch("Match A");
        IpscMatch replacement = createMatch("Match B", LocalDate.of(2026, 10, 15));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(original);
        ShooterLogPeriodRequest request = new ShooterLogPeriodRequest(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31),
                List.of(replacement.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.updateShooterLogPeriod(shooterLogPeriod.getId(), request);

        // Assert
        assertEquals(LocalDate.of(2026, 10, 1), response.getStartDate());
        assertEquals(LocalDate.of(2026, 10, 31), response.getEndDate());
        assertEquals(List.of(replacement.getId()), response.getMatchIds());
    }

    // createShooterLogPeriods()
    @Test
    void testCreateShooterLogPeriods_whenRowsAreValidAndInvalid_thenCreatesTheValidOnesAndReportsTheRest()
            throws FatalException {
        // Arrange
        IpscMatch match = createMatch("Match A");
        IpscMatch lateMatch = createMatch("Match B", LocalDate.of(2026, 11, 14));
        int countBefore = shooterLogPeriodRepository.findAllWithMatches().size();
        String csvData = String.format("""
                StartDate,EndDate,MatchIds
                2026-09-01,2026-09-30,%d
                2026-09-01,2026-09-30,999999
                2026-09-01,2026-09-30,%d
                2026-10-01,2026-10-31,
                """, match.getId(), lateMatch.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        // Assert
        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        assertEquals(4, results.size());
        assertTrue(results.get(0).isSuccess());
        assertEquals(List.of(match.getId()), results.get(0).getShooterLogPeriod().getMatchIds());
        assertFalse(results.get(1).isSuccess());
        assertTrue(results.get(1).getMessage().contains("999999"));
        assertEquals("999999", results.get(1).getShooterLogPeriodRow().getMatchIds());
        assertFalse(results.get(2).isSuccess());
        assertFalse(results.get(2).getMessage().isBlank());
        assertTrue(results.get(3).isSuccess());
        assertEquals(countBefore + 2, shooterLogPeriodRepository.findAllWithMatches().size());
    }

    @Test
    void testCreateShooterLogPeriods_whenCsvIsBlank_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.createShooterLogPeriods("   "));
    }

    @Test
    void testPatchShooterLogPeriod_whenMatchesAreAdded_thenKeepsTheExistingOnesAndAddsTheNewOnce() {
        // Arrange
        IpscMatch existing = createMatch("Match A");
        IpscMatch added = createMatch("Match B", LocalDate.of(2026, 9, 20));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(existing);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(added.getId(), existing.getId(), added.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request);

        // Assert
        assertEquals(List.of(existing.getId(), added.getId()), response.getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriod_whenMatchesAreRemoved_thenDropsThemAndIgnoresOnesTheLogDoesNotCover() {
        // Arrange
        IpscMatch kept = createMatch("Match A");
        IpscMatch removed = createMatch("Match B");
        IpscMatch notCovered = createMatch("Match C");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(kept, removed);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setRemoveMatchIds(List.of(removed.getId(), notCovered.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request);

        // Assert
        assertEquals(List.of(kept.getId()), response.getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriod_whenMatchIdsAreReplacedAndAddedAndRemoved_thenAppliesThemInThatOrder() {
        // Arrange
        IpscMatch original = createMatch("Match A");
        IpscMatch replacement = createMatch("Match B");
        IpscMatch added = createMatch("Match C");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(original);
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setMatchIds(List.of(replacement.getId()));
        request.setAddMatchIds(List.of(added.getId()));
        request.setRemoveMatchIds(List.of(replacement.getId()));

        // Act
        ShooterLogPeriodResponse response = ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request);

        // Assert
        assertEquals(List.of(added.getId()), response.getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriod_whenAMatchIsBothAddedAndRemoved_thenThrowsValidationException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(7L));
        request.setRemoveMatchIds(List.of(7L));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request));
    }

    @Test
    void testPatchShooterLogPeriod_whenAnAddedMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(999_999L));

        // Act & Assert
        assertThrows(NonFatalException.class,
                () -> ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request));
    }

    @Test
    void testPatchShooterLogPeriod_whenAnAddedMatchIsOutsideTheLogsDates_thenThrowsValidationException() {
        // Arrange
        IpscMatch late = createMatch("Match B", LocalDate.of(2026, 11, 14));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        ShooterLogPeriodPatchRequest request = new ShooterLogPeriodPatchRequest();
        request.setAddMatchIds(List.of(late.getId()));

        // Act & Assert
        assertThrows(ValidationException.class,
                () -> ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriod.getId(), request));
    }

    // updateShooterLogPeriods()
    @Test
    void testUpdateShooterLogPeriods_whenRowsAreValidAndInvalid_thenReplacesTheValidOnesAndReportsTheRest()
            throws FatalException {
        // Arrange
        IpscMatch original = createMatch("Match A");
        IpscMatch replacement = createMatch("Match B", LocalDate.of(2026, 10, 12));
        ShooterLogPeriod first = createShooterLogPeriod(original);
        ShooterLogPeriod second = createShooterLogPeriod(original);
        String csvData = String.format("""
                ShooterLogPeriodId,StartDate,EndDate,MatchIds
                %d,2026-10-01,2026-10-31,%d
                999999,2026-10-01,2026-10-31,
                ,2026-10-01,2026-10-31,
                %d,2026-10-01,2026-10-31,999999
                %d,,2026-10-31,
                """, first.getId(), replacement.getId(), second.getId(), second.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.updateShooterLogPeriods(csvData);

        // Assert
        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        assertEquals(5, results.size());
        assertEquals(List.of(1, 2, 3, 4, 5), results.stream().map(ShooterLogPeriodBulkResponse::getRowNumber).toList());
        assertTrue(results.get(0).isSuccess());
        assertEquals(List.of(replacement.getId()), results.get(0).getShooterLogPeriod().getMatchIds());
        assertEquals(LocalDate.of(2026, 10, 1), results.get(0).getShooterLogPeriod().getStartDate());
        assertFalse(results.get(1).isSuccess());
        assertTrue(results.get(1).getMessage().contains("999999"));
        assertEquals("999999", results.get(1).getShooterLogPeriodRow().getShooterLogPeriodId());
        assertFalse(results.get(2).isSuccess());
        assertFalse(results.get(2).getMessage().isBlank());
        assertEquals("", results.get(2).getShooterLogPeriodRow().getShooterLogPeriodId());
        assertFalse(results.get(3).isSuccess());
        assertTrue(results.get(3).getMessage().contains("999999"));
        assertFalse(results.get(4).isSuccess());
        assertTrue(results.get(4).getMessage().contains("start date"));
        assertEquals(String.valueOf(second.getId()), results.get(4).getShooterLogPeriodRow().getShooterLogPeriodId());
        // The failed rows left the second log as it was
        assertEquals(List.of(original.getId()), ipscShooterLogPeriodService.getShooterLogPeriod(second.getId()).getMatchIds());
    }

    @Test
    void testUpdateShooterLogPeriods_whenMatchIdsAreEmpty_thenClearsTheLogsMatches() throws FatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        String csvData = String.format("ShooterLogPeriodId,StartDate,EndDate,MatchIds%n%d,2026-09-01,2026-09-30,%n",
                shooterLogPeriod.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.updateShooterLogPeriods(csvData);

        // Assert
        assertTrue(holder.getShooterLogPeriodResults().getFirst().isSuccess());
        assertTrue(ipscShooterLogPeriodService.getShooterLogPeriod(shooterLogPeriod.getId()).getMatchIds().isEmpty());
    }

    @Test
    void testUpdateShooterLogPeriods_whenCsvIsBlank_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.updateShooterLogPeriods("   "));
    }

    // patchShooterLogPeriods()
    @Test
    void testPatchShooterLogPeriods_whenColumnsAreEmpty_thenLeavesThoseFieldsUnchanged() throws FatalException {
        // Arrange
        IpscMatch match = createMatch("Match A");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(match);
        String csvData = String.format("""
                ShooterLogPeriodId,StartDate,EndDate,MatchIds
                %d,,2026-10-15,
                """, shooterLogPeriod.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        ShooterLogPeriodBulkResponse result = holder.getShooterLogPeriodResults().getFirst();
        assertTrue(result.isSuccess());
        assertEquals(LocalDate.of(2026, 9, 1), result.getShooterLogPeriod().getStartDate());
        assertEquals(LocalDate.of(2026, 10, 15), result.getShooterLogPeriod().getEndDate());
        assertEquals(List.of(match.getId()), result.getShooterLogPeriod().getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriods_whenMatchIdsAreGiven_thenReplacesTheLogsMatches() throws FatalException {
        // Arrange
        IpscMatch replacement = createMatch("Match B");
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        String csvData = String.format("ShooterLogPeriodId,MatchIds%n%d,%d%n", shooterLogPeriod.getId(), replacement.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        assertEquals(List.of(replacement.getId()), holder.getShooterLogPeriodResults().getFirst().getShooterLogPeriod().getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriods_whenRowsAreInvalid_thenReportsEachOne() throws FatalException {
        // Arrange
        IpscMatch lateMatch = createMatch("Match A", LocalDate.of(2026, 11, 14));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match B"));
        // A separate log, as the failed row before it leaves the first one's dates changed in this test's session
        ShooterLogPeriod otherLog = createShooterLogPeriod(createMatch("Match C"));
        String csvData = String.format("""
                ShooterLogPeriodId,StartDate,EndDate,MatchIds
                999999,2026-09-02,,
                ,2026-09-02,,
                %d,2026-10-31,2026-10-01,
                %d,,,%d
                """, shooterLogPeriod.getId(), otherLog.getId(), lateMatch.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        assertEquals(4, results.size());
        assertTrue(results.stream().noneMatch(ShooterLogPeriodBulkResponse::isSuccess));
        assertTrue(results.get(0).getMessage().contains("999999"));
        assertTrue(results.get(1).getMessage().contains("required"));
        assertTrue(results.get(2).getMessage().contains("end date"));
        assertTrue(results.get(3).getMessage().contains("outside the shooter log period's dates"));
    }

    @Test
    void testPatchShooterLogPeriods_whenAddAndRemoveMatchIdsAreGiven_thenAddsAndRemovesThem() throws FatalException {
        // Arrange
        IpscMatch kept = createMatch("Match A");
        IpscMatch removed = createMatch("Match B");
        IpscMatch added = createMatch("Match C", LocalDate.of(2026, 9, 20));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(kept, removed);
        String csvData = String.format("ShooterLogPeriodId,AddMatchIds,RemoveMatchIds%n%d,%d,%d%n",
                shooterLogPeriod.getId(), added.getId(), removed.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        ShooterLogPeriodBulkResponse result = holder.getShooterLogPeriodResults().getFirst();
        assertTrue(result.isSuccess());
        assertEquals(List.of(kept.getId(), added.getId()), result.getShooterLogPeriod().getMatchIds());
    }

    @Test
    void testPatchShooterLogPeriods_whenAMatchIsBothAddedAndRemoved_thenReportsTheRowWithItsValues() throws FatalException {
        // Arrange
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(createMatch("Match A"));
        String csvData = String.format("ShooterLogPeriodId,AddMatchIds,RemoveMatchIds%n%d,7;8,8;9%n", shooterLogPeriod.getId());

        // Act
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        // Assert
        ShooterLogPeriodBulkResponse result = holder.getShooterLogPeriodResults().getFirst();
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("both added and removed"));
        assertEquals("7;8", result.getShooterLogPeriodRow().getAddMatchIds());
        assertEquals("8;9", result.getShooterLogPeriodRow().getRemoveMatchIds());
    }

    @Test
    void testPatchShooterLogPeriods_whenCsvIsBlank_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscShooterLogPeriodService.patchShooterLogPeriods("   "));
    }

    // Helpers
    private Competitor createCompetitor(String clubNumber) {
        Competitor competitor = new Competitor();
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor.setClubNumber(clubNumber);
        return competitorRepository.save(competitor);
    }

    private IpscMatch createMatch(String name) {
        return createMatch(name, LocalDate.of(2026, 9, 12));
    }

    private IpscMatch createMatch(String name, LocalDate date) {
        IpscMatch match = new IpscMatch();
        match.setName(name);
        match.setScheduledDate(date.atStartOfDay());
        return ipscMatchRepository.save(match);
    }

    private ShooterLogPeriod createShooterLogPeriod(IpscMatch... matches) {
        return createShooterLogPeriod(LocalDate.of(2026, 9, 1), matches);
    }

    private ShooterLogPeriod createShooterLogPeriod(LocalDate startDate, IpscMatch... matches) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setStartDate(startDate);
        shooterLogPeriod.setEndDate(startDate.plusDays(29));
        shooterLogPeriod.setMatches(new java.util.ArrayList<>(List.of(matches)));
        return shooterLogPeriodRepository.saveAndFlush(shooterLogPeriod);
    }

    private void createCompetitorLog(ShooterLogPeriod shooterLogPeriod, Competitor competitor) {
        CompetitorLog overall = new CompetitorLog();
        overall.setShooterLogPeriod(shooterLogPeriod);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        competitorLogRepository.saveAndFlush(overall);
    }
}
