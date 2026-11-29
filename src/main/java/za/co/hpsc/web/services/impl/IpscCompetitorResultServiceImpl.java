package za.co.hpsc.web.services.impl;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import za.co.hpsc.web.configs.StartupRecalculationStatus;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.MatchCompetitor;
import za.co.hpsc.web.domain.CompetitorResult;
import za.co.hpsc.web.enums.Division;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorMatchResultResponse;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResponseHolder;
import za.co.hpsc.web.models.ipsc.competitorresult.response.CompetitorResultResponse;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.CompetitorResultRepository;
import za.co.hpsc.web.services.IpscCompetitorResultService;
import za.co.hpsc.web.services.TransactionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Default {@link IpscCompetitorResultService}, reading competitor results from the persisted {@link CompetitorResult}s.
 *
 * @since 15.0.0
 */
@Service
public class IpscCompetitorResultServiceImpl implements IpscCompetitorResultService {
    /**
     * How long after the results were calculated the match or one of its competitors must have been updated for the
     * results to be recalculated. A smaller difference is treated as no change, so updates made around the time of
     * the calculation, or lost to a database's timestamp rounding, do not trigger one.
     */
    private static final Duration RECALCULATION_THRESHOLD = Duration.ofMinutes(5);

    private final IpscMatchRepository ipscMatchRepository;
    private final CompetitorResultRepository competitorResultRepository;
    private final MatchCompetitorRepository matchCompetitorRepository;
    private final TransactionService transactionService;
    private final StartupRecalculationStatus startupRecalculationStatus;

    public IpscCompetitorResultServiceImpl(IpscMatchRepository ipscMatchRepository,
                                        CompetitorResultRepository competitorResultRepository,
                                        MatchCompetitorRepository matchCompetitorRepository,
                                        TransactionService transactionService,
                                        StartupRecalculationStatus startupRecalculationStatus) {
        this.ipscMatchRepository = ipscMatchRepository;
        this.competitorResultRepository = competitorResultRepository;
        this.matchCompetitorRepository = matchCompetitorRepository;
        this.transactionService = transactionService;
        this.startupRecalculationStatus = startupRecalculationStatus;
    }

    @Override
    public CompetitorResponseHolder calculateMatchCompetitorResult(Long matchId) throws NonFatalException {
        startupRecalculationStatus.ensureNotRunning();
        IpscMatch match = findMatchOrThrow(matchId);
        // Competitors are included whether or not they are verified. Competitors without points (none, or 0) did not
        // score, so they get no percentage and are not ranked against the others
        List<MatchCompetitor> matchCompetitors = matchCompetitorRepository.findAllByMatchIdWithCompetitorAndMatch(matchId);
        Set<Long> matchCompetitorIds = new HashSet<>();
        for (MatchCompetitor matchCompetitor : matchCompetitors) {
            matchCompetitorIds.add(matchCompetitor.getId());
        }

        // Results already calculated, found by their match competitor, so calculating again updates them. A result
        // whose match competitor is no longer in the match is stale and removed.
        Map<Long, CompetitorResult> existingByMatchCompetitorId = new HashMap<>();
        List<CompetitorResult> staleCompetitorResults = new ArrayList<>();
        for (CompetitorResult existing : competitorResultRepository.findAllByMatchIdWithDetails(matchId)) {
            Long matchCompetitorId = existing.getMatchCompetitor().getId();
            if (matchCompetitorIds.contains(matchCompetitorId)) {
                existingByMatchCompetitorId.put(matchCompetitorId, existing);
            } else {
                staleCompetitorResults.add(existing);
            }
        }

        if (staleCompetitorResults.isEmpty() && isUpToDate(match, matchCompetitors, existingByMatchCompetitorId)) {
            return readCompetitorResults(matchId);
        }

        // Competitors are ranked against the others in their firearm type and division, regardless of competitor
        // category
        Map<ResultGroup, List<MatchCompetitor>> groups = new LinkedHashMap<>();
        for (MatchCompetitor matchCompetitor : matchCompetitors) {
            groups.computeIfAbsent(new ResultGroup(matchCompetitor.getFirearmType(), matchCompetitor.getDivision()),
                    group -> new ArrayList<>()).add(matchCompetitor);
        }

        LocalDateTime dateCalculated = LocalDateTime.now();
        List<CompetitorResult> competitorResults = new ArrayList<>();
        for (List<MatchCompetitor> group : groups.values()) {
            Map<Long, Integer> ranks = rank(group);

            for (MatchCompetitor matchCompetitor : group) {
                CompetitorResult competitorResult = existingByMatchCompetitorId
                        .getOrDefault(matchCompetitor.getId(), new CompetitorResult());
                competitorResult.setMatch(match);
                competitorResult.setCompetitor(matchCompetitor.getCompetitor());
                competitorResult.setMatchCompetitor(matchCompetitor);
                competitorResult.setCompetitorCategory(matchCompetitor.getCompetitorCategory());
                competitorResult.setDivision(matchCompetitor.getDivision());
                competitorResult.setRankInLog(ranks.get(matchCompetitor.getId()));
                competitorResult.setPercentageInLog(isRanked(matchCompetitor)
                        ? matchCompetitor.getPercentage().multiply(BigDecimal.valueOf(100))
                        .setScale(IpscConstants.PERCENTAGE_SCALE, RoundingMode.DOWN)
                        : null);
                competitorResult.setDateCalculated(dateCalculated);
                competitorResults.add(competitorResult);
            }
        }
        transactionService.replaceCompetitorResults(competitorResults, staleCompetitorResults);

        return readCompetitorResults(matchId);
    }

