package za.co.hpsc.web.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.hpsc.web.domain.CompetitorLog;

import java.util.List;

public interface CompetitorLogRepository extends JpaRepository<CompetitorLog, Long> {
    List<CompetitorLog> findAllByShooterLogPeriodId(Long shooterLogPeriodId);

    boolean existsByCompetitorId(Long competitorId);

    boolean existsByShooterLogPeriodId(Long shooterLogPeriodId);

    // Fetch-joins the lazy shooter log period and competitor read when mapping an overall to its response, so
    // they're usable outside a transaction (open-in-view is disabled).
    // Also fetches the matches the overall was calculated from, so they can be compared outside a transaction.
    @Query("select distinct cl from CompetitorLog cl join fetch cl.shooterLogPeriod join fetch cl.competitor "
            + "left join fetch cl.matches where cl.shooterLogPeriod.id = :shooterLogPeriodId order by cl.id")
    List<CompetitorLog> findAllByShooterLogPeriodIdWithDetails(@Param("shooterLogPeriodId") Long shooterLogPeriodId);

    @Query("select distinct cl from CompetitorLog cl join fetch cl.shooterLogPeriod join fetch cl.competitor "
            + "left join fetch cl.matches order by cl.id")
    List<CompetitorLog> findAllWithDetails();

    // The shooter log periods that have an overall result which was never calculated, or was marked for recalculation.
    @Query("select distinct cl.shooterLogPeriod.id from CompetitorLog cl where cl.dateCalculated is null "
            + "order by cl.shooterLogPeriod.id")
    List<Long> findShooterLogPeriodIdsWithoutDateCalculated();

    // The shooter log periods that have a competitor with a percentage in a competitor result of one of their matches
    // who has no competitor log for that division in the period at all, such as a competitor who was not included
    // before, which has no row to be marked as not yet calculated.
    @Query("select distinct sl.id from ShooterLogPeriod sl join sl.matches m join CompetitorResult cr on cr.match.id = m.id "
            + "where cr.percentageInLog is not null and not exists (select 1 from CompetitorLog cl "
            + "where cl.shooterLogPeriod.id = sl.id and cl.competitor.id = cr.competitor.id "
            + "and cl.division = cr.division) order by sl.id")
    List<Long> findShooterLogPeriodIdsWithoutCompetitorLogForScoringCompetitor();
}
