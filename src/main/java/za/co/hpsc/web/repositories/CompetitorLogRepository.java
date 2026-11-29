package za.co.hpsc.web.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.hpsc.web.domain.CompetitorLog;

import java.util.List;

public interface CompetitorLogRepository extends JpaRepository<CompetitorLog, Long> {
    List<CompetitorLog> findAllByShooterLogId(Long shooterLogId);

    boolean existsByCompetitorId(Long competitorId);

    boolean existsByShooterLogId(Long shooterLogId);

    // Fetch-joins the lazy shooter log and competitor read when mapping an overall to its response, so
    // they're usable outside a transaction (open-in-view is disabled).
    // Also fetches the matches the overall was calculated from, so they can be compared outside a transaction.
    @Query("select distinct cl from CompetitorLog cl join fetch cl.shooterLog join fetch cl.competitor "
            + "left join fetch cl.matches where cl.shooterLog.id = :shooterLogId order by cl.id")
    List<CompetitorLog> findAllByShooterLogIdWithDetails(@Param("shooterLogId") Long shooterLogId);

    @Query("select distinct cl from CompetitorLog cl join fetch cl.shooterLog join fetch cl.competitor "
            + "left join fetch cl.matches order by cl.id")
    List<CompetitorLog> findAllWithDetails();

    // The shooter logs that have an overall result which was never calculated, or was marked for recalculation.
    @Query("select distinct cl.shooterLog.id from CompetitorLog cl where cl.dateCalculated is null "
            + "order by cl.shooterLog.id")
    List<Long> findShooterLogIdsWithoutDateCalculated();

    // The shooter logs that have a competitor with points above zero in one of their matches who has no overall result
    // in the log at all, such as a competitor who was not included before, which has no row to be marked as not yet
    // calculated.
    @Query("select distinct sl.id from ShooterLog sl join sl.matches m join MatchCompetitor mc on mc.match.id = m.id "
            + "where mc.points > 0 and not exists (select 1 from CompetitorLog cl where cl.shooterLog.id = sl.id "
            + "and cl.competitor.id = mc.competitor.id) order by sl.id")
    List<Long> findShooterLogIdsWithoutCompetitorLogForScoringCompetitor();
}
