package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.exceptions.ValidationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Request to create or fully replace a shooter log period.
 *
 * @see ShooterLogPeriodPatchRequest
 * @since 16.1.0
 */
@Getter
@Setter
@NoArgsConstructor
public class ShooterLogPeriodRequest {
    /** Date the shooter log period starts on. */
    @NotNull(message = "Shooter log period start date is required.")
    @JsonProperty(required = true)
    @JsonFormat(pattern = IpscConstants.IPSC_INPUT_DATE_FORMAT)
    private LocalDate startDate;
    /** Date the shooter log period ends on; not before the start date. */
    @NotNull(message = "Shooter log period end date is required.")
    @JsonProperty(required = true)
    @JsonFormat(pattern = IpscConstants.IPSC_INPUT_DATE_FORMAT)
    private LocalDate endDate;
    /**
     * The identifiers of the matches the shooter log period covers. May be null or empty, for a log that covers no matches
     * yet. A replacement request's list replaces the log's matches in full.
     */
    private List<Long> matchIds = new ArrayList<>();
    /**
     * The number of a competitor's best matches in the shooter log period that count towards their overall percentage; may
     * be null or zero, in which case the shooter log period's count is the number of matches it covers. A replacement
     * request's value replaces the log's.
     */
    private Integer bestMatchesCount;

    /**
     * Constructs a {@code ShooterLogPeriodRequest} without a best matches count.
     *
     * @param startDate the date the shooter log period starts on. Must not be null.
     * @param endDate   the date the shooter log period ends on. Must not be null or before {@code startDate}.
     * @param matchIds  the identifiers of the matches the shooter log period covers; may be null or empty.
     * @since 16.1.0
     */
    public ShooterLogPeriodRequest(LocalDate startDate, LocalDate endDate, List<Long> matchIds) {
        this(startDate, endDate, matchIds, null);
    }

    /**
     * Constructs a {@code ShooterLogPeriodRequest} from its JSON representation.
     *
     * @param startDate        the date the shooter log period starts on. Must not be null.
     * @param endDate          the date the shooter log period ends on. Must not be null or before {@code startDate}.
     * @param matchIds         the identifiers of the matches the shooter log period covers; may be null or empty.
     * @param bestMatchesCount the number of best matches that count towards an overall; may be null, else at least 1.
     * @since 18.4.0
     */
    @JsonCreator
    public ShooterLogPeriodRequest(@JsonProperty(value = "startDate", required = true) LocalDate startDate,
                             @JsonProperty(value = "endDate", required = true) LocalDate endDate,
                             @JsonProperty("matchIds") List<Long> matchIds,
                             @JsonProperty("bestMatchesCount") Integer bestMatchesCount) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.matchIds = (matchIds == null) ? new ArrayList<>() : matchIds;
        this.bestMatchesCount = bestMatchesCount;
    }

    /**
     * Checks that the request carries what is needed to create a shooter log period before any of it is used. Nothing is
     * looked up, so a match identifier that is present but unknown is not caught here.
     *
     * @throws ValidationException if the start date or end date is missing, the end date is before the start date, or
     *                             a match identifier is null, or the best matches count is below 1.
     * @since 16.1.0
     */
    public void validate() {
        if (getStartDate() == null) {
            throw new ValidationException("Shooter log period start date is required.");
        }
        if (getEndDate() == null) {
            throw new ValidationException("Shooter log period end date is required.");
        }
        if (getEndDate().isBefore(getStartDate())) {
            throw new ValidationException("Shooter log period end date cannot be before its start date.");
        }
        if ((matchIds != null) && matchIds.stream().anyMatch(Objects::isNull)) {
            throw new ValidationException("Shooter log period match IDs must not be null.");
        }
        validateBestMatchesCount(bestMatchesCount);
    }

    /**
     * Checks a best matches count.
     *
     * @param bestMatchesCount the count to check; may be null or zero, which the service replaces with the number of
     *                         matches in the shooter log period.
     * @throws ValidationException if the count is negative.
     * @since 18.4.0
     */
    static void validateBestMatchesCount(Integer bestMatchesCount) {
        if ((bestMatchesCount != null) && (bestMatchesCount < 0)) {
            throw new ValidationException("Shooter log period best matches count must not be negative.");
        }
    }
}
