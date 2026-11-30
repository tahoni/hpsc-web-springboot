package za.co.hpsc.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.services.IpscShooterLogPeriodService;

import java.util.List;

/**
 * Controller responsible for handling IPSC shooter log period CRUD API endpoints.
 *
 * <p>
 * Provides endpoints for creating, fully or partially updating, retrieving and deleting shooter log periods, each a date range
 * covering a set of matches.
 * </p>
 *
 * @since 16.1.0
 */
@Controller
@RequestMapping("/ipsc/shooter-log-periods")
@Tag(name = "IPSC Shooter Log Periods", description = "IPSC Shooter Log Periods API")
public class IpscShooterLogPeriodController {
    private final IpscShooterLogPeriodService ipscShooterLogPeriodService;

    public IpscShooterLogPeriodController(IpscShooterLogPeriodService ipscShooterLogPeriodService) {
        this.ipscShooterLogPeriodService = ipscShooterLogPeriodService;
    }

    /**
     * Creates a new shooter log period.
     *
     * @param request the shooter log period to create.
     * @return the created {@link ShooterLogPeriodResponse}, including its generated ID.
     * @throws ValidationException if a date is missing, the end date is before the start date or a match is
     *                             scheduled outside the log's dates.
     * @throws NonFatalException   if a match in the request cannot be found.
     * @since 16.1.0
     */
    @PostMapping(value = "", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create shooter log period", description = "Create a new shooter log period: a date range and the "
            + "matches it covers, set by match ID. Each match must be scheduled within the date range.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Shooter log period created.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodResponse.class))),
            @ApiResponse(responseCode = "400", description = "A date is missing, the end date is before the "
                    + "start date, or a match is scheduled outside the log's dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "A match could not be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodResponse> createShooterLogPeriod(@Valid @RequestBody ShooterLogPeriodRequest request)
            throws ValidationException, NonFatalException {
        return ResponseEntity.status(HttpStatus.CREATED).body(ipscShooterLogPeriodService.createShooterLogPeriod(request));
    }

    /**
     * Creates shooter log periods in bulk from CSV data.
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row of {@code StartDate},
     *                {@code EndDate} and {@code MatchIds}.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row: {@code 201} if at least one row was
     * created, or {@code 422} if every row failed.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.3.0
     */
    @PostMapping(value = "/bulk", consumes = "text/plain", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create shooter log periods", description = "Create shooter log periods in bulk from CSV data: each row "
            + "is a start date, an end date and the IDs of the matches the log covers, separated by semicolons. Each "
            + "row is saved on its own, so a row that fails is reported with the values it supplied and the reason "
            + "while the rest are still created.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "At least one row was created (or the CSV had no "
                    + "rows). Each row's result says whether it was created and, if not, why: a missing date, an end "
                    + "date before the start date, an unknown match, or a match outside the row's dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "400", description = "The CSV data is blank or cannot be parsed.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "The CSV was readable but no row could be created. "
                    + "The body lists each row's result and the reason it failed.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error occurred while reading the "
                    + "CSV data.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodBulkResponseHolder> createShooterLogPeriods(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(mediaType = "text/plain",
                            schema = @Schema(implementation = String.class),
                            examples = @ExampleObject("""
                                    StartDate,EndDate,MatchIds
                                    yyyy-MM-dd,yyyy-MM-dd,0;0
                                    """)))
            @RequestBody String csvData) throws ValidationException, FatalException {
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.createShooterLogPeriods(csvData);

        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        boolean allFailed = !results.isEmpty() && results.stream().noneMatch(ShooterLogPeriodBulkResponse::isSuccess);
        return ResponseEntity.status(allFailed ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.CREATED).body(holder);
    }

    /**
     * Replaces shooter log periods in bulk from CSV data.
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row of {@code ShooterLogPeriodId},
     *                {@code StartDate}, {@code EndDate} and {@code MatchIds}.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row: {@code 200} if at least one row was
     * replaced, or {@code 422} if every row failed.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.4.0
     */
    @PutMapping(value = "/bulk", consumes = "text/plain", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Replace shooter log periods", description = "Fully replace existing shooter log periods in bulk from CSV "
            + "data: each row is the ID of the log, a start date, an end date and the IDs of the matches the log "
            + "covers, separated by semicolons. An empty list of matches clears the log's matches. Each row is saved "
            + "on its own, so a row that fails is reported with the values it supplied and the reason while the rest "
            + "are still replaced.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "At least one row was replaced (or the CSV had no "
                    + "rows). Each row's result says whether it was replaced and, if not, why: a missing log ID, "
                    + "an unknown log or match, a missing date, an end date before the start date, or a match "
                    + "outside the row's dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "400", description = "The CSV data is blank or cannot be parsed.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "The CSV was readable but no row could be replaced. "
                    + "The body lists each row's result and the reason it failed.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error occurred while reading the "
                    + "CSV data.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodBulkResponseHolder> updateShooterLogPeriods(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(mediaType = "text/plain",
                            schema = @Schema(implementation = String.class),
                            examples = @ExampleObject("""
                                    ShooterLogPeriodId,StartDate,EndDate,MatchIds
                                    0,yyyy-MM-dd,yyyy-MM-dd,0;0
                                    """)))
            @RequestBody String csvData) throws ValidationException, FatalException {
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.updateShooterLogPeriods(csvData);

        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        boolean allFailed = !results.isEmpty() && results.stream().noneMatch(ShooterLogPeriodBulkResponse::isSuccess);
        return ResponseEntity.status(allFailed ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.OK).body(holder);
    }

