package za.co.hpsc.web.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.hpsc.web.domain.CompetitorResult;

import java.util.Collection;
import java.util.List;

public interface CompetitorResultRepository extends JpaRepository<CompetitorResult, Long> {
    // Fetch-joins the lazy match, competitor and match competitor read when mapping a result to its
    // response, so they're usable outside a transaction (open-in-view is disabled).
    @Query("select sr from CompetitorResult sr join fetch sr.match join fetch sr.competitor "
            + "join fetch sr.matchCompetitor where sr.match.id = :matchId order by sr.id")
    List<CompetitorResult> findAllByMatchIdWithDetails(@Param("matchId") Long matchId);

    @Query("select sr from CompetitorResult sr join fetch sr.match join fetch sr.competitor "
            + "join fetch sr.matchCompetitor order by sr.id")
    List<CompetitorResult> findAllWithDetails();

    // Fetch-joins the same associations for the results of several matches, such as a shooter log period's.
    @Query("select sr from CompetitorResult sr join fetch sr.match join fetch sr.competitor "
            + "join fetch sr.matchCompetitor where sr.match.id in :matchIds order by sr.id")
    List<CompetitorResult> findAllByMatchIdInWithDetails(@Param("matchIds") Collection<Long> matchIds);

    // The matches that have a result which was never calculated, or was marked for recalculation.
    @Query("select distinct sr.match.id from CompetitorResult sr where sr.dateCalculated is null order by sr.match.id")
    List<Long> findMatchIdsWithoutDateCalculated();

    // The matches that have a competitor with points above zero who has no competitor result at all, such as a competitor
    // who was not included before, which has no row to be marked as not yet calculated.
    @Query("select distinct mc.match.id from MatchCompetitor mc where mc.points > 0 and not exists "
            + "(select 1 from CompetitorResult sr where sr.matchCompetitor.id = mc.id) order by mc.match.id")
    List<Long> findMatchIdsWithoutResultForScoringCompetitor();
}
