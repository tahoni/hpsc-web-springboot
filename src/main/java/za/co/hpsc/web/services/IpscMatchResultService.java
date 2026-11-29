package za.co.hpsc.web.services;

import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.matchresult.response.MatchResultResponseHolder;

import java.util.List;

/**
 * The {@code IpscMatchResultService} interface provides access to match results: each competitor's result in a
 * match overall, ranked against every other competitor in the match regardless of firearm type, division or
 * competitor category.
 *
 * @since 18.1.0
 */
public interface IpscMatchResultService {
    /**
     * Calculates the match results for one match, creating or updating a {@link za.co.hpsc.web.domain.MatchResult}
     * for each of the match's competitors with points above zero, and deleting the result of one who no longer
     * qualifies, such as after their points were cleared.
     *
     * <p>
     * Only competitors whose points are above zero are included, whether or not they are verified: any other gets
     * no result and does not count towards the winner's points. All included competitors are ranked
     * together by match points, highest first, with competitors on equal points sharing a rank and the next rank
     * skipped. Each competitor's percentage is their points as a percentage of the match winner's points, to
     * {@code IpscConstants.PERCENTAGE_SCALE} decimal places. Every result is stamped with the date and time it was
     * calculated.
     * </p>
     *
     * <p>
     * Calculating again updates the existing results rather than adding duplicates, but only when they are out of
     * date: that is, when the match, or any of its competitors, was updated at least five minutes after the results
     * were calculated, a competitor has no result yet, or a result belongs to a competitor who no longer qualifies.
     * Otherwise, nothing is recalculated and the current results are returned as they are.
     * </p>
     *
     * @param matchId the identifier of the match to calculate results for.
     * @return the match, linked to its match results, freshly calculated unless they were already up to date; the
     * results are empty if the match has no qualifying competitors.
     * @throws NonFatalException if no match with {@code matchId} exists.
     * @throws za.co.hpsc.web.exceptions.RecalculationInProgressException if the application is still recalculating
     *                                                                   results after it started.
     * @since 18.1.0
     */
    MatchResultResponseHolder calculateMatchResults(Long matchId) throws NonFatalException;

    /**
     * Retrieves the match results for one match.
     *
     * @param matchId the identifier of the match to retrieve results for.
     * @return the match, linked to its match results in order of creation; the results are empty if nobody has a
     * result in the match.
     * @throws NonFatalException if no match with {@code matchId} exists.
     * @since 18.1.0
     */
    MatchResultResponseHolder getMatchResults(Long matchId) throws NonFatalException;

    /**
     * Retrieves the match results for every match.
     *
     * @return one holder per match, ordered by match date, oldest first, each linking the match to its match
     * results, which are empty for a match nobody has a result in; empty if there are no matches.
     * @since 18.1.0
     */
    List<MatchResultResponseHolder> getAllMatchResults();
}
