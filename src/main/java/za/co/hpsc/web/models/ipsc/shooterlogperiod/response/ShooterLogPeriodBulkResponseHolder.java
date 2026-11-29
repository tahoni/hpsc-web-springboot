package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * A container class holding the {@link ShooterLogPeriodBulkResponse}s of a bulk shooter log period import, one per imported row,
 * each recording whether that row succeeded.
 *
 * @see ShooterLogPeriodBulkResponse
 * @since 16.3.0
 */
@Getter
@Setter
@AllArgsConstructor
public class ShooterLogPeriodBulkResponseHolder {
    /** The result of each imported shooter log period, in the same order as the import. */
    @NotNull
    private List<ShooterLogPeriodBulkResponse> shooterLogPeriodResults;
}
