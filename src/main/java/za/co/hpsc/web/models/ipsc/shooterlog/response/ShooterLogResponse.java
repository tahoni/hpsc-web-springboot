package za.co.hpsc.web.models.ipsc.shooterlog.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLog;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A persisted shooter log, as returned by {@code IpscShooterLogController}'s CRUD endpoints and by
 * {@code IpscShooterLogOverallController}, which links it to its overall results.
 *
 * @see za.co.hpsc.web.models.ipsc.shooterlogoverall.response.ShooterLogOverallResponseHolder
 * @since 16.1.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ShooterLogResponse {
    /** The identifier of the shooter log. */
    private Long shooterLogId;
    /** The date the shooter log starts on, may be null. */
    private LocalDate startDate;
    /** The date the shooter log ends on, may be null. */
    private LocalDate endDate;
    /** The identifiers of the matches the shooter log covers; empty if it covers none. */
    private List<Long> matchIds = new ArrayList<>();
    /** The number of a competitor's best matches that count towards an overall, or null if the default applies. */
    private Integer bestMatchesCount;

    /**
     * Creates a shooter log description from a persisted shooter log.
     *
     * @param shooterLog the shooter log to convert. Must not be null. Its lazily loaded matches are read here, so
     *                   call this after fetch-joining them or while the persistence session is still open.
     * @since 16.1.0
     */
    public ShooterLogResponse(ShooterLog shooterLog) {
        this.shooterLogId = shooterLog.getId();
        this.startDate = shooterLog.getStartDate();
        this.endDate = shooterLog.getEndDate();
        this.bestMatchesCount = shooterLog.getBestMatchesCount();
        this.matchIds = (shooterLog.getMatches() == null) ? new ArrayList<>()
                : shooterLog.getMatches().stream().map(IpscMatch::getId).toList();
    }
}
