package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A persisted shooter log period, as returned by {@code IpscShooterLogPeriodController}'s CRUD endpoints and by
 * {@code IpscCompetitorLogController}, which links it to its overall results.
 *
 * @see za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder
 * @since 16.1.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ShooterLogPeriodResponse {
    /** The identifier of the shooter log period. */
    private Long shooterLogPeriodId;
    /** The date the shooter log period starts on, may be null. */
    private LocalDate startDate;
    /** The date the shooter log period ends on, may be null. */
    private LocalDate endDate;
    /** The identifiers of the matches the shooter log period covers; empty if it covers none. */
    private List<Long> matchIds = new ArrayList<>();
    /** The number of a competitor's best matches that count towards an overall, or null if the default applies. */
    private Integer bestMatchesCount;

    /**
     * Creates a shooter log period description from a persisted shooter log period.
     *
     * @param shooterLogPeriod the shooter log period to convert. Must not be null. Its lazily loaded matches are read here, so
     *                   call this after fetch-joining them or while the persistence session is still open.
     * @since 16.1.0
     */
    public ShooterLogPeriodResponse(ShooterLogPeriod shooterLogPeriod) {
        this.shooterLogPeriodId = shooterLogPeriod.getId();
        this.startDate = shooterLogPeriod.getStartDate();
        this.endDate = shooterLogPeriod.getEndDate();
        this.bestMatchesCount = shooterLogPeriod.getBestMatchesCount();
        this.matchIds = (shooterLogPeriod.getMatches() == null) ? new ArrayList<>()
                : shooterLogPeriod.getMatches().stream().map(IpscMatch::getId).toList();
    }
}
