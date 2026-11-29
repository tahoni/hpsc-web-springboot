package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

/**
 * The outcome of importing a single shooter log period in a bulk import: which row it was, whether it succeeded, a
 * message describing the outcome, and the {@link ShooterLogPeriodResponse} it relates to.
 *
 * @see ShooterLogPeriodBulkResponseHolder
 * @see ShooterLogPeriodResponse
 * @since 16.3.0
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ShooterLogPeriodBulkResponse {
    /** The row's position among the CSV's data rows, starting at 1 for the first row after the header. */
    private int rowNumber;
    /** Whether the shooter log period was imported successfully. */
    private boolean success = true;
    /** A message describing the outcome of the import: empty for a row that was imported, the reason otherwise. */
    private String message = "";
    /** The imported shooter log period; {@code null} for a row that failed, whose values are in {@link #shooterLogPeriodRow}. */
    @Nullable
    private ShooterLogPeriodResponse shooterLogPeriod;
    /**
     * Every value the row supplied, as text with a missing value as an empty string; set only for a row that failed,
     * and {@code null} for one that was imported.
     */
    @Nullable
    private ShooterLogPeriodRow shooterLogPeriodRow;
}
