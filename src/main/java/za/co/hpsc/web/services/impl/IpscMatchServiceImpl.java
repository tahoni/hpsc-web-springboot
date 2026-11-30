package za.co.hpsc.web.services.impl;

import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MappingIterator;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvReadException;
import tools.jackson.dataformat.csv.CsvSchema;
import za.co.hpsc.web.constants.IpscConstants;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.enums.FirearmType;
import za.co.hpsc.web.enums.MatchCategory;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.helpers.ShooterLogPeriodHelpers;
import za.co.hpsc.web.mappers.MatchMapper;
import za.co.hpsc.web.models.ipsc.match.request.MatchPatchRequest;
import za.co.hpsc.web.models.ipsc.match.request.MatchRequest;
import za.co.hpsc.web.models.ipsc.match.request.MatchRequestCsvMixIn;
import za.co.hpsc.web.models.ipsc.match.response.MatchResponse;
import za.co.hpsc.web.models.ipsc.match.response.MatchRow;
import za.co.hpsc.web.models.ipsc.match.response.MatchBulkResponse;
import za.co.hpsc.web.models.ipsc.match.response.MatchBulkResponseHolder;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.MatchCompetitorRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.services.IpscMatchService;
import za.co.hpsc.web.services.TransactionService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static za.co.hpsc.web.utils.StringUtil.hasText;

@Slf4j
@Service
public class IpscMatchServiceImpl implements IpscMatchService {
    /** Reads the CSV rows. Jackson 3 mappers are immutable and thread-safe, so one is shared. */
    private static final CsvMapper CSV_MAPPER = CsvMapper.builder()
            .addMixIn(MatchRequest.class, MatchRequestCsvMixIn.class)
            .build();
    /** The schema for the CSV rows: the columns come from the header row, so the UpperCamelCase names bound by the mix-in are matched directly. */
    private static final CsvSchema CSV_SCHEMA = CsvSchema.emptySchema().withHeader();

    private final IpscMatchRepository ipscMatchRepository;
    private final MatchCompetitorRepository matchCompetitorRepository;
    private final ShooterLogPeriodRepository shooterLogPeriodRepository;
    private final MatchMapper matchMapper;
    private final TransactionService transactionService;

    public IpscMatchServiceImpl(IpscMatchRepository ipscMatchRepository,
                                 MatchCompetitorRepository matchCompetitorRepository,
                                 ShooterLogPeriodRepository shooterLogPeriodRepository,
                                 MatchMapper matchMapper,
                                 TransactionService transactionService) {
        this.ipscMatchRepository = ipscMatchRepository;
        this.matchCompetitorRepository = matchCompetitorRepository;
        this.shooterLogPeriodRepository = shooterLogPeriodRepository;
        this.matchMapper = matchMapper;
        this.transactionService = transactionService;
    }

    @Override
    public MatchResponse createMatch(MatchRequest request) {
        return toResponse(transactionService.saveMatch(newMatch(request)));
    }

    @Override
    public MatchBulkResponseHolder createMatches(String csvData) throws FatalException {
        if (!hasText(csvData)) {
            log.error("The provided csv data is null or empty.");
            throw new ValidationException("CSV data cannot be null or blank.");
        }

        List<MatchRequest> matchRequests = readMatches(csvData);

        // Each row is saved in its own transaction, so a bad row is reported and skipped without affecting the others
        List<MatchResponse> matchResponses = new ArrayList<>();
        List<MatchBulkResponse> results = new ArrayList<>();
        int rowNumber = 0;
        for (MatchRequest matchRequest : matchRequests) {
            rowNumber++;
            try {
                MatchResponse saved = toResponse(transactionService.saveMatch(newMatch(matchRequest)));
                matchResponses.add(saved);
                results.add(new MatchBulkResponse(rowNumber, true, "", saved, null));
            } catch (ValidationException | NonFatalException e) {
                log.warn("Match row {} skipped due to error: {}", rowNumber, e.getMessage());
                results.add(failedRow(rowNumber, e.getMessage(), matchRequest));
            } catch (DataIntegrityViolationException e) {
                log.warn("Match row {} skipped due to a data integrity violation: {}", rowNumber, e.getMessage());
                results.add(failedRow(rowNumber, "The match conflicts with an existing record.", matchRequest));
            }
        }

        return new MatchBulkResponseHolder(matchResponses, results);
    }

    /**
     * Builds the outcome reported for a bulk import row that could not be imported: the message and every value the
     * row supplied, with missing ones as empty strings.
     *
     * @param rowNumber the row's position among the CSV's data rows, starting at 1.
     * @param message   the reason the row was not imported.
     * @param request   the request read from the row, as supplied; may be null, in which case every value is empty.
     * @return an unsuccessful {@link MatchBulkResponse} with the message, a {@code null} match and the row's values.
     */
    protected MatchBulkResponse failedRow(int rowNumber, String message, MatchRequest request) {
        return new MatchBulkResponse(rowNumber, false, message, null, new MatchRow(request));
    }

