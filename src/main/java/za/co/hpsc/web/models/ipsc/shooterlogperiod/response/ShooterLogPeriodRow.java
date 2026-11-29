package za.co.hpsc.web.models.ipsc.shooterlogperiod.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import za.co.hpsc.web.constants.SystemConstants;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;

import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Every value a bulk import row supplied, exactly as given and all as text, with a value the row left out reported as
 * an empty string. Nothing is resolved or looked up, so it can describe a row that could not be imported, whatever is
 * missing or unknown in it.
 *
 * @see ShooterLogPeriodBulkResponse
 * @since 16.3.0
 */
@Getter
@Setter
@NoArgsConstructor
public class ShooterLogPeriodRow {
    /** The identifier of the shooter log period to change, for a bulk update row; empty for a row that creates a log. */
    private String shooterLogPeriodId = "";
    private String startDate = "";
    private String endDate = "";
    /** The match identifiers, separated by {@link SystemConstants#ARRAY_SEPARATOR}. */
    private String matchIds = "";
    /** The identifiers of the matches a bulk partial update row adds, separated like {@link #matchIds}. */
    private String addMatchIds = "";
    /** The identifiers of the matches a bulk partial update row removes, separated like {@link #matchIds}. */
    private String removeMatchIds = "";
    /** The number of best matches that count towards an overall; empty if the row left it out. */
    private String bestMatchesCount = "";

    /**
     * Describes a request by the values it supplied.
     *
     * @param request the request to describe; may be null, as for an empty row, in which case every value is empty.
     * @since 16.3.0
     */
    public ShooterLogPeriodRow(ShooterLogPeriodRequest request) {
        if (request == null) {
            return;
        }
        startDate = text(request.getStartDate());
        endDate = text(request.getEndDate());
        bestMatchesCount = text(request.getBestMatchesCount());
        if (request.getMatchIds() != null) {
            matchIds = request.getMatchIds().stream()
                    .map(ShooterLogPeriodRow::text)
                    .collect(Collectors.joining(SystemConstants.ARRAY_SEPARATOR));
        }
    }

    private static String text(Object value) {
        return Objects.toString(value, "");
    }
}
