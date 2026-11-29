package za.co.hpsc.web.services;

import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;

import java.util.List;

/**
 * The {@code IpscCompetitorResultService} interface provides access to competitor results: each competitor's result
 * in a match, calculated from the match's competitors and read back by match.
 *
 * @since 15.0.0
 */
public interface IpscCompetitorResultService {
    /**
     * Calculates the competitor results for one match, creating or updating a {@link za.co.hpsc.web.domain.CompetitorResult}
     * for each of the match's competitors, and deleting the result of one who is no longer in the match.
     *
     * <p>
     * Every competitor is included, whether or not they are verified. One whose points are none, or zero, or who has no
     * percentage, gets no percentage and no rank. Each other competitor's percentage is the percentage of their
     * {@link za.co.hpsc.web.domain.MatchCompetitor} multiplied by 100, cut off at
     * {@code IpscConstants.PERCENTAGE_SCALE} decimal places. They are ranked within their firearm type and division by
     * that percentage, highest first, regardless of competitor category, with competitors on an equal percentage
     * sharing a rank and the next rank skipped. Every result is stamped with the date and time it was
     * calculated.
     * </p>
     *
     * <p>
     * Calculating again updates the existing results rather than adding duplicates, but only when they are out of
     * date: that is, when the match, or any of its competitors, was updated at least five minutes after the results
     * were calculated, a competitor has no result yet, a result's rank does not fit whether its competitor scored, or a
     * result belongs to a competitor who is no longer in the match.
     * Otherwise, nothing is recalculated and the current results are returned as they are.
     * </p>
     *
     * @param matchId the identifier of the match to calculate results for.
     * @return the match, linked to its competitor results, freshly calculated unless they were already up to date; the
     * results are empty if the match has no competitors.
     * @throws NonFatalException if no match with {@code matchId} exists.
     * @throws za.co.hpsc.web.exceptions.RecalculationInProgressException if the application is still recalculating
     *                                                                   results after it started.
     * @since 15.0.0
     */
    CompetitorResponseHolder calculateMatchCompetitorResult(Long matchId) throws NonFatalException;

    /**
     * Retrieves the competitor results for one match.
     *
     * @param matchId the identifier of the match to retrieve results for.
     * @return the match, linked to its competitor results in order of creation; the results are empty if nobody has a
     * result in the match.
     * @throws NonFatalException if no match with {@code matchId} exists, or the application is still recalculating
     *                           results after it started.
     * @since 15.0.0
     */
    CompetitorResponseHolder getCompetitorResults(Long matchId) throws NonFatalException;

    /**
     * Retrieves the competitor results for every match.
     *
     * @return one holder per match, ordered by match date, oldest first, each linking the match to its competitor
     * results, which are empty for a match nobody has a result in; empty if there are no matches.
     * @throws NonFatalException if the application is still recalculating results after it started.
     * @since 15.0.0
     */
    List<CompetitorResponseHolder> getAllCompetitorResults() throws NonFatalException;
}
