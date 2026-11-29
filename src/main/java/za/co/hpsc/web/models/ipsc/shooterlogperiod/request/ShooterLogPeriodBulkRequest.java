package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * One row of a bulk shooter log period update: the {@code shooterLogPeriodId} of the log to change, and the same dates and matches
 * as a {@link ShooterLogPeriodRequest}.
 *
 * <p>
 * Read from CSV only, through {@link ShooterLogPeriodBulkRequestCsvMixIn}. A bulk replacement uses the row as a full
 * {@link ShooterLogPeriodRequest}, so both dates are required, and ignores {@code addMatchIds} and
 * {@code removeMatchIds}. A bulk partial update treats a date left empty, a {@code matchIds} left empty and a
 * {@code bestMatchesCount} left empty as unchanged, and adds and removes the matches in {@code addMatchIds} and {@code removeMatchIds}.
 * </p>
 *
 * @see ShooterLogPeriodPatchRequest
 * @since 16.4.0
 */
@Getter
@Setter
@NoArgsConstructor
public class ShooterLogPeriodBulkRequest extends ShooterLogPeriodRequest {
    /** The identifier of the shooter log period the row changes; required, but checked per row rather than failing the file. */
    private Long shooterLogPeriodId;
    /** The identifiers of matches a bulk partial update adds to the log; ignored by a bulk replacement. */
    private List<Long> addMatchIds = new ArrayList<>();
    /** The identifiers of matches a bulk partial update removes from the log; ignored by a bulk replacement. */
    private List<Long> removeMatchIds = new ArrayList<>();

    /**
     * Constructs a row.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to change; may be null, which the import reports for the row.
     * @param startDate    the date the shooter log period starts on; may be null.
     * @param endDate      the date the shooter log period ends on; may be null.
     * @param matchIds     the identifiers of the matches the shooter log period covers; may be null or empty.
     * @param addMatchIds  the identifiers of the matches to add to the log; may be null or empty.
     * @param removeMatchIds the identifiers of the matches to remove from the log; may be null or empty.
     * @since 16.4.0
     */
    public ShooterLogPeriodBulkRequest(Long shooterLogPeriodId, LocalDate startDate, LocalDate endDate, List<Long> matchIds,
                                 List<Long> addMatchIds, List<Long> removeMatchIds) {
        this(shooterLogPeriodId, startDate, endDate, matchIds, addMatchIds, removeMatchIds, null);
    }

    /**
     * Constructs a row with a best matches count.
     *
     * @param shooterLogPeriodId     the identifier of the shooter log period to change; may be null, which the import reports for
     *                         the row.
     * @param startDate        the date the shooter log period starts on; may be null.
     * @param endDate          the date the shooter log period ends on; may be null.
     * @param matchIds         the identifiers of the matches the shooter log period covers; may be null or empty.
     * @param addMatchIds      the identifiers of the matches to add to the log; may be null or empty.
     * @param removeMatchIds   the identifiers of the matches to remove from the log; may be null or empty.
     * @param bestMatchesCount the number of best matches that count towards an overall; may be null.
     * @since 18.4.0
     */
    public ShooterLogPeriodBulkRequest(Long shooterLogPeriodId, LocalDate startDate, LocalDate endDate, List<Long> matchIds,
                                 List<Long> addMatchIds, List<Long> removeMatchIds, Integer bestMatchesCount) {
        super(startDate, endDate, matchIds, bestMatchesCount);
        this.shooterLogPeriodId = shooterLogPeriodId;
        this.addMatchIds = (addMatchIds == null) ? new ArrayList<>() : addMatchIds;
        this.removeMatchIds = (removeMatchIds == null) ? new ArrayList<>() : removeMatchIds;
    }
}