    /**
     * Whether a match competitor is ranked: they scored, and have a percentage to rank them by.
     *
     * @param matchCompetitor the match competitor to check.
     * @return {@code true} if the match competitor has points above zero and a percentage.
     */
    private boolean isRanked(MatchCompetitor matchCompetitor) {
        return hasPoints(matchCompetitor) && (matchCompetitor.getPercentage() != null);
    }

    /**
     * Whether a match competitor scored: their points are present and above zero.
     *
     * @param matchCompetitor the match competitor to check.
     * @return {@code true} if the match competitor has points above zero.
     */
    private boolean hasPoints(MatchCompetitor matchCompetitor) {
        return (matchCompetitor.getPoints() != null) && (matchCompetitor.getPoints().signum() > 0);
    }

    @Override
    public CompetitorResponseHolder getCompetitorResults(Long matchId) throws NonFatalException {
        // Calculating returns the stored results as they are when they are up to date, and recalculates them first
        // when they are not, so what is returned is always current
        return calculateMatchCompetitorResult(matchId);
    }

    /**
     * Reads the stored competitor results of one match, as they are.
     *
     * @param matchId the identifier of the match to read the results of.
     * @return the match, linked to its stored competitor results.
     * @throws NonFatalException if no match with {@code matchId} exists.
     */
    private CompetitorResponseHolder readCompetitorResults(Long matchId) throws NonFatalException {
        IpscMatch match = findMatchOrThrow(matchId);
        List<CompetitorResultResponse> competitorResults =
                competitorResultRepository.findAllByMatchIdWithDetails(matchId).stream()
                        .map(CompetitorResultResponse::new)
                        .toList();
        return new CompetitorResponseHolder(new CompetitorMatchResultResponse(match), competitorResults);
    }

    @Override
    public List<CompetitorResponseHolder> getAllCompetitorResults() {
        startupRecalculationStatus.ensureNotRunning();
        // Each match's results are brought up to date first, which leaves them as they are when they already are
        for (IpscMatch match : ipscMatchRepository.findAll(Sort.by("scheduledDate", "id"))) {
            calculateMatchCompetitorResult(match.getId());
        }

        // Grouped by match ID, so a match without results is still returned, with none
        Map<Long, List<CompetitorResultResponse>> competitorResultsByMatchId = new HashMap<>();
        for (CompetitorResult competitorResult : competitorResultRepository.findAllWithDetails()) {
            competitorResultsByMatchId
                    .computeIfAbsent(competitorResult.getMatch().getId(), id -> new ArrayList<>())
                    .add(new CompetitorResultResponse(competitorResult));
        }

        return ipscMatchRepository.findAll(Sort.by("scheduledDate", "id")).stream()
                .map(match -> new CompetitorResponseHolder(new CompetitorMatchResultResponse(match),
                        competitorResultsByMatchId.getOrDefault(match.getId(), List.of())))
                .toList();
    }

