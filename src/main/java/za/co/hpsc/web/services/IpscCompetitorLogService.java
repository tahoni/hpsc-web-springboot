package za.co.hpsc.web.services;

import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;

import java.util.List;

/**
 * The {@code IpscCompetitorLogService} interface provides access to competitor log results: each
 * competitor's overall standing across the matches of a shooter log period, calculated from their match competitors' match
 * percentages and read back by shooter log period.
 *
 * @since 16.1.0
 */
public interface IpscCompetitorLogService {
    /**
     * Calculates the overall results for one shooter log period, creating or updating a
     * {@link za.co.hpsc.web.domain.CompetitorLog} for each competitor in each division they shot in, in one of the
     * log's matches.
     *
     * <p>
     * The overall is calculated from the {@link za.co.hpsc.web.domain.MatchCompetitor}s of the log's matches, not from
     * their competitor results, so no match's competitor results are calculated or need to be up to date. Competitors
     * are included whether or not they are verified. A match in which a competitor's points are none, or zero, has no
     * percentage of its own but counts as zero towards their average in the division, and one who scored in none of
     * their matches in a division did not take part in it, so gets no overall for it. The overall of one who no
     * longer has a match in the log is removed. Every match must be scheduled within the log's start and end dates,
     * both inclusive. That is checked again here, since a match can be rescheduled after it was added to the log, and
     * nothing is calculated or changed if one is outside them. A competitor's overall percentage in a division is
     * the average of their best match percentages, as many as the log's best matches count or, if it has none, as there
     * are matches in the log, across the matches they have one in, in that division (all of them if they have fewer), to
     * {@code IpscConstants.PERCENTAGE_SCALE} decimal places. Their category is that of their most recent match in the
     * division. Competitors are ranked by overall percentage, highest
     * first, within their division regardless of competitor category, with competitors on an equal percentage sharing
     * a rank and the next rank skipped. Every overall is stamped with the date and time it was calculated.
     * </p>
     *
     * <p>
     * A match competitor without a percentage is ignored, and a competitor with none in any match gets neither a rank
     * nor a percentage. {@link za.co.hpsc.web.domain.MatchCompetitor} stores the percentage in a nullable column, so
     * this tolerates a row imported or inserted without one, rather than failing the calculation of the whole log over
     * one bad row.
     * </p>
     *
     * <p>
     * Calculating again updates the existing overall results rather than adding duplicates, and removes those of
     * competitors who no longer have a match in a division in the log, but only when they are out of date: that is, when a
     * competitor has no overall yet or one calculated from other matches, or the shooter log period, one of its matches or
     * one of its match competitors was updated at least five minutes after the oldest overall was calculated.
     * Otherwise, nothing is recalculated and the current overall results are returned as they are.
     * </p>
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to calculate overall results for.
     * @return the shooter log period, linked to its overall results, freshly calculated unless they were already up to date;
     * the
     * overall results are empty if the log has no competitors.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     * @throws za.co.hpsc.web.exceptions.ValidationException if a match the log covers is scheduled before its start
     *                                                      date or after its end date.
     * @throws za.co.hpsc.web.exceptions.RecalculationInProgressException if the application is still recalculating
     *                                                                   results after it started.
     * @since 16.1.0
     */
    CompetitorLogResponseHolder calculateCompetitorLog(Long shooterLogPeriodId) throws NonFatalException;

    /**
     * Retrieves the overall results for one shooter log period.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to retrieve overall results for.
     * @return the shooter log period, linked to its overall results in order of creation; the overall results are empty if
     * none has been
     * calculated.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     * @since 16.1.0
     */
    CompetitorLogResponseHolder getCompetitorLogResults(Long shooterLogPeriodId) throws NonFatalException;

    /**
     * Retrieves the overall results for every shooter log period.
     *
     * @return one holder per shooter log period, ordered by start date, earliest first, each linking the log to its
     * overall results, which are empty for a log none has been calculated for; empty if there are no shooter log periods.
     * @since 16.1.0
     */
    List<CompetitorLogResponseHolder> getAllCompetitorLogResults();
}
