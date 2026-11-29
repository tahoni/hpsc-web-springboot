package za.co.hpsc.web.services.impl;

import com.fasterxml.jackson.databind.MappingIterator;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvReadException;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import za.co.hpsc.web.constants.SystemConstants;
import za.co.hpsc.web.domain.IpscMatch;
import za.co.hpsc.web.domain.ShooterLogPeriod;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.helpers.ShooterLogPeriodHelpers;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodBulkRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodBulkRequestCsvMixIn;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodPatchRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequest;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.request.ShooterLogPeriodRequestCsvMixIn;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponse;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodBulkResponseHolder;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodRow;
import za.co.hpsc.web.models.ipsc.shooterlogperiod.response.ShooterLogPeriodResponse;
import za.co.hpsc.web.repositories.IpscMatchRepository;
import za.co.hpsc.web.repositories.CompetitorLogRepository;
import za.co.hpsc.web.repositories.ShooterLogPeriodRepository;
import za.co.hpsc.web.services.IpscShooterLogPeriodService;
import za.co.hpsc.web.services.TransactionService;

import java.io.IOException;
import java.util.*;
import java.util.function.BiFunction;

import static za.co.hpsc.web.utils.StringUtil.hasText;

/**
 * Default {@link IpscShooterLogPeriodService}, validating requests and building {@link ShooterLogPeriod}s outside any
 * transaction, then handing them to the {@link TransactionService} to persist.
 *
 * @since 16.1.0
 */
@Slf4j
@Service
public class IpscShooterLogPeriodServiceImpl implements IpscShooterLogPeriodService {
    private final ShooterLogPeriodRepository shooterLogPeriodRepository;
    private final CompetitorLogRepository competitorLogRepository;
    private final IpscMatchRepository ipscMatchRepository;
    private final TransactionService transactionService;

    public IpscShooterLogPeriodServiceImpl(ShooterLogPeriodRepository shooterLogPeriodRepository,
                                     CompetitorLogRepository competitorLogRepository,
                                     IpscMatchRepository ipscMatchRepository,
                                     TransactionService transactionService) {
        this.shooterLogPeriodRepository = shooterLogPeriodRepository;
        this.competitorLogRepository = competitorLogRepository;
        this.ipscMatchRepository = ipscMatchRepository;
        this.transactionService = transactionService;
    }

    @Override
    public ShooterLogPeriodResponse createShooterLogPeriod(ShooterLogPeriodRequest request) {
        validateForCreate(request);

        ShooterLogPeriod shooterLogPeriod = new ShooterLogPeriod();
        applyFields(shooterLogPeriod, request);
        validateMatchesWithinDates(shooterLogPeriod);
        return toResponse(transactionService.saveShooterLogPeriod(shooterLogPeriod));
    }

    @Override
    public ShooterLogPeriodBulkResponseHolder createShooterLogPeriods(String csvData) throws FatalException {
        requireCsvData(csvData);

        // Each row is saved in its own transaction, so a bad row is reported and skipped without affecting the others
        List<ShooterLogPeriodBulkResponse> shooterLogPeriodBulkResponses = new ArrayList<>();
        int rowNumber = 0;
        for (ShooterLogPeriodRequest request : readShooterLogPeriods(csvData)) {
            rowNumber++;
            try {
                shooterLogPeriodBulkResponses.add(
                        new ShooterLogPeriodBulkResponse(rowNumber, true, "", createShooterLogPeriod(request), null));
            } catch (ValidationException | NonFatalException e) {
                log.warn("Shooter log period skipped due to error: {}", e.getMessage());
                shooterLogPeriodBulkResponses.add(new ShooterLogPeriodBulkResponse(rowNumber, false, e.getMessage(), null,
                        new ShooterLogPeriodRow(request)));
            }
        }
        return new ShooterLogPeriodBulkResponseHolder(shooterLogPeriodBulkResponses);
    }

    @Override
    public ShooterLogPeriodBulkResponseHolder updateShooterLogPeriods(String csvData) throws FatalException {
        return updateRows(csvData, this::updateShooterLogPeriod);
    }

