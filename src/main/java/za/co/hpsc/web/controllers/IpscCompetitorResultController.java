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
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;
import za.co.hpsc.web.services.IpscCompetitorResultService;

import java.util.List;

/**
 * Controller responsible for handling IPSC competitor result API endpoints.
 *
 * <p>
 * Provides endpoints for calculating each competitor's result in a match, and for retrieving them for a
 * match, or for every match.
 * </p>
 *
 * @since 15.0.0
 */
@Controller
@RequestMapping("/ipsc/competitor-results")
@Tag(name = "IPSC Competitor Results", description = "IPSC Match Competitor Results API")
public class IpscCompetitorResultController {
    private final IpscCompetitorResultService ipscCompetitorResultService;

    public IpscCompetitorResultController(IpscCompetitorResultService ipscCompetitorResultService) {
        this.ipscCompetitorResultService = ipscCompetitorResultService;
    }

    /**
     * Calculates the competitor results for one match, creating or updating one for each of its competitors.
     * One whose points are none, or zero, gets no percentage and no rank.
     *
     * @param matchId the identifier of the match to calculate results for.
     * @return the {@link CompetitorResponseHolder} linking the match to its freshly calculated competitor results.
     * @throws NonFatalException if no match with {@code matchId} exists, or the application is still recalculating
     *                           results after it started.
     * @since 15.0.0
     */
    @PostMapping(value = "/matches/{matchId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Calculate competitor results for match", description = "Calculate the result of "
            + "every competitor in a match: each who scored is ranked by their percentage, "
            + "highest first, within their firearm type and division, regardless of competitor category. A "
            + "result's percentage is the competitor's match percentage multiplied by 100. Competitors with no "
            + "points, or zero, or no percentage get "
            + "no percentage and no rank, whether or not they are verified. Calculating again updates the "
            + "existing results and removes those of competitors who are no "
            + "longer in the match.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor results calculated.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CompetitorResponseHolder.class))),
            @ApiResponse(responseCode = "404", description = "No match with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<CompetitorResponseHolder> createCompetitorResults(
            @Parameter(description = "Identifier of the match to calculate results for.")
            @PathVariable Long matchId) throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorResultService.calculateMatchCompetitorResult(matchId));
    }

    /**
     * Retrieves the competitor results for one match.
     *
     * @param matchId the identifier of the match to retrieve results for.
     * @return the {@link CompetitorResponseHolder} linking the match to its competitor results.
     * @throws NonFatalException if no match with {@code matchId} exists, or the application is still recalculating
     *                           results after it started.
     * @since 15.0.0
     */
    @GetMapping(value = "/matches/{matchId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get competitor results for match",
            description = "Retrieve every calculated competitor result in a match.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor results retrieved.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = CompetitorResponseHolder.class))),
            @ApiResponse(responseCode = "404", description = "No match with this ID could be found.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<CompetitorResponseHolder> getCompetitorResults(
            @Parameter(description = "Identifier of the match to retrieve results for.")
            @PathVariable Long matchId) throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorResultService.getCompetitorResults(matchId));
    }

    /**
     * Retrieves the competitor results for every match.
     *
     * @return one {@link CompetitorResponseHolder} per match, oldest match date first, including those without
     * results.
     * @throws NonFatalException if the application is still recalculating results after it started.
     * @since 15.0.0
     */
    @GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get all competitor results",
            description = "Retrieve every calculated competitor result in every match.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Competitor results retrieved.",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = CompetitorResponseHolder.class)))),
            @ApiResponse(responseCode = "409", description = "The application is still recalculating results after "
                    + "it started; try again shortly.",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    ResponseEntity<List<CompetitorResponseHolder>> getAllCompetitorResults() throws NonFatalException {
        return ResponseEntity.ok(ipscCompetitorResultService.getAllCompetitorResults());
    }
}