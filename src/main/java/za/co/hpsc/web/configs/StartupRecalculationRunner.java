package za.co.hpsc.web.configs;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import za.co.hpsc.web.repositories.MatchResultRepository;
import za.co.hpsc.web.repositories.ShooterLogOverallRepository;
import za.co.hpsc.web.repositories.ShooterResultRepository;
import za.co.hpsc.web.services.IpscMatchResultService;
import za.co.hpsc.web.services.IpscShooterLogOverallService;
import za.co.hpsc.web.services.IpscShooterResultService;

import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/**
 * Recalculates, in a background thread started when the application starts, every match's shooter results and match
 * results, and every shooter log's overall results, that have a row whose {@code date_calculated} is {@code null},
 * or that lack a row for a competitor who scored.
 * Such a row was never calculated, or was marked for recalculation by a migration, such as {@code V11_15_0},
 * {@code V11_16_0} or {@code V11_17_0}, after the way results are ranked changed; the shooter result, match result and
 * shooter log overall services treat it as out of date, so calculating ranks it again. A competitor who scored but
 * has no row at all, such as one who was not included before, has nothing to mark, so a match or shooter log with one
 * is recalculated as well.
 *
 * <p>
 * It runs in the background so a large database does not delay startup: the application serves requests while it
 * works, and a match or shooter log still returns its old results until it has been recalculated. A request to
 * calculate shooter results, match results or shooter log overall results is refused with a
 * {@link za.co.hpsc.web.exceptions.RecalculationInProgressException} while it runs, as set out by
 * {@link StartupRecalculationStatus}, so two calculations never write the same results at once. It does not run
 * under the {@code test} profile, whose in-memory database is empty at startup and whose tests call the services
 * themselves.
 * </p>
 *
 * <p>
 * A match or shooter log that fails to recalculate is logged and skipped, so one bad record neither stops the others
 * from being recalculated nor prevents the application from starting. It is tried again on the next start, as its rows
 * still have no {@code date_calculated}.
 * </p>
 *
 * @since 18.2.0
 */
@Slf4j
@Component
@Profile("!test")
public class StartupRecalculationRunner implements ApplicationRunner {
    private final ShooterResultRepository shooterResultRepository;
    private final MatchResultRepository matchResultRepository;
    private final ShooterLogOverallRepository shooterLogOverallRepository;
    private final IpscShooterResultService ipscShooterResultService;
    private final IpscMatchResultService ipscMatchResultService;
    private final IpscShooterLogOverallService ipscShooterLogOverallService;
    private final StartupRecalculationStatus startupRecalculationStatus;

    public StartupRecalculationRunner(ShooterResultRepository shooterResultRepository,
                                      MatchResultRepository matchResultRepository,
                                      ShooterLogOverallRepository shooterLogOverallRepository,
                                      IpscShooterResultService ipscShooterResultService,
                                      IpscMatchResultService ipscMatchResultService,
                                      IpscShooterLogOverallService ipscShooterLogOverallService,
                                      StartupRecalculationStatus startupRecalculationStatus) {
        this.shooterResultRepository = shooterResultRepository;
        this.matchResultRepository = matchResultRepository;
        this.shooterLogOverallRepository = shooterLogOverallRepository;
        this.ipscShooterResultService = ipscShooterResultService;
        this.ipscMatchResultService = ipscMatchResultService;
        this.ipscShooterLogOverallService = ipscShooterLogOverallService;
        this.startupRecalculationStatus = startupRecalculationStatus;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        // Marked as running before the thread starts, so a calculation requested in between is refused too
        startupRecalculationStatus.begin();
        try {
            // A daemon thread, so an unfinished recalculation never keeps the JVM alive after the application stops
            Thread.ofPlatform().name("startup-recalculation").daemon().start(() -> {
                startupRecalculationStatus.attach();
                try {
                    recalculate();
                } finally {
                    startupRecalculationStatus.end();
                }
            });
        } catch (RuntimeException | Error e) {
            startupRecalculationStatus.end();
            throw e;
        }
    }

    /**
     * Recalculates every match and shooter log that has a result or overall without a {@code date_calculated}. Nothing is thrown, as
     * this runs on a thread of its own where there is nobody to handle it.
     */
    void recalculate() {
        try {
            recalculateUncalculated();
        } catch (RuntimeException e) {
            log.warn("Could not recalculate the shooter results, match results and shooter log overall results: {}",
                    e.getMessage());
        }
    }

    /** The identifiers of both lists, each once, in ascending order. */
    private static List<Long> combine(Collection<Long> first, Collection<Long> second) {
        TreeSet<Long> ids = new TreeSet<>(first);
        ids.addAll(second);
        return List.copyOf(ids);
    }

    private void recalculateUncalculated() {
        List<Long> shooterResultMatchIds = combine(shooterResultRepository.findMatchIdsWithoutDateCalculated(),
                shooterResultRepository.findMatchIdsWithoutResultForScoringCompetitor());
        List<Long> matchResultMatchIds = combine(matchResultRepository.findMatchIdsWithoutDateCalculated(),
                matchResultRepository.findMatchIdsWithoutResultForScoringCompetitor());
        List<Long> shooterLogIds = combine(shooterLogOverallRepository.findShooterLogIdsWithoutDateCalculated(),
                shooterLogOverallRepository.findShooterLogIdsWithoutOverallForScoringCompetitor());
        if (shooterResultMatchIds.isEmpty() && matchResultMatchIds.isEmpty() && shooterLogIds.isEmpty()) {
            return;
        }
        log.info("Recalculating the shooter results of {} match(es), the match results of {} match(es) and the "
                        + "overall results of {} shooter log(s)",
                shooterResultMatchIds.size(), matchResultMatchIds.size(), shooterLogIds.size());

        for (Long matchId : shooterResultMatchIds) {
            try {
                ipscShooterResultService.calculateMatchShooterResult(matchId);
            } catch (RuntimeException e) {
                log.warn("Could not recalculate the shooter results of match {}: {}", matchId, e.getMessage());
            }
        }
        for (Long matchId : matchResultMatchIds) {
            try {
                ipscMatchResultService.calculateMatchResults(matchId);
            } catch (RuntimeException e) {
                log.warn("Could not recalculate the match results of match {}: {}", matchId, e.getMessage());
            }
        }
        for (Long shooterLogId : shooterLogIds) {
            try {
                ipscShooterLogOverallService.calculateShooterLogOverall(shooterLogId);
            } catch (RuntimeException e) {
                log.warn("Could not recalculate the overall results of shooter log {}: {}", shooterLogId,
                        e.getMessage());
            }
        }
    }
}