    @Override
    public ShooterLogPeriodBulkResponseHolder patchShooterLogPeriods(String csvData) throws FatalException {
        return updateRows(csvData, (shooterLogPeriodId, row) -> {
            ShooterLogPeriodPatchRequest patchRequest = new ShooterLogPeriodPatchRequest();
            patchRequest.setStartDate(row.getStartDate());
            patchRequest.setEndDate(row.getEndDate());
            patchRequest.setBestMatchesCount(row.getBestMatchesCount());
            // A CSV cell cannot tell an empty list from an omitted one, so an empty one leaves the matches unchanged
            patchRequest.setMatchIds(row.getMatchIds().isEmpty() ? null : row.getMatchIds());
            patchRequest.setAddMatchIds(row.getAddMatchIds());
            patchRequest.setRemoveMatchIds(row.getRemoveMatchIds());
            return patchShooterLogPeriod(shooterLogPeriodId, patchRequest);
        }, false);
    }

    @Override
    public ShooterLogPeriodResponse updateShooterLogPeriod(Long shooterLogPeriodId, ShooterLogPeriodRequest request) {
        validateForCreate(request);
        ShooterLogPeriod shooterLogPeriod = findShooterLogPeriodOrThrow(shooterLogPeriodId);

        applyFields(shooterLogPeriod, request);
        validateMatchesWithinDates(shooterLogPeriod);
        return toResponse(transactionService.saveShooterLogPeriod(shooterLogPeriod));
    }

    @Override
    public ShooterLogPeriodResponse patchShooterLogPeriod(Long shooterLogPeriodId, ShooterLogPeriodPatchRequest request) {
        request.validate();
        ShooterLogPeriod shooterLogPeriod = findShooterLogPeriodOrThrow(shooterLogPeriodId);

        if (request.getStartDate() != null) {
            shooterLogPeriod.setStartDate(request.getStartDate());
        }
        if (request.getEndDate() != null) {
            shooterLogPeriod.setEndDate(request.getEndDate());
        }
        if ((shooterLogPeriod.getStartDate() != null) && (shooterLogPeriod.getEndDate() != null)
                && shooterLogPeriod.getEndDate().isBefore(shooterLogPeriod.getStartDate())) {
            throw new ValidationException("Shooter log period end date cannot be before its start date.");
        }
        if (request.getMatchIds() != null) {
            shooterLogPeriod.setMatches(resolveMatches(request.getMatchIds()));
        }
        if (hasIds(request.getAddMatchIds()) || hasIds(request.getRemoveMatchIds())) {
            shooterLogPeriod.setMatches(adjustMatches(shooterLogPeriod.getMatches(), request.getAddMatchIds(),
                    request.getRemoveMatchIds()));
        }
        // Left as it is when not given, or zero
        if ((request.getBestMatchesCount() != null) && (request.getBestMatchesCount() > 0)) {
            shooterLogPeriod.setBestMatchesCount(request.getBestMatchesCount());
        }
        validateMatchesWithinDates(shooterLogPeriod);
        return toResponse(transactionService.saveShooterLogPeriod(shooterLogPeriod));
    }

    @Override
    public ShooterLogPeriodResponse getShooterLogPeriod(Long shooterLogPeriodId) {
        return toResponse(findShooterLogPeriodOrThrow(shooterLogPeriodId));
    }

