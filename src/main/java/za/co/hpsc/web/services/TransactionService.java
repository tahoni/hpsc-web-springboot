package za.co.hpsc.web.services;

import za.co.hpsc.web.domain.Competitor;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;

import java.util.List;

/**
 * The {@code TransactionService} interface commits competitor, match and match competitor changes to the database,
 * each method in its own explicit transaction. The other services validate requests and build or
 * modify entities outside any transaction, then hand them to this service to persist, so this is
 * the only place competitor and match writes are made transactional.
 *
 * <p>
 * Every entity returned has the associations its response mapping reads (a competitor's home club
 * and email addresses, a match's club) already loaded, so it stays usable after the
 * transaction has ended.
 * </p>
 *
 * @since 8.9.0
 */
public interface TransactionService {
    /**
     * Creates or updates a competitor, together with their email addresses.
     *
     * @param competitor the competitor to save; a new one is created when its ID is
     *                   {@code null}. Must not be null.
     * @return the saved competitor, including its generated ID.
     * @since 8.9.0
     */
    Competitor saveCompetitor(Competitor competitor);

    /**
     * Creates or updates a batch of competitors in a single transaction, so either every one is
     * saved or none is.
     *
     * @param competitors the competitors to save. Must not be null.
     * @return the saved competitors, in the order given.
     * @since 8.9.0
     */
    List<Competitor> saveCompetitors(List<Competitor> competitors);

    /**
     * Deletes a competitor, together with their email addresses.
     *
     * @param competitor the competitor to delete. Must not be null and must already be
     *                   persisted.
     * @throws org.springframework.dao.DataIntegrityViolationException if another record still
     *                                                                 references the competitor.
     * @since 8.9.0
     */
    void deleteCompetitor(Competitor competitor);

    /**
     * Creates or updates a match.
     *
     * @param match the match to save; a new one is created when its ID is {@code null}. Must not
     *              be null.
     * @return the saved match, including its generated ID.
     * @since 8.9.0
     */
    IpscMatch saveMatch(IpscMatch match);

    /**
     * Deletes a match.
     *
     * @param match the match to delete. Must not be null and must already be persisted.
     * @throws org.springframework.dao.DataIntegrityViolationException if another record still
     *                                                                 references the match.
     * @since 8.9.0
     */
    void deleteMatch(IpscMatch match);

    /**
     * Creates or updates a match competitor.
     *
     * @param matchCompetitor the match competitor to save; a new one is created when its ID is
     *                        {@code null}. Must not be null.
     * @return the saved match competitor, including its generated ID.
     * @throws org.springframework.dao.DataIntegrityViolationException if the save violates a
     *                                                                 constraint, such as the
     *                                                                 unique competitor, match and
     *                                                                 firearm type key.
     * @since 8.9.0
     */
    MatchCompetitor saveMatchCompetitor(MatchCompetitor matchCompetitor);

    /**
     * Deletes a match competitor.
     *
     * @param matchCompetitor the match competitor to delete. Must not be null and must already be
     *                        persisted.
     * @throws org.springframework.dao.DataIntegrityViolationException if another record still
     *                                                                 references the match
     *                                                                 competitor.
     * @since 8.9.0
     */
    void deleteMatchCompetitor(MatchCompetitor matchCompetitor);

    /**
     * Creates or updates a shooter log period, with the matches it covers.
     *
     * @param shooterLogPeriod the shooter log period to save; a new one is created when its ID is {@code null}. Must not be
     *                   null.
     * @return the saved shooter log period, including its generated ID and with its matches loaded.
     * @since 16.1.0
     */
    ShooterLogPeriod saveShooterLogPeriod(ShooterLogPeriod shooterLogPeriod);

    /**
     * Deletes a shooter log period, along with its links to its matches.
     *
     * @param shooterLogPeriod the shooter log period to delete. Must not be null and must already be persisted.
     * @throws org.springframework.dao.DataIntegrityViolationException if another record still references the
     *                                                                  shooter log period.
     * @since 16.1.0
     */
    void deleteShooterLogPeriod(ShooterLogPeriod shooterLogPeriod);

    /**
     * Saves some competitor results and deletes others in one transaction, flushing before it commits so a constraint
     * violation surfaces from this call rather than at commit.
     *
     * @param toSave   the competitor results to save; a new one is created when its ID is {@code null}. Must not be
     *                 null.
     * @param toDelete the competitor results to delete. Must not be null.
     * @return the saved competitor results, in the order given.
     * @throws org.springframework.dao.DataIntegrityViolationException if a unique constraint is violated, such as
     *                                                                  a second result for the same match and match
     *                                                                  competitor.
     * @since 16.1.1
     */
    List<CompetitorResult> replaceCompetitorResults(List<CompetitorResult> toSave, List<CompetitorResult> toDelete);

    /**
     * Saves some competitor log results and deletes others in one transaction, flushing before it commits so a
     * constraint violation surfaces from this call rather than at commit.
     *
     * @param toSave   the overall results to save; a new one is created when its ID is {@code null}. Must not be null.
     * @param toDelete the overall results to delete. Must not be null.
     * @return the saved overall results, in the order given.
     * @throws org.springframework.dao.DataIntegrityViolationException if a unique constraint is violated, such as
     *                                                                  a second overall for the same shooter log period
     *                                                                  and competitor.
     * @since 16.1.0
     */
    List<CompetitorLog> replaceCompetitorLogResults(List<CompetitorLog> toSave,
                                                      List<CompetitorLog> toDelete);
}
