package za.co.hpsc.web.models.ipsc.competitorresult.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.domain.IpscMatch;

import java.time.LocalDateTime;

/**
 * The match that a set of {@link CompetitorResultResponse}s were shot in, as returned by
 * {@code IpscCompetitorResultController}.
 *
 * @see CompetitorResponseHolder
 * @since 15.0.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CompetitorMatchResultResponse {
    /** The identifier of the match. */
    private Long matchId;
    /** The name of the match. */
    private String matchName;
    /** The date and time the match was scheduled for. */
    private LocalDateTime matchDate;

    /**
     * Creates a match description from a persisted match.
     *
     * @param match the match to convert. Must not be null.
     * @since 15.0.0
     */
    public CompetitorMatchResultResponse(IpscMatch match) {
        this.matchId = match.getId();
        this.matchName = match.getName();
        this.matchDate = match.getScheduledDate();
    }
}
