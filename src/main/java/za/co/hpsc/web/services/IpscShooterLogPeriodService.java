package za.co.hpsc.web.services;

import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;

import java.util.List;

/**
 * The {@code IpscShooterLogPeriodService} interface provides CRUD access to shooter log periods: a date range and the matches it
 * covers, whose overall results are calculated by {@link IpscCompetitorLogService}.
 *
 * @since 16.1.0
 */
public interface IpscShooterLogPeriodService {
    /**
     * Creates a shooter log period.
     *
     * <p>
     * Every match the log covers must be scheduled on a date within the log's start and end dates, both inclusive.
     * </p>
     *
     * @param request the shooter log period to create, with the matches it covers set by match ID.
     * @return the created shooter log period, including its generated ID.
     * @throws ValidationException if the request is null, a date is missing, the end date is before the start date,
     *                             or a match is scheduled outside the log's dates.
     * @throws NonFatalException   if a match in the request does not exist.
     * @since 16.1.0
     */
    ShooterLogPeriodResponse createShooterLogPeriod(ShooterLogPeriodRequest request) throws ValidationException, NonFatalException;

    /**
     * Creates a batch of shooter log periods from CSV data.
     *
     * <p>
     * Each row is a log's {@code StartDate}, {@code EndDate} and {@code MatchIds}, the identifiers of the matches it
     * covers separated by {@code ;}, and is created by the same rules as
     * {@link #createShooterLogPeriod(ShooterLogPeriodRequest)}. Each row is saved on its own, so a row that fails, such as one with
     * a missing date, an unknown match or a match outside its dates, is reported with the values it supplied and the
     * reason while the rest are still created.
     * </p>
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row. Must not be null or blank.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row, in the same order as the CSV rows.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.3.0
     */
    ShooterLogPeriodBulkResponseHolder createShooterLogPeriods(String csvData) throws ValidationException, FatalException;

    /**
     * Replaces a batch of existing shooter log periods from CSV data.
     *
     * <p>
     * Each row is a log's {@code ShooterLogPeriodId}, {@code StartDate}, {@code EndDate} and {@code MatchIds}, the identifiers
     * of the matches it covers separated by {@code ;}, and replaces the log by the same rules as
     * {@link #updateShooterLogPeriod(Long, ShooterLogPeriodRequest)}, so both dates are required and an empty {@code MatchIds}
     * clears the log's matches. Each row is saved on its own, so a row that fails, such as one with no
     * {@code ShooterLogPeriodId}, an unknown log or match, or a match outside its dates, is reported with the values it
     * supplied and the reason while the rest are still replaced.
     * </p>
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row. Must not be null or blank.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row, in the same order as the CSV rows.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.4.0
     */
    ShooterLogPeriodBulkResponseHolder updateShooterLogPeriods(String csvData) throws ValidationException, FatalException;

    /**
     * Partially updates a batch of existing shooter log periods from CSV data.
     *
     * <p>
     * Each row is a log's {@code ShooterLogPeriodId} and any of {@code StartDate}, {@code EndDate}, {@code MatchIds},
     * {@code AddMatchIds} and {@code RemoveMatchIds}, and updates the log by the same rules as
     * {@link #patchShooterLogPeriod(Long, ShooterLogPeriodPatchRequest)}. A column left empty leaves that field unchanged, so a
     * non-empty {@code MatchIds} replaces the log's matches in full, {@code AddMatchIds} and {@code RemoveMatchIds} add
     * and remove matches without restating the rest, and clearing them all takes a replacement instead. Each row is
     * saved on its own, so a row that fails is reported with the values it supplied and the reason while the rest are
     * still updated.
     * </p>
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row. Must not be null or blank.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row, in the same order as the CSV rows.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.4.0
     */
    ShooterLogPeriodBulkResponseHolder patchShooterLogPeriods(String csvData) throws ValidationException, FatalException;

    /**
     * Replaces an existing shooter log period's dates and matches with those on the request.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to replace.
     * @param request      the shooter log period's replacement dates and matches.
     * @return the updated shooter log period.
     * @throws ValidationException if the request is null, a date is missing, the end date is before the start date,
     *                             or a match is scheduled outside the log's dates.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists, or a match in the request does
     *                             not exist.
     * @since 16.1.0
     */
    ShooterLogPeriodResponse updateShooterLogPeriod(Long shooterLogPeriodId, ShooterLogPeriodRequest request)
            throws ValidationException, NonFatalException;

    /**
     * Partially updates an existing shooter log period, applying only the non-null fields on the request. A {@code matchIds}
     * replaces the log's matches in full, while {@code addMatchIds} and {@code removeMatchIds} add and remove matches
     * without restating the rest, applied after any {@code matchIds}. The matches the log ends up covering, whether
     * changed or not, must all be scheduled within its resulting dates.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to update.
     * @param request      the fields to change; any field left {@code null} is left unchanged.
     * @return the updated shooter log period.
     * @throws ValidationException if the log's end date would end up before its start date, a match would be
     *                             scheduled outside its dates, or a match is both added and removed.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists, or a match in the request does
     *                             not exist.
     * @since 16.1.0
     */
    ShooterLogPeriodResponse patchShooterLogPeriod(Long shooterLogPeriodId, ShooterLogPeriodPatchRequest request)
            throws ValidationException, NonFatalException;

    /**
     * Retrieves a shooter log period.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to retrieve.
     * @return the shooter log period.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     * @since 16.1.0
     */
    ShooterLogPeriodResponse getShooterLogPeriod(Long shooterLogPeriodId) throws NonFatalException;

    /**
     * Retrieves every shooter log period.
     *
     * @return the shooter log periods, earliest start date first; empty if there are none.
     * @since 16.1.0
     */
    List<ShooterLogPeriodResponse> getAllShooterLogPeriods();

    /**
     * Deletes a shooter log period, along with its links to its matches.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to delete.
     * @throws ValidationException if the shooter log period still has overall results, or another record references it.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists.
     * @since 16.1.0
     */
    void deleteShooterLogPeriod(Long shooterLogPeriodId) throws ValidationException, NonFatalException;
}