    @Override
    public MatchResponse updateMatch(Long matchId, MatchRequest request) {
        validateForCreate(request);
        IpscMatch match = findMatchOrThrow(matchId);

        LocalDate previousDate = match.getScheduledDate().toLocalDate();
        matchMapper.applyFields(match, request);
        validateWithinShooterLogPeriodDates(match, previousDate);
        return toResponseWithWarnings(transactionService.saveMatch(match), previousDate);
    }

    @Override
    public MatchResponse patchMatch(Long matchId, MatchPatchRequest request) {
        IpscMatch match = findMatchOrThrow(matchId);

        LocalDate previousDate = match.getScheduledDate().toLocalDate();
        matchMapper.applyPatchFields(match, request);
        validateWithinShooterLogPeriodDates(match, previousDate);

        return toResponseWithWarnings(transactionService.saveMatch(match), previousDate);
    }

    @Override
    public MatchResponse getMatch(Long matchId) {
        IpscMatch match = findMatchOrThrow(matchId);
        MatchResponse response = toResponse(match);
        for (ShooterLogPeriod shooterLogPeriod : shooterLogPeriodRepository.findAllByMatchesId(matchId)) {
            addWarningIfOutsideDates(response, match, shooterLogPeriod);
        }
        return response;
    }

    @Override
    public List<MatchResponse> getAllMatches() {
        List<IpscMatch> matches = ipscMatchRepository.findAllWithClub();
        Map<Long, MatchResponse> responsesById = new LinkedHashMap<>();
        for (IpscMatch match : matches) {
            responsesById.put(match.getId(), toResponse(match));
        }

        // One query for every log's matches, rather than one per match.
        for (ShooterLogPeriod shooterLogPeriod : shooterLogPeriodRepository.findAllWithMatches()) {
            for (IpscMatch logMatch : shooterLogPeriod.getMatches()) {
                MatchResponse response = responsesById.get(logMatch.getId());
                if (response != null) {
                    addWarningIfOutsideDates(response, logMatch, shooterLogPeriod);
                }
            }
        }
        return new ArrayList<>(responsesById.values());
    }

    @Override
    public void deleteMatch(Long matchId) {
        IpscMatch match = findMatchOrThrow(matchId);

        if (matchCompetitorRepository.existsByMatchId(matchId)) {
            throw new ValidationException("Match with ID " + matchId
                    + " cannot be deleted: it has recorded competitor results.");
        }
        if (shooterLogPeriodRepository.existsByMatchesId(matchId)) {
            throw new ValidationException("Match with ID " + matchId
                    + " cannot be deleted: it is referenced by shooter log periods.");
        }

        // TransactionService flushes the delete before committing, so a reference
        // added by another transaction since the checks above surfaces here and is reported as a
        // 400, not a 500.
        try {
            transactionService.deleteMatch(match);
        } catch (DataIntegrityViolationException e) {
            throw new ValidationException("Match with ID " + matchId
                    + " cannot be deleted: it is referenced by other records.", e);
        }
    }

    /**
     * Validates a request and builds the new, not yet persisted, match it describes.
     *
     * @param request the match to build. Must carry a match name, date and firearm
     *                type/category.
     * @return the new match, with a {@code null} ID.
     * @throws ValidationException if a required field is missing, or the firearm type/category
     *                             doesn't match a known {@link FirearmType}/{@link MatchCategory}.
     * @throws NonFatalException   if the request's club name doesn't match an existing club, or no
     *                             club exists for {@link IpscConstants#DEFAULT_MATCH_CLUB_IDENTIFIER}.
     */
    protected IpscMatch newMatch(MatchRequest request) {
        validateForCreate(request);

        IpscMatch match = new IpscMatch();
        matchMapper.applyFields(match, request);
        return match;
    }

