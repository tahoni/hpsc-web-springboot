package za.co.hpsc.web.models.ipsc.competitorlog.response;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * A container class linking one shooter log period with the {@link CompetitorLogResponse}s of all the competitors
 * in it.
 *
 * @see za.co.hpsc.web.controllers.IpscCompetitorLogController
 * @since 16.1.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CompetitorLogResponseHolder {
    /** The shooter log period the overall results belong to. */
    @NotNull
    private ShooterLogPeriodResponse shooterLogPeriod;
    /** The overall results of the competitors in the shooter log period; empty if none has been calculated. */
    @NotNull
    private List<CompetitorLogResponse> competitorLogResults = new ArrayList<>();
}