    /**
     * Finds a match, or throws if there is none.
     *
     * @param matchId the identifier of the match to find.
     * @return the match.
     * @throws NonFatalException if no match with {@code matchId} exists.
     */
    private IpscMatch findMatchOrThrow(Long matchId) throws NonFatalException {
        return ipscMatchRepository.findById(matchId)
                .orElseThrow(() -> new NonFatalException("No IPSC match found with ID " + matchId));
    }

    /**
     * Whether a match's competitor results are up to date: every match competitor has a result, each result has been
     * calculated and is ranked only if the competitor scored, and neither the match nor any competitor was updated at least {@link #RECALCULATION_THRESHOLD}
     * after the oldest result was calculated.
     *
     * @param match                       the match the results are for.
     * @param matchCompetitors            the match's competitors.
     * @param existingByMatchCompetitorId the match's existing results, by match competitor ID.
     * @return {@code true} if the results can be returned as they are; {@code false} if they must be recalculated.
     */
    private boolean isUpToDate(IpscMatch match, List<MatchCompetitor> matchCompetitors,
                               Map<Long, CompetitorResult> existingByMatchCompetitorId) {
        LocalDateTime oldestCalculated = null;
        for (MatchCompetitor matchCompetitor : matchCompetitors) {
            CompetitorResult existing = existingByMatchCompetitorId.get(matchCompetitor.getId());
            if ((existing == null) || (existing.getDateCalculated() == null)) {
                return false;
            }
            // Only a competitor who scored is ranked, so a result whose rank no longer fits the competitor's points,
            // such as after the points were cleared or entered, is out of date whatever it was calculated
            boolean hasRank = existing.getRankInLog() != null;
            if (hasRank != isRanked(matchCompetitor)) {
                return false;
            }
            if ((oldestCalculated == null) || existing.getDateCalculated().isBefore(oldestCalculated)) {
                oldestCalculated = existing.getDateCalculated();
            }
        }
        if (oldestCalculated == null) {
            // No competitors, so there is nothing to calculate
            return true;
        }

        if (isUpdatedSignificantlyAfter(match.getDateUpdated(), oldestCalculated)) {
            return false;
        }
        for (MatchCompetitor matchCompetitor : matchCompetitors) {
            if (isUpdatedSignificantlyAfter(matchCompetitor.getDateUpdated(), oldestCalculated)) {
                return false;
            }
        }
        return true;
    }

    private boolean isUpdatedSignificantlyAfter(LocalDateTime dateUpdated, LocalDateTime dateCalculated) {
        return (dateUpdated != null)
                && (Duration.between(dateCalculated, dateUpdated).compareTo(RECALCULATION_THRESHOLD) >= 0);
    }

    /**
     * Ranks a group of match competitors by their percentage, highest first. Competitors on an equal percentage share a
     * rank and the next rank is skipped, so percentages of 90, 90 and 80 rank 1, 1 and 3.
     *
     * @param group the match competitors to rank, who shot the same firearm type and division, whatever their
     *              competitor category. Those without points, or a percentage, are left out, and so are not ranked.
     * @return each match competitor's rank, by match competitor ID, without one for a match competitor that is not
     * ranked.
     */
    private Map<Long, Integer> rank(List<MatchCompetitor> group) {
        List<MatchCompetitor> scored = group.stream()
                .filter(this::isRanked)
                .sorted(Comparator.comparing(MatchCompetitor::getPercentage, Comparator.reverseOrder()))
                .toList();
        Map<Long, Integer> ranks = new HashMap<>();
        int rank = 0;
        for (int index = 0; index < scored.size(); index++) {
            boolean tiedWithPrevious = (index > 0)
                    && (scored.get(index).getPercentage().compareTo(scored.get(index - 1).getPercentage()) == 0);
            if (!tiedWithPrevious) {
                rank = index + 1;
            }
            ranks.put(scored.get(index).getId(), rank);
        }
        return ranks;
    }

    /** The firearm type and division that match competitors are ranked within. */
    private record ResultGroup(FirearmType firearmType, Division division) {
    }
}
