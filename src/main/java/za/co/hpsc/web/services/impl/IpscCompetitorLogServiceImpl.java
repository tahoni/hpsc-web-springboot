package za.co.hpsc.web.services.impl;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import za.co.hpsc.web.configs.StartupRecalculationStatus;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.domain.CompetitorLog;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.helpers.ShooterLogPeriodHelpers;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.models.ipsc.competitorlog.response.CompetitorLogResponseHolder;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.services.IpscCompetitorLogService;
import za.co.hpsc.web.services.IpscCompetitorResultService;
import za.co.hpsc.web.services.TransactionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Default {@link IpscCompetitorLogService}, calculating competitor log results from the persisted
 * {@link CompetitorResult}s of a log's matches and reading them back from the persisted {@link CompetitorLog}s.
 *
 * @since 16.1.0
 */
@Service
public class IpscCompetitorLogServiceImpl implements IpscCompetitorLogService {
    /** How long after an overall was calculated an update to its source data must be to force a recalculation. */
    private static final Duration RECALCULATION_THRESHOLD = Duration.ofMinutes(5);

    /**
     * A competitor in a division, which is what a competitor log is for: a competitor has one in each division they
     * shot in.
     *
     * @param competitorId the identifier of the competitor.
     * @param division     the division.
     */
    private record CompetitorDivision(Long competitorId, Division division) {
    }

    private final ShooterLogPeriodRepository shooterLogPeriodRepository;
    private final CompetitorLogRepository competitorLogRepository;
    private final CompetitorResultRepository competitorResultRepository;
    private final IpscCompetitorResultService ipscCompetitorResultService;
    private final TransactionService transactionService;
    private final StartupRecalculationStatus startupRecalculationStatus;

    public IpscCompetitorLogServiceImpl(ShooterLogPeriodRepository shooterLogPeriodRepository,
                                            CompetitorLogRepository competitorLogRepository,
                                            CompetitorResultRepository competitorResultRepository,
                                            IpscCompetitorResultService ipscCompetitorResultService,
                                            TransactionService transactionService,
                                            StartupRecalculationStatus startupRecalculationStatus) {
        this.shooterLogPeriodRepository = shooterLogPeriodRepository;
        this.competitorLogRepository = competitorLogRepository;
        this.competitorResultRepository = competitorResultRepository;
        this.ipscCompetitorResultService = ipscCompetitorResultService;
        this.transactionService = transactionService;
        this.startupRecalculationStatus = startupRecalculationStatus;
    }

