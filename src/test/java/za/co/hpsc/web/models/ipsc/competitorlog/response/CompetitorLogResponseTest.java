package za.co.hpsc.web.models.ipsc.competitorlog.response;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitorLogResponseTest {

    // CompetitorLogResponse(CompetitorLog)
    @Test
    void testConstructor_whenOverallHasMatches_thenListsTheirIdsInOrder() {
        // Arrange
        CompetitorLog overall = overall();
        overall.setMatches(List.of(match(12L), match(10L), match(11L)));

        // Act
        CompetitorLogResponse response = new CompetitorLogResponse(overall);

        // Assert
        assertEquals(List.of(12L, 10L, 11L), response.getMatchIds());
    }

    @Test
    void testConstructor_whenOverallHasNoMatches_thenMatchIdsIsEmpty() {
        // Arrange
        CompetitorLog overall = overall();
        overall.setMatches(new ArrayList<>());

        // Act
        CompetitorLogResponse response = new CompetitorLogResponse(overall);

        // Assert
        assertTrue(response.getMatchIds().isEmpty());
    }

    @Test
    void testConstructor_whenOverallsMatchesWereNotSet_thenMatchIdsIsEmpty() {
        // Arrange
        CompetitorLog overall = overall();
        overall.setMatches(null);

        // Act
        CompetitorLogResponse response = new CompetitorLogResponse(overall);

        // Assert
        assertTrue(response.getMatchIds().isEmpty());
    }

    @Test
    void testConstructor_whenOverallHasMatches_thenOtherFieldsAreStillMapped() {
        // Arrange
        CompetitorLog overall = overall();
        overall.setMatches(List.of(match(10L)));

        // Act
        CompetitorLogResponse response = new CompetitorLogResponse(overall);

        // Assert
        assertEquals(50L, response.getCompetitorLogId());
        assertEquals(1L, response.getShooterLogPeriodId());
        assertEquals(5L, response.getCompetitorId());
        assertEquals(Division.OPEN, response.getDivision());
    }

    // JSON serialisation
    @Test
    void testSerialisation_whenResponseHasMatchIds_thenMatchIdsIsAJsonArrayOfIds() {
        // Arrange
        CompetitorLogResponse response = new CompetitorLogResponse(overall());
        response.setMatchIds(List.of(10L, 11L));

        // Act
        JsonNode json = JsonMapper.builder().findAndAddModules().build().valueToTree(response);

        // Assert
        JsonNode matchIds = json.get("matchIds");
        assertTrue(matchIds.isArray());
        assertEquals(2, matchIds.size());
        assertEquals(10L, matchIds.get(0).asLong());
        assertEquals(11L, matchIds.get(1).asLong());
    }

    // Helpers
    private IpscMatch match(Long id) {
        IpscMatch match = new IpscMatch();
        match.setId(id);
        return match;
    }

    private CompetitorLog overall() {
        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        shooterLogPeriod.setId(1L);
        Competitor competitor = new Competitor();
        competitor.setId(5L);
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");

        CompetitorLog overall = new CompetitorLog();
        overall.setId(50L);
        overall.setShooterLogPeriod(shooterLogPeriod);
        overall.setCompetitor(competitor);
        overall.setCompetitorCategory(CompetitorCategory.NONE);
        overall.setDivision(Division.OPEN);
        return overall;
    }
}
