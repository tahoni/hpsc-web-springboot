package za.co.hpsc.web.models.ipsc.competitorlog.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.enums.CompetitorCategory;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.utils.NumberUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A persisted competitor log, as returned by {@code IpscCompetitorLogController}.
 *
 * <p>
 * Built from a {@link CompetitorLog} via {@link #CompetitorLogResponse(CompetitorLog)}.
 * </p>
 *
 * @see za.co.hpsc.web.controllers.IpscCompetitorLogController
 * @since 16.1.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CompetitorLogResponse {
    /** The competitor log's own identifier. */
    private Long competitorLogId;
    /** The identifier of the shooter log period the overall belongs to. */
    private Long shooterLogPeriodId;
    /** The identifier of the competitor the overall is for. */
    private Long competitorId;

    /**
     * The names the competitor is known by, each once: their first and last name, then their nickname and last name
     * if they have a nickname that differs.
     */
    private List<String> competitorNames = new ArrayList<>();
    /** The competitor's number, as assigned for competition, may be null. */
    private Integer competitorNumber;

    /** The competitor's category. */
    private CompetitorCategory competitorCategory;
    /** The division the competitor is ranked in. */
    private Division division;

    /** The competitor's overall rank in the log, if calculated. */
    private Integer rankInLog;
    /**
     * The competitor's overall percentage in the log, if calculated, formatted to
     * {@link IpscConstants#PERCENTAGE_SCALE} decimal places for display.
     */
    private String percentageInLog;
    /**
     * The identifiers of the matches the overall was calculated from, being the competitor's best matches in the log;
     * empty if it was calculated from none.
     */
    private List<Long> matchIds = new ArrayList<>();
    /** When the overall rank and percentage in the log were calculated, if they were. */
    private LocalDateTime dateCalculated;

    /**
     * Creates a response from a persisted competitor log.
     *
     * @param competitorLog the overall to convert. Must not be null and must have its shooter log period and
     *                          competitor set. Those lazily loaded associations, and its matches, are read here, so
     *                          call this while the persistence session is still open, or after fetch-joining them.
     * @since 16.1.0
     */
    public CompetitorLogResponse(CompetitorLog competitorLog) {
        this.competitorLogId = competitorLog.getId();
        this.shooterLogPeriodId = competitorLog.getShooterLogPeriod().getId();
        this.competitorId = competitorLog.getCompetitor().getId();

        Competitor competitor = competitorLog.getCompetitor();
        // A set keeps each name once, in order, when the nickname matches the first name or is absent
        Set<String> uniqueNames = new LinkedHashSet<>();
        uniqueNames.add(competitor.getFirstName() + " " + competitor.getLastName());
        if (competitor.getNickName() != null) {
            uniqueNames.add(competitor.getNickName() + " " + competitor.getLastName());
        }
        this.competitorNames = new ArrayList<>(uniqueNames);
        this.competitorNumber = competitor.getCompetitorNumber();

        this.competitorCategory = competitorLog.getCompetitorCategory();
        this.division = competitorLog.getDivision();

        this.rankInLog = competitorLog.getRankInLog();
        // Formatted for display only; an overall with no percentage yet stays null rather than reading 0.00
        this.percentageInLog = (competitorLog.getPercentageInLog() == null) ? null
                : NumberUtil.formatBigDecimal(competitorLog.getPercentageInLog(),
                IpscConstants.PERCENTAGE_SCALE);
        this.matchIds = (competitorLog.getMatches() == null) ? new ArrayList<>()
                : competitorLog.getMatches().stream().map(IpscMatch::getId).toList();
        this.dateCalculated = competitorLog.getDateCalculated();
    }
}