    /**
     * Reads match data from a CSV-formatted string and converts it into a list of
     * {@link MatchRequest} objects, binding the CSV column headers onto each through
     * {@link MatchRequestCsvMixIn}. A header may omit optional columns and unknown columns are ignored.
     *
     * @param csvData the CSV data containing match information, one match per row. Must not be
     *                null or blank.
     * @return a list of {@link MatchRequest} objects parsed from the provided CSV data.
     * @throws ValidationException if the CSV data cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     */
    protected List<MatchRequest> readMatches(@NonNull @NotBlank String csvData) throws FatalException {
        // Read the CSV data using the mapper and schema
        try (MappingIterator<MatchRequest> requestMappingIterator =
                     CSV_MAPPER.readerFor(MatchRequest.class)
                             .with(CSV_SCHEMA)
                             .readValues(csvData)) {
            return requestMappingIterator.readAll();

        } catch (MismatchedInputException | IllegalArgumentException | CsvReadException e) {
            log.error("Error parsing CSV data: {}", e.getMessage(), e);
            throw new ValidationException("Invalid CSV data format: " + e.getMessage(), e);
        } catch (JacksonException e) {
            log.error("Error reading CSV data: {}", e.getMessage(), e);
            throw new FatalException("Error reading CSV data: " + e.getMessage(), e);
        }
    }

    /**
     * Retrieves an existing match or throws if none exists with the given ID.
     *
     * @param matchId the identifier to look up.
     * @return the matching {@link IpscMatch}.
     * @throws NonFatalException if no match with {@code matchId} exists.
     */
    protected IpscMatch findMatchOrThrow(Long matchId) {
        return ipscMatchRepository.findByIdWithClub(matchId)
                .orElseThrow(() -> new NonFatalException("No IPSC match found with ID " + matchId));
    }

    /**
     * Maps a saved match to its response, reporting any shooter log period it is out of step with. A match that moved to
     * another day has just been checked against the logs, so only one left on the same day is looked up: an edit that
     * leaves the date alone is not blocked by a log already out of step, but reports it.
     *
     * @param match        the saved match.
     * @param previousDate the date the match was scheduled for before the edit.
     * @return the mapped {@link MatchResponse}.
     */
    protected MatchResponse toResponseWithWarnings(IpscMatch match, LocalDate previousDate) {
        MatchResponse response = toResponse(match);
        if (match.getScheduledDate().toLocalDate().equals(previousDate)) {
            for (ShooterLogPeriod shooterLogPeriod : shooterLogPeriodRepository.findAllByMatchesId(match.getId())) {
                addWarningIfOutsideDates(response, match, shooterLogPeriod);
            }
        }
        return response;
    }

    /**
     * Adds a warning to a match's response if the match is scheduled outside the dates of a shooter log period that covers it.
     * A log already out of step is reported when the match is read rather than refused, so the match stays readable.
     *
     * @param response   the response to add the warning to.
     * @param match      the match the response was built from.
     * @param shooterLogPeriod a shooter log period that covers the match.
     */
    protected void addWarningIfOutsideDates(MatchResponse response, IpscMatch match, ShooterLogPeriod shooterLogPeriod) {
        ShooterLogPeriodHelpers.describeOutsideDates(match, shooterLogPeriod).ifPresent(response.getMessages()::add);
    }

    /**
     * Checks that rescheduling a match keeps it within the start and end dates of every shooter log period that covers it,
     * both inclusive. Nothing is checked when the match stays on the same day, so a log already left out of step does
     * not block unrelated edits to its match.
     *
     * @param match        the match with its new date applied; must not be null.
     * @param previousDate the date the match was scheduled for before the change; must not be null.
     * @throws ValidationException if the new date is outside the dates of a shooter log period that covers the match.
     */
    protected void validateWithinShooterLogPeriodDates(IpscMatch match, LocalDate previousDate) {
        LocalDate newDate = match.getScheduledDate().toLocalDate();
        if (newDate.equals(previousDate)) {
            return;
        }
        for (ShooterLogPeriod shooterLogPeriod : shooterLogPeriodRepository.findAllByMatchesId(match.getId())) {
            if (!ShooterLogPeriodHelpers.isWithinDates(match, shooterLogPeriod)) {
                throw new ValidationException("Match with ID " + match.getId() + " cannot be rescheduled to " + newDate
                        + ": it is outside the dates " + shooterLogPeriod.getStartDate() + " to " + shooterLogPeriod.getEndDate()
                        + " of shooter log period with ID " + shooterLogPeriod.getId() + ".");
            }
        }
    }

    /**
     * Validates that a request carries every field required to create or fully replace a
     * match: a name, date and firearm type. The club and match category are not required, as each
     * defaults when omitted (see {@link MatchMapper#resolveClub(String)} and {@link MatchMapper#resolveMatchCategory(String)}).
     *
     * @param request the request to validate.
     * @throws ValidationException if a required field is missing.
     */
    protected void validateForCreate(MatchRequest request) {
        if (request == null) {
            throw new ValidationException("Match request cannot be null.");
        }
        request.validate();
    }

    /**
     * Maps a match to the response shape returned by the controller.
     *
     * @param match the match to map.
     * @return the mapped {@link MatchResponse}.
     */
    protected MatchResponse toResponse(IpscMatch match) {
        return new MatchResponse(match);
    }
}