    @Override
    public CompetitorLogResponseHolder calculateCompetitorLog(Long shooterLogPeriodId) throws NonFatalException {
        startupRecalculationStatus.ensureNotRunning();
        ShooterLogPeriod shooterLogPeriod = findShooterLogPeriodOrThrow(shooterLogPeriodId);
        // A match can be rescheduled after it was added to the log, so check the dates again before using any of them.
        // The competitor logs were calculated from matches that are no longer all within the dates, and cannot be
        // calculated again, so they are deleted rather than left to be read as if they were still right
        try {
            ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod);
        } catch (ValidationException e) {
            transactionService.replaceCompetitorLogResults(List.of(),
                    competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriodId));
            throw e;
        }
        List<Long> matchIds = matchesOf(shooterLogPeriod).stream().map(IpscMatch::getId).toList();

        Map<CompetitorDivision, List<CompetitorResult>> resultsByCompetitorDivision = new LinkedHashMap<>();
        if (!matchIds.isEmpty()) {
            // The competitor results of each match are calculated first, so they are up to date: calculating returns
            // them as they are when they already are
            for (Long matchId : matchIds) {
                ipscCompetitorResultService.calculateMatchCompetitorResult(matchId);
            }
            for (CompetitorResult competitorResult : competitorResultRepository.findAllByMatchIdInWithDetails(matchIds)) {
                // Competitors are included whether or not they are verified. A result without a percentage, as the
                // competitor did not score, is kept with the competitor's others in the division, where it counts as
                // a percentage of zero
                resultsByCompetitorDivision
                        .computeIfAbsent(new CompetitorDivision(competitorResult.getCompetitor().getId(),
                                competitorResult.getDivision()), key -> new ArrayList<>())
                        .add(competitorResult);
            }
            // A competitor who scored in none of their matches in a division did not take part in it, so has no
            // competitor log for it
            resultsByCompetitorDivision.values().removeIf(results -> results.stream().noneMatch(this::hasPercentage));
        }

        // Competitor logs already calculated, found by their competitor and division, so calculating again updates
        // them
        Map<CompetitorDivision, CompetitorLog> existingByCompetitorDivision = new HashMap<>();
        for (CompetitorLog existing : competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriodId)) {
            existingByCompetitorDivision.put(
                    new CompetitorDivision(existing.getCompetitor().getId(), existing.getDivision()), existing);
        }

        if (isUpToDate(shooterLogPeriod, resultsByCompetitorDivision, existingByCompetitorDivision)) {
            return readCompetitorLogResults(shooterLogPeriodId);
        }

        // A competitor has one competitor log in each division they shot in, calculated from their matches in that
        // division alone, and is ranked against the others in the division, regardless of competitor category, which
        // is taken from their most recent match in it. A match's scheduled date and a result's category are never
        // null: both columns are NOT NULL
        Map<Division, List<CompetitorLog>> groups = new LinkedHashMap<>();
        LocalDateTime dateCalculated = LocalDateTime.now();
        for (Map.Entry<CompetitorDivision, List<CompetitorResult>> entry : resultsByCompetitorDivision.entrySet()) {
            List<CompetitorResult> results = entry.getValue();
            CompetitorResult latest = results.stream()
                    .max(Comparator.comparing((CompetitorResult result) -> result.getMatch().getScheduledDate())
                            .thenComparing(CompetitorResult::getId))
                    .orElseThrow();

            CompetitorLog overall = existingByCompetitorDivision.getOrDefault(entry.getKey(), new CompetitorLog());
            overall.setShooterLogPeriod(shooterLogPeriod);
            overall.setCompetitor(latest.getCompetitor());
            overall.setCompetitorCategory(latest.getCompetitorCategory());
            overall.setDivision(entry.getKey().division());
            List<CompetitorResult> bestResults = bestResults(results, shooterLogPeriod);
            overall.setPercentageInLog(averagePercentage(bestResults));
            overall.setMatches(matchesOfResults(bestResults));
            overall.setDateCalculated(dateCalculated);
            groups.computeIfAbsent(entry.getKey().division(), group -> new ArrayList<>()).add(overall);
        }

        List<CompetitorLog> toSave = new ArrayList<>();
        for (List<CompetitorLog> group : groups.values()) {
            rank(group);
            toSave.addAll(group);
        }
        // A competitor who no longer has a result in a division in the log no longer has a competitor log in it
        List<CompetitorLog> toDelete = existingByCompetitorDivision.entrySet().stream()
                .filter(existing -> !resultsByCompetitorDivision.containsKey(existing.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        transactionService.replaceCompetitorLogResults(toSave, toDelete);

        return readCompetitorLogResults(shooterLogPeriodId);
    }

    @Override
    public CompetitorLogResponseHolder getCompetitorLogResults(Long shooterLogPeriodId) throws NonFatalException {
        startupRecalculationStatus.ensureNotRunning();
        // Calculating returns the stored results as they are when they are up to date, and recalculates them first
        // when they are not. A calculation is refused for a period with a match outside its dates, and deletes its
        // competitor logs, so there are none to return
        try {
            return calculateCompetitorLog(shooterLogPeriodId);
        } catch (ValidationException e) {
            return readCompetitorLogResults(shooterLogPeriodId);
        }
    }

    /**
     * Reads the stored competitor logs of one shooter log period, as they are.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to read the competitor logs of.
     * @return the shooter log period, linked to its stored competitor logs.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     */
    private CompetitorLogResponseHolder readCompetitorLogResults(Long shooterLogPeriodId) throws NonFatalException {
        ShooterLogPeriod shooterLogPeriod = findShooterLogPeriodOrThrow(shooterLogPeriodId);
        List<CompetitorLogResponse> competitorLogResults =
                competitorLogRepository.findAllByShooterLogPeriodIdWithDetails(shooterLogPeriodId).stream()
                        .map(CompetitorLogResponse::new)
                        .toList();
        return new CompetitorLogResponseHolder(new ShooterLogPeriodResponse(shooterLogPeriod), competitorLogResults);
    }

    @Override
    public List<CompetitorLogResponseHolder> getAllCompetitorLogResults() {
        startupRecalculationStatus.ensureNotRunning();
        // Each period's competitor logs are brought up to date first, which leaves them as they are when they already
        // are. A period with a match outside its dates cannot be calculated, and its competitor logs are deleted
        for (ShooterLogPeriod shooterLogPeriod : shooterLogPeriodRepository.findAllWithMatches()) {
            try {
                calculateCompetitorLog(shooterLogPeriod.getId());
            } catch (ValidationException e) {
                // Left as it is
            }
        }
        // Grouped by shooter log period ID, so a log without overall results is still returned, with none
        Map<Long, List<CompetitorLogResponse>> overallResultsByShooterLogPeriodId = new HashMap<>();
        for (CompetitorLog competitorLog : competitorLogRepository.findAllWithDetails()) {
            overallResultsByShooterLogPeriodId
                    .computeIfAbsent(competitorLog.getShooterLogPeriod().getId(), id -> new ArrayList<>())
                    .add(new CompetitorLogResponse(competitorLog));
        }

        return shooterLogPeriodRepository.findAllWithMatches().stream()
                .map(shooterLogPeriod -> new CompetitorLogResponseHolder(new ShooterLogPeriodResponse(shooterLogPeriod),
                        overallResultsByShooterLogPeriodId.getOrDefault(shooterLogPeriod.getId(), List.of())))
                .toList();
    }

    /**
     * Finds a shooter log period with its matches, or throws if there is none.
     *
     * @param shooterLogPeriodId the identifier of the shooter log period to find.
     * @return the shooter log period.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     */
    private ShooterLogPeriod findShooterLogPeriodOrThrow(Long shooterLogPeriodId) throws NonFatalException {
        return shooterLogPeriodRepository.findByIdWithMatches(shooterLogPeriodId)
                .orElseThrow(() -> new NonFatalException("No shooter log period found with ID " + shooterLogPeriodId));
    }

    /**
     * The matches a shooter log period covers.
     *
     * @param shooterLogPeriod the shooter log period.
     * @return the log's matches, or an empty list if its matches were not loaded.
     */
    private List<IpscMatch> matchesOf(ShooterLogPeriod shooterLogPeriod) {
        return (shooterLogPeriod.getMatches() == null) ? List.of() : shooterLogPeriod.getMatches();
    }

    /**
     * Whether a shooter log period's competitor logs are up to date: exactly the competitors with a match competitor in
     * a division in the log have one for it, each has been calculated, and none of the match competitors, the shooter log period or its matches was
     * updated at least {@link #RECALCULATION_THRESHOLD} after the oldest overall was calculated. A match updated
     * within the log's dates, such as one rescheduled to another day, can change which of a competitor's matches is
     * the most recent.
     *
     * @param shooterLogPeriod            the shooter log period the overall results are for.
     * @param resultsByCompetitorDivision  the log's match competitors, by competitor and division.
     * @param existingByCompetitorDivision the log's existing competitor logs, by competitor and division.
     * @return {@code true} if the overall results can be returned as they are; {@code false} if they must be
     * recalculated.
     */
    private boolean isUpToDate(ShooterLogPeriod shooterLogPeriod,
                               Map<CompetitorDivision, List<CompetitorResult>> resultsByCompetitorDivision,
                               Map<CompetitorDivision, CompetitorLog> existingByCompetitorDivision) {
        if (!resultsByCompetitorDivision.keySet().equals(existingByCompetitorDivision.keySet())) {
            return false;
        }
        if (existingByCompetitorDivision.isEmpty()) {
            // No competitors, so there is nothing to calculate
            return true;
        }

        LocalDateTime oldestCalculated = null;
        for (Map.Entry<CompetitorDivision, CompetitorLog> entry : existingByCompetitorDivision.entrySet()) {
            CompetitorLog existing = entry.getValue();
            if (existing.getDateCalculated() == null) {
                return false;
            }
            // An overall calculated before its matches were recorded, or from other matches, is out of date
            Set<Long> expectedMatchIds = matchesOfResults(bestResults(resultsByCompetitorDivision.get(entry.getKey()), shooterLogPeriod))
                    .stream().map(IpscMatch::getId).collect(Collectors.toSet());
            Set<Long> recordedMatchIds = (existing.getMatches() == null) ? Set.of()
                    : existing.getMatches().stream().map(IpscMatch::getId)
                    .collect(Collectors.toSet());
            if (!expectedMatchIds.equals(recordedMatchIds)) {
                return false;
            }
            if ((oldestCalculated == null) || existing.getDateCalculated().isBefore(oldestCalculated)) {
                oldestCalculated = existing.getDateCalculated();
            }
        }

        for (List<CompetitorResult> results : resultsByCompetitorDivision.values()) {
            for (CompetitorResult result : results) {
                if (isUpdatedSignificantlyAfter(result.getDateUpdated(), oldestCalculated)) {
                    return false;
                }
            }
        }
        for (IpscMatch match : matchesOf(shooterLogPeriod)) {
            if (isUpdatedSignificantlyAfter(match.getDateUpdated(), oldestCalculated)) {
                return false;
            }
        }
        return !isUpdatedSignificantlyAfter(shooterLogPeriod.getDateUpdated(), oldestCalculated);
    }

    private boolean isUpdatedSignificantlyAfter(@Nullable LocalDateTime dateUpdated, LocalDateTime dateCalculated) {
        return (dateUpdated != null)
                && (Duration.between(dateCalculated, dateUpdated).compareTo(RECALCULATION_THRESHOLD) >= 0);
    }

    /**
     * Whether a competitor result has a percentage: the competitor scored in the match, and had a percentage.
     *
     * @param competitorResult the competitor result.
     * @return {@code true} if the competitor result has a percentage in the log.
     */
    private boolean hasPercentage(CompetitorResult competitorResult) {
        return competitorResult.getPercentageInLog() != null;
    }

    /**
     * The percentage a competitor result counts for: its percentage in the log, or zero if it has none, as the
     * competitor did not score in the match. The zero only counts towards the average of a competitor who scored in
     * another match of the division: it is never stored, as a result without a percentage has none of its own.
     *
     * @param competitorResult the competitor result.
     * @return the percentage, never {@code null}.
     */
    private BigDecimal percentageOf(CompetitorResult competitorResult) {
        return hasPercentage(competitorResult) ? competitorResult.getPercentageInLog()
                : BigDecimal.ZERO.setScale(IpscConstants.PERCENTAGE_SCALE, RoundingMode.UNNECESSARY);
    }

    /**
     * Picks the results that count towards a competitor's overall: their
     * highest percentages across the matches of a shooter log period, or all of them if they have fewer. How many count is
     * the log's best matches count, or the number of matches in the log if it has none. Equal percentages are taken
     * from the most recent match first, so the same results are picked every time.
     *
     * <p>
     * A result without a percentage counts as a percentage of zero, so it is only picked when there are fewer results
     * with a percentage than results that count.
     * </p>
     *
     * @param results    the competitor's competitor results in the log.
     * @param shooterLogPeriod the shooter log period, whose best matches count says how many results count.
     * @return the best results, highest percentage first.
     */
    private List<CompetitorResult> bestResults(List<CompetitorResult> results, ShooterLogPeriod shooterLogPeriod) {
        int limit = (shooterLogPeriod.getBestMatchesCount() == null) ? matchesOf(shooterLogPeriod).size()
                : shooterLogPeriod.getBestMatchesCount();
        return results.stream()
                .sorted(Comparator.comparing(this::percentageOf, Comparator.reverseOrder())
                        .thenComparing(result -> result.getMatch().getScheduledDate(), Comparator.reverseOrder())
                        .thenComparing(CompetitorResult::getId))
                .limit(limit)
                .toList();
    }

    /**
     * The matches the given match competitors are from, each once.
     *
     * <p>
     * Matches are told apart by identifier rather than by {@code equals}: {@link IpscMatch}'s generated {@code equals}
     * and {@code hashCode} read its lazily loaded club, which fails with a {@code LazyInitializationException} once the
     * persistence session has closed.
     * </p>
     *
     * @param results the match competitors.
     * @return the results' matches, as a new modifiable list, in the order of the results.
     */
    private List<IpscMatch> matchesOfResults(List<CompetitorResult> results) {
        Map<Long, IpscMatch> matchesById = new LinkedHashMap<>();
        for (CompetitorResult result : results) {
            matchesById.putIfAbsent(result.getMatch().getId(), result.getMatch());
        }
        return new ArrayList<>(matchesById.values());
    }

    /**
     * Averages the percentages of the results that count towards a competitor's overall.
     *
     * @param bestResults the competitor's best results, as picked by {@link #bestResults(List, ShooterLogPeriod)}.
     * @return the average of the results' percentages, cut off at {@link IpscConstants#PERCENTAGE_SCALE} decimal
     * places rather than rounded, so it is never rounded up, or {@code null} if there are no results.
     */
    @Nullable private BigDecimal averagePercentage(List<CompetitorResult> bestResults) {
        if (bestResults.isEmpty()) {
            return null;
        }
        BigDecimal sum = bestResults.stream().map(this::percentageOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(bestResults.size()), IpscConstants.PERCENTAGE_SCALE,
                RoundingMode.DOWN);
    }

    /**
     * Ranks a group of overall results by overall percentage, highest first, setting each one's rank. Competitors on an
     * equal percentage share a rank and the next rank is skipped, so percentages of 90, 90 and 80 rank 1, 1 and 3. An
     * overall without a percentage is not ranked, for the same reason {@link #averagePercentage} tolerates a missing
     * percentage: it can only come from a row whose match competitors have no percentage.
     *
     * @param group the overall results to rank, which are in the same division, whatever their competitor category.
     */
    private void rank(List<CompetitorLog> group) {
        List<CompetitorLog> scored = group.stream()
                .filter(overall -> overall.getPercentageInLog() != null)
                .sorted(Comparator.comparing(CompetitorLog::getPercentageInLog, Comparator.reverseOrder()))
                .toList();
        group.forEach(overall -> overall.setRankInLog(null));
        int rank = 0;
        for (int index = 0; index < scored.size(); index++) {
            boolean tiedWithPrevious = (index > 0)
                    && (scored.get(index).getPercentageInLog()
                    .compareTo(scored.get(index - 1).getPercentageInLog()) == 0);
            if (!tiedWithPrevious) {
                rank = index + 1;
            }
            scored.get(index).setRankInLog(rank);
        }
    }
}
