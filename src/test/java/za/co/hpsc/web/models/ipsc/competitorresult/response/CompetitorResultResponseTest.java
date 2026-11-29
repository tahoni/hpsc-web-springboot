package za.co.hpsc.web.models.ipsc.competitorresult.response;

import org.junit.jupiter.api.Test;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.CompetitorResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CompetitorResultResponseTest {

    // CompetitorResultResponse(CompetitorResult)
    @Test
    void testConstructor_whenPercentageInLogIsSet_thenFormatsItForDisplay() {
        // Arrange
        CompetitorResult competitorResult = competitorResult();
        competitorResult.setPercentageInLog(new BigDecimal("93.5"));

        // Act
        CompetitorResultResponse response = new CompetitorResultResponse(competitorResult);

        // Assert
        assertEquals("93.50", response.getPercentageInLog());
    }

    @Test
    void testConstructor_whenPercentageInLogIsNotCalculatedYet_thenLeavesItNull() {
        // Arrange
        CompetitorResult competitorResult = competitorResult();
        competitorResult.setPercentageInLog(null);

        // Act
        CompetitorResultResponse response = new CompetitorResultResponse(competitorResult);

        // Assert
        assertNull(response.getPercentageInLog());
    }

    // Helpers
    private CompetitorResult competitorResult() {
        IpscMatch match = new IpscMatch();
        match.setId(1L);
        Competitor competitor = new Competitor();
        competitor.setId(2L);
        competitor.setFirstName("Jane");
        competitor.setLastName("Doe");
        MatchCompetitor matchCompetitor = new MatchCompetitor();
        matchCompetitor.setId(3L);

        CompetitorResult competitorResult = new CompetitorResult();
        competitorResult.setId(4L);
        competitorResult.setMatch(match);
        competitorResult.setCompetitor(competitor);
        competitorResult.setMatchCompetitor(matchCompetitor);
        return competitorResult;
    }
}