    /**
     * Partially updates shooter log periods in bulk from CSV data.
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row of {@code ShooterLogPeriodId} and any of
     *                {@code StartDate}, {@code EndDate}, {@code MatchIds}, {@code AddMatchIds} and
     *                {@code RemoveMatchIds}.
     * @return a {@link ShooterLogPeriodBulkResponseHolder} with one result per row: {@code 200} if at least one row was
     * updated, or {@code 422} if every row failed.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     * @since 16.4.0
     */
    @PatchMapping(value = "/bulk", consumes = "text/plain", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update shooter log periods", description = "Partially update existing shooter log periods in bulk from "
            + "CSV data: each row is the ID of the log and any of a start date, an end date and the IDs of the "
            + "matches the log covers, separated by semicolons. A column left empty leaves that field unchanged, and "
            + "a non-empty list of matches replaces the log's matches in full. The AddMatchIds and RemoveMatchIds "
            + "columns add and remove matches without restating the rest, after any replacement. Each row is saved "
            + "on its own, so a row that fails is reported with the values it supplied and the reason while the "
            + "rest are still updated.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "At least one row was updated (or the CSV had no "
                    + "rows). Each row's result says whether it was updated and, if not, why: a missing log ID, "
                    + "an unknown log or match, an end date before the start date, or a match outside the log's "
                    + "dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "400", description = "The CSV data is blank or cannot be parsed.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "The CSV was readable but no row could be updated. "
                    + "The body lists each row's result and the reason it failed.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodBulkResponseHolder.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error occurred while reading the "
                    + "CSV data.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodBulkResponseHolder> patchShooterLogPeriods(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(mediaType = "text/plain",
                            schema = @Schema(implementation = String.class),
                            examples = @ExampleObject("""
                                    ShooterLogPeriodId,StartDate,EndDate,MatchIds,AddMatchIds,RemoveMatchIds
                                    0,yyyy-MM-dd,,,0;0,0;0
                                    """)))
            @RequestBody String csvData) throws ValidationException, FatalException {
        ShooterLogPeriodBulkResponseHolder holder = ipscShooterLogPeriodService.patchShooterLogPeriods(csvData);

        List<ShooterLogPeriodBulkResponse> results = holder.getShooterLogPeriodResults();
        boolean allFailed = !results.isEmpty() && results.stream().noneMatch(ShooterLogPeriodBulkResponse::isSuccess);
        return ResponseEntity.status(allFailed ? HttpStatus.UNPROCESSABLE_CONTENT : HttpStatus.OK).body(holder);
    }

    /**
     * Fully replaces an existing shooter log period's dates and matches with those on the request.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to replace.
     * @param request      the shooter log period's replacement dates and matches.
     * @return the updated {@link ShooterLogPeriodResponse}.
     * @throws ValidationException if a date is missing, the end date is before the start date or a match is
     *                             scheduled outside the log's dates.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists, or a match cannot be found.
     * @since 16.1.0
     */
    @PutMapping(value = "/{shooterLogPeriodId}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Replace shooter log period", description = "Fully replace an existing shooter log period's dates and "
            + "matches: the supplied list of match IDs becomes the log's match list, and an empty one clears it.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shooter log period replaced.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodResponse.class))),
            @ApiResponse(responseCode = "400", description = "A date is missing, the end date is before the "
                    + "start date, or a match is scheduled outside the log's dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID, or a match, could be "
                    + "found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodResponse> updateShooterLogPeriod(
            @Parameter(description = "Identifier of the shooter log period to replace.") @PathVariable Long shooterLogPeriodId,
            @Valid @RequestBody ShooterLogPeriodRequest request) throws ValidationException, NonFatalException {
        return ResponseEntity.ok(ipscShooterLogPeriodService.updateShooterLogPeriod(shooterLogPeriodId, request));
    }

    /**
     * Partially updates an existing shooter log period, applying only the non-null fields on the request. A
     * {@code matchIds} replaces the log's matches in full, while {@code addMatchIds} and {@code removeMatchIds} add
     * and remove matches without restating the rest.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to update.
     * @param request      the fields to change; any field left {@code null} is left unchanged.
     * @return the updated {@link ShooterLogPeriodResponse}.
     * @throws ValidationException if the log's end date would end up before its start date, a match would
     *                             be scheduled outside its dates, or a match is both added and removed.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists, or a match cannot be found.
     * @since 16.1.0
     */
    @PatchMapping(value = "/{shooterLogPeriodId}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update shooter log period", description = "Partially update an existing shooter log period; only "
            + "non-null fields are applied. A supplied list of match IDs replaces the log's matches, while lists "
            + "of match IDs to add and to remove change them without restating the rest, after any replacement.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shooter log period updated.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodResponse.class))),
            @ApiResponse(responseCode = "400", description = "The end date would be before the start date, a "
                    + "match would be scheduled outside the log's dates, or a match is both added and removed.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID, or a match, could be "
                    + "found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodResponse> patchShooterLogPeriod(
            @Parameter(description = "Identifier of the shooter log period to update.") @PathVariable Long shooterLogPeriodId,
            @Valid @RequestBody ShooterLogPeriodPatchRequest request) throws ValidationException, NonFatalException {
        return ResponseEntity.ok(ipscShooterLogPeriodService.patchShooterLogPeriod(shooterLogPeriodId, request));
    }

    /**
     * Retrieves an existing shooter log period.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to retrieve.
     * @return the {@link ShooterLogPeriodResponse}.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     * @since 16.1.0
     */
    @GetMapping(value = "/{shooterLogPeriodId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get shooter log period", description = "Retrieve a shooter log period by ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shooter log period found.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ShooterLogPeriodResponse.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<ShooterLogPeriodResponse> getShooterLogPeriod(
            @Parameter(description = "Identifier of the shooter log period to retrieve.") @PathVariable Long shooterLogPeriodId)
            throws NonFatalException {
        return ResponseEntity.ok(ipscShooterLogPeriodService.getShooterLogPeriod(shooterLogPeriodId));
    }

    /**
     * Retrieves every shooter log period.
     *
     * @return the list of {@link ShooterLogPeriodResponse}, earliest start date first.
     * @since 16.1.0
     */
    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get all shooter log periods", description = "Retrieve every shooter log period.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Shooter log periods retrieved.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = ShooterLogPeriodResponse.class))))
    })
    ResponseEntity<List<ShooterLogPeriodResponse>> getAllShooterLogPeriods() {
        return ResponseEntity.ok(ipscShooterLogPeriodService.getAllShooterLogPeriods());
    }

    /**
     * Deletes an existing shooter log period.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to delete.
     * @return an empty {@code 204 No Content} response.
     * @throws ValidationException if the shooter log period still has overall results.
     * @throws NonFatalException   if no shooter log period with {@code shooterLogPeriodId} exists.
     * @since 16.1.0
     */
    @DeleteMapping(value = "/{shooterLogPeriodId}")
    @Operation(summary = "Delete shooter log period", description = "Delete a shooter log period by ID. A shooter log period with "
            + "overall results can't be deleted.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Shooter log period deleted."),
            @ApiResponse(responseCode = "400", description = "The shooter log period has overall results.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<Void> deleteShooterLogPeriod(
            @Parameter(description = "Identifier of the shooter log period to delete.") @PathVariable Long shooterLogPeriodId)
            throws ValidationException, NonFatalException {
        ipscShooterLogPeriodService.deleteShooterLogPeriod(shooterLogPeriodId);
        return ResponseEntity.noContent().build();
    }
}