    @Override
    public List<ShooterLogPeriodResponse> getAllShooterLogPeriods() {
        return shooterLogPeriodRepository.findAllWithMatches().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public void deleteShooterLogPeriod(Long shooterLogPeriodId) {
        ShooterLogPeriod shooterLogPeriod = findShooterLogPeriodOrThrow(shooterLogPeriodId);

        if (competitorLogRepository.existsByShooterLogPeriodId(shooterLogPeriodId)) {
            throw new ValidationException("Shooter log period with ID " + shooterLogPeriodId
                    + " cannot be deleted: it has overall results.");
        }

        // TransactionService flushes the delete before committing, so a reference added by another
        // transaction since the check above surfaces here and is reported as a 400, not a 500.
        try {
            transactionService.deleteShooterLogPeriod(shooterLogPeriod);
        } catch (DataIntegrityViolationException e) {
            throw new ValidationException("Shooter log period with ID " + shooterLogPeriodId
                    + " cannot be deleted: it is referenced by other records.", e);
        }
    }

    /**
     * Checks that bulk CSV data was supplied.
     *
     * @param csvData the CSV data; may be null.
     * @throws ValidationException if the CSV data is null or blank.
     */
    private void requireCsvData(String csvData) {
        if (!hasText(csvData)) {
            log.error("The provided csv data is null or empty.");
            throw new ValidationException("CSV data cannot be null or blank.");
        }
    }

    /**
     * Whether a list of identifiers has any.
     *
     * @param ids the identifiers; may be null.
     * @return {@code true} if the list is neither null nor empty.
     */
    private static boolean hasIds(List<Long> ids) {
        return (ids != null) && !ids.isEmpty();
    }

    /**
     * Writes identifiers as text, separated by {@link SystemConstants#ARRAY_SEPARATOR}.
     *
     * @param ids the identifiers; never null, as a bulk request row defaults them to an empty list.
     * @return the identifiers as text, empty if there are none.
     */
    private static String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(
                SystemConstants.ARRAY_SEPARATOR));
    }

    /**
     * Adds and removes matches on a shooter log period's current matches, keeping their order: a match already covered is
     * not added again, and one that is not covered is ignored when removed.
     *
     * @param current        the matches the log covers now; may be null.
     * @param addMatchIds    the identifiers of the matches to add; may be null or empty.
     * @param removeMatchIds the identifiers of the matches to remove; may be null or empty.
     * @return the adjusted matches, as a new modifiable list.
     * @throws NonFatalException if a match to add does not exist.
     */
    protected List<IpscMatch> adjustMatches(List<IpscMatch> current, List<Long> addMatchIds,
                                            List<Long> removeMatchIds) {
        List<IpscMatch> adjusted = new ArrayList<>((current == null) ? List.of() : current);
        if (hasIds(addMatchIds)) {
            Set<Long> covered = new HashSet<>();
            adjusted.forEach(match -> covered.add(match.getId()));
            for (IpscMatch match : resolveMatches(addMatchIds)) {
                if (covered.add(match.getId())) {
                    adjusted.add(match);
                }
            }
        }
        if (hasIds(removeMatchIds)) {
            Set<Long> removed = new HashSet<>(removeMatchIds);
            adjusted.removeIf(match -> removed.contains(match.getId()));
        }
        return adjusted;
    }

    /**
     * Applies each row of a bulk update CSV to the shooter log period it names, each in its own transaction, so a bad row is
     * reported and skipped without affecting the others.
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row. Must not be null or blank.
     * @param update  applies a row to the shooter log period with the given identifier.
     * @return one result per row, in CSV order.
     * @throws ValidationException if the CSV data is null, blank or cannot be parsed.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     */
    protected ShooterLogPeriodBulkResponseHolder updateRows(String csvData,
                                                      BiFunction<Long, ShooterLogPeriodBulkRequest, ShooterLogPeriodResponse> update)
            throws FatalException {
        return updateRows(csvData, update, true);
    }

    private ShooterLogPeriodBulkResponseHolder updateRows(String csvData,
                                                    BiFunction<Long, ShooterLogPeriodBulkRequest, ShooterLogPeriodResponse> update,
                                                    boolean replace) throws FatalException {
        requireCsvData(csvData);

        List<ShooterLogPeriodBulkResponse> shooterLogPeriodBulkResponses = new ArrayList<>();
        int rowNumber = 0;
        for (ShooterLogPeriodBulkRequest row : readRows(csvData, ShooterLogPeriodBulkRequest.class,
                ShooterLogPeriodBulkRequestCsvMixIn.class)) {
            rowNumber++;
            try {
                if (row.getShooterLogPeriodId() == null) {
                    throw new ValidationException("Shooter log period ID is required.");
                }
                shooterLogPeriodBulkResponses.add(
                        new ShooterLogPeriodBulkResponse(rowNumber, true, "", update.apply(row.getShooterLogPeriodId(), row), null));
            } catch (ValidationException | NonFatalException e) {
                log.warn("Shooter log period {} skipped due to error: {}", replace ? "replacement" : "update", e.getMessage());
                ShooterLogPeriodRow shooterLogPeriodRow = new ShooterLogPeriodRow(row);
                shooterLogPeriodRow.setShooterLogPeriodId(Objects.toString(row.getShooterLogPeriodId(), ""));
                shooterLogPeriodRow.setAddMatchIds(joinIds(row.getAddMatchIds()));
                shooterLogPeriodRow.setRemoveMatchIds(joinIds(row.getRemoveMatchIds()));
                shooterLogPeriodBulkResponses.add(new ShooterLogPeriodBulkResponse(rowNumber, false, e.getMessage(), null, shooterLogPeriodRow));
            }
        }
        return new ShooterLogPeriodBulkResponseHolder(shooterLogPeriodBulkResponses);
    }

    /**
     * Copies a request's dates and best matches count onto a shooter log period and replaces its matches with the ones the request names.
     *
     * @param shooterLogPeriod the shooter log period to populate; must not be null.
     * @param request    the request carrying the field values; must not be null.
     * @throws NonFatalException if a match in the request does not exist.
     */
    protected void applyFields(ShooterLogPeriod shooterLogPeriod, ShooterLogPeriodRequest request) {
        shooterLogPeriod.setStartDate(request.getStartDate());
        shooterLogPeriod.setEndDate(request.getEndDate());
        shooterLogPeriod.setMatches(resolveMatches(request.getMatchIds()));
        shooterLogPeriod.setBestMatchesCount(
                resolveBestMatchesCount(request.getBestMatchesCount(), shooterLogPeriod.getMatches()));
    }

    /**
     * Works out the number of best matches that count towards a competitor's overall: the one given, or the total
     * number of matches the shooter log period covers if none, or zero, is given.
     *
     * @param bestMatchesCount the number given; may be null or zero.
     * @param matches          the matches the shooter log period covers; may be null.
     * @return {@code bestMatchesCount} if it is above zero, otherwise the number of matches.
     */
    private static int resolveBestMatchesCount(Integer bestMatchesCount, List<IpscMatch> matches) {
        if ((bestMatchesCount != null) && (bestMatchesCount > 0)) {
            return bestMatchesCount;
        }
        return (matches == null) ? 0 : matches.size();
    }

    /**
     * Reads shooter log periods from a CSV-formatted string and converts them into {@link ShooterLogPeriodRequest}s, binding the
     * CSV column headers onto each through {@link ShooterLogPeriodRequestCsvMixIn}. A header may omit any column and unknown
     * columns are ignored, so a row with nothing for a date is reported on its own rather than failing the file.
     *
     * @param csvData the CSV data, one shooter log period per row, with a header row. Must not be null or blank.
     * @return the {@link ShooterLogPeriodRequest}s parsed from the CSV data, in row order.
     * @throws ValidationException if the CSV data cannot be parsed, such as a date that is not {@code yyyy-MM-dd}.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     */
    protected List<ShooterLogPeriodRequest> readShooterLogPeriods(@NonNull @NotBlank String csvData) throws FatalException {
        return readRows(csvData, ShooterLogPeriodRequest.class, ShooterLogPeriodRequestCsvMixIn.class);
    }

    /**
     * Reads rows from a CSV-formatted string, binding the CSV column headers onto each through a mix-in.
     *
     * @param csvData the CSV data, one row per shooter log period, with a header row. Must not be null or blank.
     * @param type    the type to read each row as.
     * @param mixIn   the mix-in binding {@code type}'s constructor to the column headers.
     * @param <T>     the row type.
     * @return the rows parsed from the CSV data, in row order.
     * @throws ValidationException if the CSV data cannot be parsed, such as a date that is not {@code yyyy-MM-dd}.
     * @throws FatalException      if an I/O error occurs while reading the CSV data.
     */
    private <T extends ShooterLogPeriodRequest> List<T> readRows(String csvData, Class<T> type, Class<?> mixIn)
            throws FatalException {
        CsvMapper csvMapper = new CsvMapper();
        csvMapper.registerModule(new JavaTimeModule());
        // The columns come from the header row, so the UpperCamelCase names bound by the mix-in are matched directly
        CsvSchema csvSchema = CsvSchema.emptySchema()
                .withArrayElementSeparator(SystemConstants.ARRAY_SEPARATOR)
                .withHeader();
        csvMapper.addMixIn(type, mixIn);

        try (MappingIterator<T> requestMappingIterator = csvMapper.readerFor(type)
                .with(csvSchema)
                .readValues(csvData)) {
            return requestMappingIterator.readAll();

        } catch (MismatchedInputException | IllegalArgumentException | CsvReadException e) {
            log.error("Error parsing CSV data: {}", e.getMessage(), e);
            throw new ValidationException("Invalid CSV data format: " + e.getMessage(), e);
        } catch (IOException e) {
            log.error("Error reading CSV data: {}", e.getMessage(), e);
            throw new FatalException("Error reading CSV data: " + e.getMessage(), e);
        }
    }

    /**
     * Finds the matches with the given identifiers, in the order given and each once.
     *
     * @param matchIds the identifiers of the matches to find; may be null or empty, and may repeat an identifier.
     * @return the matches, as a new modifiable list; empty if {@code matchIds} is null or empty.
     * @throws NonFatalException if a match does not exist.
     */
    protected List<IpscMatch> resolveMatches(List<Long> matchIds) {
        if ((matchIds == null) || matchIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> distinctIds = matchIds.stream().distinct().toList();
        Map<Long, IpscMatch> matchesById = new HashMap<>();
        for (IpscMatch match : ipscMatchRepository.findAllById(distinctIds)) {
            matchesById.put(match.getId(), match);
        }

        List<IpscMatch> matches = new ArrayList<>();
        for (Long matchId : distinctIds) {
            IpscMatch match = matchesById.get(matchId);
            if (match == null) {
                throw new NonFatalException("No IPSC match found with ID " + matchId);
            }
            matches.add(match);
        }
        return matches;
    }

    /**
     * Checks that every match a shooter log period covers is scheduled on a date within the log's start and end dates,
     * both inclusive.
     *
     * @param shooterLogPeriod the shooter log period to check; must not be null. A log without a start or end date, or without
     *                   matches, has nothing to check.
     * @throws ValidationException if a match is scheduled before the log's start date or after its end date.
     */
    protected void validateMatchesWithinDates(ShooterLogPeriod shooterLogPeriod) {
        ShooterLogPeriodHelpers.validateMatchesWithinDates(shooterLogPeriod);
    }

    /**
     * Retrieves an existing shooter log period with its matches, or throws if none exists with the given ID.
     *
     * @param shooterLogPeriodId the identifier to look up.
     * @return the matching {@link ShooterLogPeriod}.
     * @throws NonFatalException if no shooter log period with {@code shooterLogPeriodId} exists.
     */
    protected ShooterLogPeriod findShooterLogPeriodOrThrow(Long shooterLogPeriodId) {
        return shooterLogPeriodRepository.findByIdWithMatches(shooterLogPeriodId)
                .orElseThrow(() -> new NonFatalException("No shooter log period found with ID " + shooterLogPeriodId));
    }

    /**
     * Validates that a request carries every field required to create or fully replace a shooter log period.
     *
     * @param request the request to validate.
     * @throws ValidationException if the request is null, a date is missing or the end date is before the start date.
     */
    protected void validateForCreate(ShooterLogPeriodRequest request) {
        if (request == null) {
            throw new ValidationException("Shooter log period request cannot be null.");
        }
        request.validate();
    }

    /**
     * Maps a shooter log period to the response shape returned by the controller.
     *
     * @param shooterLogPeriod the shooter log period to map.
     * @return the mapped {@link ShooterLogPeriodResponse}.
     */
    protected ShooterLogPeriodResponse toResponse(ShooterLogPeriod shooterLogPeriod) {
        return new ShooterLogPeriodResponse(shooterLogPeriod);
    }
}
