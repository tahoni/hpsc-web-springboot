package za.co.hpsc.web.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.hpsc.web.domain.MatchResult;

import java.util.List;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {
    // Fetch-joins the lazy match, competitor and match competitor read when mapping a result to its
    // response, so they're usable outside a transaction (open-in-view is disabled).
    @Query("select mr from MatchResult mr join fetch mr.match join fetch mr.competitor "
            + "join fetch mr.matchCompetitor where mr.match.id = :matchId order by mr.id")
    List<MatchResult> findAllByMatchIdWithDetails(@Param("matchId") Long matchId);

    @Query("select mr from MatchResult mr join fetch mr.match join fetch mr.competitor "
            + "join fetch mr.matchCompetitor order by mr.id")
    List<MatchResult> findAllWithDetails();

    // The matches that have a match result which was never calculated, or was marked for recalculation.
    @Query("select distinct mr.match.id from MatchResult mr where mr.dateCalculated is null order by mr.match.id")
    List<Long> findMatchIdsWithoutDateCalculated();

    // The matches that have a competitor with points above zero who has no match result at all, such as a competitor
    // who was not included before, which has no row to be marked as not yet calculated.
    @Query("select distinct mc.match.id from MatchCompetitor mc where mc.points > 0 and not exists "
            + "(select 1 from MatchResult mr where mr.matchCompetitor.id = mc.id) order by mc.match.id")
    List<Long> findMatchIdsWithoutResultForScoringCompetitor();
}
