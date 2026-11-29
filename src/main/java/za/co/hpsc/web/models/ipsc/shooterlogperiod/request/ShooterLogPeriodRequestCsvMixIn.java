package za.co.hpsc.web.models.ipsc.shooterlogperiod.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import za.co.hpsc.web.constants.IpscConstants;

import java.time.LocalDate;
import java.util.List;

/**
 * Jackson mix-in binding {@link ShooterLogPeriodRequest}'s constructor to the UpperCamelCase column headers used by CSV
 * reading. It is declared with the same signature as {@link ShooterLogPeriodRequest}'s {@code @JsonCreator}, so its
 * annotations replace that constructor's for CSV reading only. Unknown columns are ignored.
 *
 * <p>
 * No column is marked required, so a row without a start or end date is reported on its own by
 * {@link ShooterLogPeriodRequest#validate()} rather than failing the whole file. {@code MatchIds} holds the identifiers of
 * the matches the log covers, separated by {@link za.co.hpsc.web.constants.SystemConstants#ARRAY_SEPARATOR}.
 * </p>
 *
 * @since 16.3.0
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class ShooterLogPeriodRequestCsvMixIn {
    @JsonCreator
    ShooterLogPeriodRequestCsvMixIn(
            @JsonProperty("StartDate") @JsonFormat(pattern = IpscConstants.IPSC_INPUT_DATE_FORMAT) LocalDate startDate,
            @JsonProperty("EndDate") @JsonFormat(pattern = IpscConstants.IPSC_INPUT_DATE_FORMAT) LocalDate endDate,
            @JsonProperty("MatchIds") List<Long> matchIds,
            @JsonProperty("BestMatchesCount") Integer bestMatchesCount) {
    }
}
