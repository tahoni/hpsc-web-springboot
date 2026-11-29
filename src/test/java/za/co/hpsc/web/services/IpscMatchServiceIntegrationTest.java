package za.co.hpsc.web.services;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.Club;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.enums.ClubIdentifier;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.enums.PowerFactor;
import za.co.hpsc.web.enums.MatchCategory;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.match.request.MatchPatchRequest;
import za.co.hpsc.web.models.ipsc.match.request.MatchRequest;
import za.co.hpsc.web.models.ipsc.match.response.MatchBulkResponse;
import za.co.hpsc.web.models.ipsc.match.response.MatchBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.match.response.MatchResponse;
import za.co.hpsc.web.repositories.ClubRepository;
import za.co.hpsc.web.repositories.CompetitorRepository;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Spring-context integration test for {@link IpscMatchService} - exercised through the
 * interface type, with a real Spring-wired {@code IpscMatchServiceImpl} bean backed by the
 * H2 {@code test} profile database. Unlike {@code AwardService}/{@code ImageService}, this
 * target genuinely depends on the datasource and JPA, so those auto-configurations are kept.
 */
@Slf4j
@ActiveProfiles("test")
@EnableAutoConfiguration(excludeName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@SpringBootTest
@Transactional
class IpscMatchServiceIntegrationTest {

    @Autowired
    private IpscMatchService ipscMatchService;

    @Autowired
    private ClubRepository clubRepository;

    @Autowired
    private CompetitorRepository competitorRepository;

    @Autowired
    private IpscMatchRepository ipscMatchRepository;

    @Autowired
    private MatchCompetitorRepository matchCompetitorRepository;

    @Autowired
    private ShooterLogPeriodRepository shooterLogPeriodRepository;

    // createMatch()
    @Test
    void testCreateMatch_whenRequestIsNull_thenThrowsValidationException() {
        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(null));
    }

    @Test
    void testCreateMatch_whenMatchNameIsMissing_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchName(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenMatchDateIsMissing_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchDate(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenClubIsBlank_thenDefaultsToDefaultMatchClub() {
        // Arrange
        createClub("Eufees Clubs", IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("  ");

        // Act
        MatchResponse response = assertDoesNotThrow(() -> ipscMatchService.createMatch(request));

        // Assert
        assertEquals(IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER, response.getClub());
    }

    @Test
    void testCreateMatch_whenClubIsMissing_thenDefaultsToDefaultMatchClub() {
        // Arrange
        createClub("Eufees Clubs", IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER);
        MatchRequest request = validRequest(null);

        // Act
        MatchResponse response = assertDoesNotThrow(() -> ipscMatchService.createMatch(request));

        // Assert
        assertEquals(IpscConstants.DEFAULT_MATCH_CLUB_IDENTIFIER, response.getClub());
    }

    @Test
    void testCreateMatch_whenClubIsMissingAndDefaultClubDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        MatchRequest request = validRequest(null);

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenMatchFirearmTypeIsMissing_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchFirearmType(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenMatchCategoryIsMissing_thenDefaultsToDefaultMatchCategory() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchCategory(null);

        // Act
        MatchResponse response = assertDoesNotThrow(() -> ipscMatchService.createMatch(request));

        // Assert
        assertEquals(IpscConstants.DEFAULT_MATCH_CATEGORY, response.getMatchCategory());
    }

    @Test
    void testCreateMatch_whenMatchFirearmTypeIsUnrecognised_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchFirearmType("Not A Firearm Type");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenMatchCategoryIsUnrecognised_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        request.setMatchCategory("Not A Category");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenClubIsUnknown_thenThrowsValidationException() {
        // Arrange
        MatchRequest request = validRequest("No Such Club");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.createMatch(request));
    }

    @Test
    void testCreateMatch_whenRequestIsValid_thenPersistsMatch() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");

        // Act
        MatchResponse response = assertDoesNotThrow(() -> ipscMatchService.createMatch(request));

        // Assert
        assertNotNull(response.getMatchId());
        assertEquals("Club Championship", response.getMatchName());
        assertEquals(LocalDate.of(2026, 9, 12), response.getMatchDate());
        assertEquals(IpscConstants.HOME_CLUB_IDENTIFIER, response.getClub());
        assertEquals(FirearmType.HANDGUN, response.getMatchFirearmType());
        assertEquals(MatchCategory.CLUB_SHOOT, response.getMatchCategory());
        assertEquals(LocalTime.of(8, 0), response.getStartTime());
        assertEquals(LocalTime.of(17, 0), response.getEndTime());
        assertEquals("https://example.com/matches/1", response.getUrl());
    }

    // deleteMatch()
    @Test
    void testDeleteMatch_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscMatchService.deleteMatch(999L));
    }

    @Test
    void testDeleteMatch_whenMatchHasNoDependents_thenDeletesMatch() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        MatchResponse created = ipscMatchService.createMatch(request);

        // Act
        assertDoesNotThrow(() -> ipscMatchService.deleteMatch(created.getMatchId()));

        // Assert
        assertFalse(ipscMatchRepository.existsById(created.getMatchId()));
        assertThrows(NonFatalException.class, () -> ipscMatchService.getMatch(created.getMatchId()));
    }

    @Test
    void testDeleteMatch_whenMatchHasCompetitorResults_thenThrowsValidationExceptionAndKeepsMatch() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        recordCompetitorResult(created.getMatchId());

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.deleteMatch(created.getMatchId()));
        assertTrue(ipscMatchRepository.existsById(created.getMatchId()));
    }

    // getMatch()
    @Test
    void testGetMatch_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscMatchService.getMatch(999L));
    }

    @Test
    void testGetMatch_whenMatchExists_thenReturnsMatch() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");
        MatchResponse created = ipscMatchService.createMatch(request);

        // Act
        MatchResponse fetched = assertDoesNotThrow(() -> ipscMatchService.getMatch(created.getMatchId()));

        // Assert
        assertEquals(created.getMatchId(), fetched.getMatchId());
        assertEquals("Club Championship", fetched.getMatchName());
        assertEquals(LocalTime.of(8, 0), fetched.getStartTime());
        assertEquals(LocalTime.of(17, 0), fetched.getEndTime());
        assertEquals("https://example.com/matches/1", fetched.getUrl());
    }

    // getAllMatches()
    @Test
    void testGetAllMatches_whenCalled_thenReturnsOneResponsePerStoredMatch() {
        // Act
        List<MatchResponse> matches = ipscMatchService.getAllMatches();

        // Assert
        assertEquals(ipscMatchRepository.count(), matches.size());
    }

    @Test
    void testGetAllMatches_whenMatchesExist_thenReturnsAll() {
        // Arrange
        int countBefore = ipscMatchService.getAllMatches().size();
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest firstRequest = validRequest("Test Club");
        MatchResponse first = ipscMatchService.createMatch(firstRequest);

        MatchRequest secondRequest = validRequest("Test Club");
        secondRequest.setMatchName("Second Match");
        MatchResponse second = ipscMatchService.createMatch(secondRequest);

        // Act
        List<MatchResponse> matches = ipscMatchService.getAllMatches();

        // Assert
        assertEquals(countBefore + 2, matches.size());
        assertTrue(matches.stream().anyMatch(match -> match.getMatchId().equals(first.getMatchId())));
        assertTrue(matches.stream().anyMatch(match -> match.getMatchId().equals(second.getMatchId())));
    }

    // patchMatch()
    @Test
    void testPatchMatch_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        MatchPatchRequest request = new MatchPatchRequest();
        request.setMatchName("Renamed");

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscMatchService.patchMatch(999L, request));
    }

    @Test
    void testPatchMatch_whenOnlyMatchNameIsProvided_thenOnlyMatchNameChanges() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setMatchName("Renamed Championship");

        // Act
        MatchResponse patched = assertDoesNotThrow(() -> ipscMatchService.patchMatch(created.getMatchId(), patch));

        // Assert
        assertEquals("Renamed Championship", patched.getMatchName());
        assertEquals(LocalDate.of(2026, 9, 12), patched.getMatchDate());
        assertEquals(IpscConstants.HOME_CLUB_IDENTIFIER, patched.getClub());
        assertEquals(FirearmType.HANDGUN, patched.getMatchFirearmType());
        assertEquals(MatchCategory.CLUB_SHOOT, patched.getMatchCategory());
    }

    @Test
    void testPatchMatch_whenStartAndEndTimeAreProvided_thenStartAndEndTimeChange() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        LocalTime newStartTime = LocalTime.of(9, 30);
        LocalTime newEndTime = LocalTime.of(18, 30);
        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setStartTime(newStartTime);
        patch.setEndTime(newEndTime);

        // Act
        MatchResponse patched = assertDoesNotThrow(() -> ipscMatchService.patchMatch(created.getMatchId(), patch));

        // Assert
        assertEquals(newStartTime, patched.getStartTime());
        assertEquals(newEndTime, patched.getEndTime());
        assertEquals("Club Championship", patched.getMatchName());
    }

    @Test
    void testPatchMatch_whenUrlIsProvided_thenUrlChanges() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setUrl("https://example.com/matches/updated");

        // Act
        MatchResponse patched = assertDoesNotThrow(() -> ipscMatchService.patchMatch(created.getMatchId(), patch));

        // Assert
        assertEquals("https://example.com/matches/updated", patched.getUrl());
        assertEquals("Club Championship", patched.getMatchName());
    }

    @Test
    void testPatchMatch_whenClubIsUnknown_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setClub("No Such Club");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.patchMatch(created.getMatchId(), patch));
    }

    @Test
    void testPatchMatch_whenMatchFirearmTypeIsUnrecognised_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setMatchFirearmType("Not A Firearm Type");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.patchMatch(created.getMatchId(), patch));
    }

    // updateMatch()
    @Test
    void testUpdateMatch_whenMatchDoesNotExist_thenThrowsNonFatalException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchRequest request = validRequest("Test Club");

        // Act & Assert
        assertThrows(NonFatalException.class, () -> ipscMatchService.updateMatch(999L, request));
    }

    @Test
    void testUpdateMatch_whenMatchNameIsMissing_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        MatchRequest request = validRequest("Test Club");
        request.setMatchName(null);

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.updateMatch(created.getMatchId(), request));
    }

    @Test
    void testUpdateMatch_whenClubIsUnknown_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        MatchRequest request = validRequest("No Such Club");

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.updateMatch(created.getMatchId(), request));
    }

    @Test
    void testUpdateMatch_whenRequestIsValid_thenReplacesAllFields() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        createClub("Other Club", ClubIdentifier.SOSC);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));

        MatchRequest replacement = new MatchRequest();
        replacement.setMatchName("Different Match");
        replacement.setMatchDate(LocalDate.of(2027, 1, 1));
        replacement.setClub("Other Club");
        replacement.setMatchFirearmType(FirearmType.RIFLE.toString());
        replacement.setMatchCategory(MatchCategory.LEAGUE.toString());
        replacement.setStartTime(LocalTime.of(10, 0));
        replacement.setEndTime(LocalTime.of(16, 0));
        replacement.setUrl("https://example.com/matches/different");

        // Act
        MatchResponse updated = assertDoesNotThrow(() -> ipscMatchService.updateMatch(created.getMatchId(), replacement));

        // Assert
        assertEquals(created.getMatchId(), updated.getMatchId());
        assertEquals("Different Match", updated.getMatchName());
        assertEquals(LocalDate.of(2027, 1, 1), updated.getMatchDate());
        assertEquals(ClubIdentifier.SOSC, updated.getClub());
        assertEquals(FirearmType.RIFLE, updated.getMatchFirearmType());
        assertEquals(MatchCategory.LEAGUE, updated.getMatchCategory());
        assertEquals(LocalTime.of(10, 0), updated.getStartTime());
        assertEquals(LocalTime.of(16, 0), updated.getEndTime());
        assertEquals("https://example.com/matches/different", updated.getUrl());
    }

    // Without a surrounding transaction
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testMatchLifecycle_whenNoTransactionIsActive_thenEachWriteIsCommittedAndReadableAfterwards() {
        // Each service call below runs without this test's usual rolled-back transaction, so every
        // write must be committed by TransactionService and every read must work on its own.
        Long matchId = null;
        try {
            // Arrange
            createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
            MatchRequest request = validRequest("Test Club");

            // Act & Assert - create, then read back in a separate call
            matchId = ipscMatchService.createMatch(request).getMatchId();
            MatchResponse fetched = ipscMatchService.getMatch(matchId);
            assertEquals(IpscConstants.HOME_CLUB_IDENTIFIER, fetched.getClub());

            // Act & Assert - replace
            MatchRequest update = validRequest("Test Club");
            update.setMatchName("Replaced Championship");
            ipscMatchService.updateMatch(matchId, update);
            assertEquals("Replaced Championship", ipscMatchService.getMatch(matchId).getMatchName());

            // Act & Assert - patch
            MatchPatchRequest patch = new MatchPatchRequest();
            patch.setMatchName("Patched Championship");
            ipscMatchService.patchMatch(matchId, patch);
            assertEquals("Patched Championship", ipscMatchService.getMatch(matchId).getMatchName());

            // Act & Assert - delete
            ipscMatchService.deleteMatch(matchId);
            assertFalse(ipscMatchRepository.existsById(matchId));
            matchId = null;
        } finally {
            if (matchId != null) {
                ipscMatchService.deleteMatch(matchId);
            }
            clubRepository.findByName("Test Club").ifPresent(clubRepository::delete);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void testCreateMatches_whenNoTransactionIsActiveAndARowIsInvalid_thenOnlyTheValidRowsAreCommitted() {
        List<Long> createdIds = List.of();
        try {
            // Arrange
            createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
            String csvData = """
                    MatchDate,MatchName,Club,MatchFirearmType,MatchCategory,StartTime,EndTime,Url
                    2026-09-12,First Match,Test Club,%1$s,%2$s,,,
                    2026-09-13,Second Match,No Such Club,%1$s,%2$s,,,
                    """.formatted(FirearmType.HANDGUN, MatchCategory.CLUB_SHOOT);

            // Act
            MatchBulkResponseHolder holder = assertDoesNotThrow(() -> ipscMatchService.createMatches(csvData));
            createdIds = holder.getMatches().stream().map(MatchResponse::getMatchId).toList();

            // Assert
            assertEquals(List.of(true, false),
                    holder.getResults().stream().map(MatchBulkResponse::isSuccess).toList());
            assertEquals(1, createdIds.size());
            assertEquals("First Match", ipscMatchService.getMatch(createdIds.getFirst()).getMatchName());
            assertTrue(ipscMatchService.getAllMatches().stream()
                    .noneMatch(match -> "Second Match".equals(match.getMatchName())));
            assertEquals("No Such Club", holder.getResults().get(1).getMatchRow().getClub());
        } finally {
            createdIds.forEach(ipscMatchService::deleteMatch);
            clubRepository.findByName("Test Club").ifPresent(clubRepository::delete);
        }
    }

    // Rescheduling a match covered by a shooter log period
    @Test
    void testPatchMatch_whenRescheduledOutsideACoveringShooterLogPeriod_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        ShooterLogPeriod shooterLogPeriod = createShooterLogPeriod(created.getMatchId(), LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 30));
        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setMatchDate(LocalDate.of(2026, 10, 5));

        // Act & Assert
        ValidationException exception = assertThrows(ValidationException.class,
                () -> ipscMatchService.patchMatch(created.getMatchId(), patch));
        assertTrue(exception.getMessage().contains(String.valueOf(shooterLogPeriod.getId())));
    }

    @Test
    void testUpdateMatch_whenRescheduledOutsideACoveringShooterLogPeriod_thenThrowsValidationException() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        createShooterLogPeriod(created.getMatchId(), LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        MatchRequest replacement = validRequest("Test Club");
        replacement.setMatchDate(LocalDate.of(2026, 8, 31));

        // Act & Assert
        assertThrows(ValidationException.class, () -> ipscMatchService.updateMatch(created.getMatchId(), replacement));
    }

    @Test
    void testPatchMatch_whenRescheduledWithinACoveringShooterLogPeriod_thenChangesTheDate() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        createShooterLogPeriod(created.getMatchId(), LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setMatchDate(LocalDate.of(2026, 9, 30));

        // Act
        MatchResponse patched = assertDoesNotThrow(() -> ipscMatchService.patchMatch(created.getMatchId(), patch));

        // Assert
        assertEquals(LocalDate.of(2026, 9, 30), patched.getMatchDate());
    }

    @Test
    void testPatchMatch_whenMatchWasAlreadyOutsideItsLogAndTheDateIsUnchanged_thenStillAllowsOtherEdits() {
        // Arrange
        createClub("Test Club", IpscConstants.HOME_CLUB_IDENTIFIER);
        MatchResponse created = ipscMatchService.createMatch(validRequest("Test Club"));
        createShooterLogPeriod(created.getMatchId(), LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        IpscMatch stored = ipscMatchRepository.findById(created.getMatchId()).orElseThrow();
        stored.setScheduledDate(LocalDate.of(2026, 10, 5).atStartOfDay());
        ipscMatchRepository.saveAndFlush(stored);
        MatchPatchRequest patch = new MatchPatchRequest();
        patch.setMatchName("Renamed Match");

        // Act
        MatchResponse patched = assertDoesNotThrow(() -> ipscMatchService.patchMatch(created.getMatchId(), patch));

        // Assert
        assertEquals("Renamed Match", patched.getMatchName());
    }

    // Helpers
    private ShooterLogPeriod createShooterLogPeriod(Long matchId, LocalDate startDate, LocalDate endDate) {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setStartDate(startDate);
        shooterLogPeriod.setEndDate(endDate);
        shooterLogPeriod.setMatches(new ArrayList<>(List.of(ipscMatchRepository.findById(matchId).orElseThrow())));
        return shooterLogPeriodRepository.saveAndFlush(shooterLogPeriod);
    }

    private void createClub(String name, ClubIdentifier identifier) {
        Club club = new Club();
        club.setName(name);
        club.setIdentifier(identifier);
        clubRepository.save(club);
    }

    private MatchRequest validRequest(String club) {
        MatchRequest request = new MatchRequest();
        request.setMatchName("Club Championship");
        request.setMatchDate(LocalDate.of(2026, 9, 12));
        request.setStartTime(LocalTime.of(8, 0));
        request.setEndTime(LocalTime.of(17, 0));
        request.setClub(club);
        request.setMatchFirearmType(FirearmType.HANDGUN.toString());
        request.setMatchCategory(MatchCategory.CLUB_SHOOT.toString());
        request.setUrl("https://example.com/matches/1");
        return request;
    }

    private void recordCompetitorResult(Long matchId) {
        Competitor competitor = new Competitor();
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        competitor = competitorRepository.save(competitor);

        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setCompetitor(competitor);
        matchCompetitor.setMatch(ipscMatchRepository.findById(matchId).orElseThrow());
        matchCompetitor.setCompetitorCategory(CompetitorCategory.NONE);
        matchCompetitor.setFirearmType(FirearmType.HANDGUN);
        matchCompetitor.setDivision(Division.OPEN);
        matchCompetitor.setPowerFactor(PowerFactor.MAJOR);
        matchCompetitorRepository.save(matchCompetitor);
    }
}
