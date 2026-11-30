package za.co.hpsc.web.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;
import za.co.hpsc.web.services.IpscCompetitorLogService;

import java.util.List;

/**
 * Controller responsible for handling IPSC competitor log API endpoints.
 *
 * <p>
 * Provides endpoints for calculating each competitor's overall standing in a shooter log period, and for retrieving them for
 * a shooter log period, or for every shooter log period.
 * </p>
 *
 * @since 16.1.0
 */
@Controller
@RequestMapping("/ipsc/competitor-log-results")
@Tag(name = "IPSC Competitor Log Results", description = "IPSC Competitor Log Results API")
public class IpscCompetitorLogController {
    private final IpscCompetitorLogService ipscCompetitorLogService;

    public IpscCompetitorLogController(IpscCompetitorLogService ipscCompetitorLogService) {
        this.ipscCompetitorLogService = ipscCompetitorLogService;
    }

    /**
     * Calculates the overall results for one shooter log period, creating or updating one for each of its
     * competitors in each division they scored in.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to calculate overall results for.
     * @return the {@link CompetitorLogResponseHolder} linking the shooter log period to its freshly calculated overall
     * results.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists, or the application is still
     *                           recalculating results after it started.
     * @since 16.1.0
     */
    @PostMapping(value = "/logs/{shooterLogPeriodId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Calculate overall results for shooter log period",
            description = "Calculate every competitor's "
            + "overall standing in each division of a shooter log period, one row per competitor and division: the average of their best "
            + "percentages in the log across the log's matches, as many as the log's best matches count, or "
            + "as there are matches in the log if it has none, ranked within their division, regardless of competitor category, whether or not they are "
            + "verified. Every match must be scheduled within the log's "
            + "dates, which is checked again as a match can be rescheduled after it was added. Calculating again "
            + "updates the existing overall results and removes those of competitors who no longer qualify.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor log results calculated.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CompetitorLogResponseHolder.class))),
            @ApiResponse(responseCode = "400", description = "A match the log covers is scheduled outside the log's "
                    + "dates.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<CompetitorLogResponseHolder> createCompetitorLogResults(
            @Parameter(description = "Identifier of the shooter log period to calculate overall results for.")
            @PathVariable Long shooterLogPeriodId) throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorLogService.calculateCompetitorLog(shooterLogPeriodId));
    }

    /**
     * Retrieves the overall results for one shooter log period.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to retrieve overall results for.
     * @return the {@link CompetitorLogResponseHolder} linking the shooter log period to its overall results.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists, or the application is
     *                           still recalculating results after it started.
     * @since 16.1.0
     */
    @GetMapping(value = "/logs/{shooterLogPeriodId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get overall results for shooter log period", description = "Retrieve every competitor's "
            + "overall standing in a shooter log period.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor log results retrieved.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CompetitorLogResponseHolder.class))),
            @ApiResponse(responseCode = "404", description = "No shooter log period with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<CompetitorLogResponseHolder> getCompetitorLogResults(
            @Parameter(description = "Identifier of the shooter log period to retrieve overall results for.")
            @PathVariable Long shooterLogPeriodId) throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorLogService.getCompetitorLogResults(shooterLogPeriodId));
    }

    /**
     * Retrieves the overall results for every shooter log period.
     *
     * @return one {@link CompetitorLogResponseHolder} per shooter log period, earliest start date first, including
     * those without overall results.
     * @throws NonFatalException if the application is still recalculating results after it started.
     * @since 16.1.0
     */
    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get all competitor log results", description = "Retrieve every competitor's "
            + "overall standing in every shooter log period.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor log results retrieved.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(
                                    implementation = CompetitorLogResponseHolder.class)))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<List<CompetitorLogResponseHolder>> getAllCompetitorLogResults() throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorLogService.getAllCompetitorLogResults());
    }
}
