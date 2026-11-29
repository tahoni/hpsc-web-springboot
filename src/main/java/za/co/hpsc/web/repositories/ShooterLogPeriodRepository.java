package za.co.hpsc.web.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.hpsc.web.domain.ShooterLogPeriod;

import java.util.List;
import java.util.Optional;

public interface ShooterLogPeriodRepository extends JpaRepository<ShooterLogPeriod, Long> {
    boolean existsByMatchesId(Long matchId);

    // The shooter log periods covering a match, read to check that rescheduling it keeps it within their dates.
    List<ShooterLogPeriod> findAllByMatchesId(Long matchId);

    // Fetch-joins the lazy matches read when mapping a shooter log period to its response, so they're usable
    // outside a transaction (open-in-view is disabled).
    @Query("select distinct sl from ShooterLogPeriod sl left join fetch sl.matches where sl.id = :id")
    Optional<ShooterLogPeriod> findByIdWithMatches(@Param("id") Long id);

    @Query("select distinct sl from ShooterLogPeriod sl left join fetch sl.matches order by sl.startDate, sl.id")
    List<ShooterLogPeriod> findAllWithMatches();
}
