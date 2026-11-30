package za.co.hpsc.web.services.impl;

import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MappingIterator;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvReadException;
import tools.jackson.dataformat.csv.CsvSchema;
import za.co.hpsc.web.constants.SystemConstants;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.ValidationException;
import za.co.hpsc.web.models.award.request.AwardRequest;
import za.co.hpsc.web.models.award.request.AwardRequestForCSV;
import za.co.hpsc.web.models.award.response.AwardCeremonyResponse;
import za.co.hpsc.web.models.award.response.AwardCeremonyResponseHolder;
import za.co.hpsc.web.services.AwardService;

import java.util.ArrayList;
import java.util.List;

import static za.co.hpsc.web.utils.StringUtil.hasText;

@Slf4j
@Service
public class AwardServiceImpl implements AwardService {
    /** Reads the CSV rows. Jackson 3 mappers are immutable and thread-safe, so one is shared. */
    private static final CsvMapper CSV_MAPPER = CsvMapper.builder()
            .addMixIn(AwardRequest.class, AwardRequestForCSV.class)
            .build();
    /** The schema for the CSV rows: the header row names the columns, and columns may be reordered. */
    private static final CsvSchema CSV_SCHEMA = CSV_MAPPER
            .schemaFor(AwardRequestForCSV.class)
            .withArrayElementSeparator(SystemConstants.ARRAY_SEPARATOR)
            .withColumnReordering(true)
            .withHeader();

    @Override
    public AwardCeremonyResponseHolder createAwards(String csvData)
            throws FatalException {

        if (!hasText(csvData)) {
            log.error("The provided csv data is null or empty.");
            throw new ValidationException("CSV data cannot be null or blank.");
        }

        // Processes CSV data; returns award ceremony responses
        List<AwardRequest> awardRequestList = readAwards(csvData);
        List<AwardCeremonyResponse> awardCeremonyResponseList = mapAwards(awardRequestList);
        return new AwardCeremonyResponseHolder(awardCeremonyResponseList);
    }

    /**
     * Reads award data from a CSV-formatted string and converts it into a list of
     * {@link AwardRequest} objects.
     * <p>
     * <p>
     * The method uses a {@link CsvMapper} and a custom {@link CsvSchema} configuration
     * to read, map and convert the input CSV data into instances of {@link AwardRequest}.
     * It ensures that CSV headers are correctly processed and supports reordering of columns.
     * </p>
     *
     * @param csvData the CSV data containing information about award requests.
     *                Each row in the CSV should represent an award request with fields
     *                such as title, file path, file name and optional metadata.
     *                Must not be null or blank.
     * @return a list of {@link AwardRequest} objects parsed from the provided CSV data.
     * @throws FatalException if an I/O error occurs while processing the CSV data.
     */
    protected List<AwardRequest> readAwards(@NonNull @NotBlank String csvData)
            throws FatalException {
        // Read the CSV data using the mapper and schema
        try (MappingIterator<AwardRequest> requestMappingIterator =
                     CSV_MAPPER.readerFor(AwardRequest.class)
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
     * Maps a list of {@link AwardRequest} objects into a list of {@link AwardCeremonyResponse}
     * objects, grouping requests by their ceremony title. Each group represents a ceremony
     * and includes all its associated awards.
     *
     * <p>
     * If the input list is null, an empty list is returned.
     * </p>
     *
     * @param awardRequestList the list of {@link AwardRequest} objects to be grouped
     *                         and mapped into responses.
     *                         Must not be null.
     * @return a list of {@link AwardCeremonyResponse} objects, each representing a group
     * of awards associated with the same ceremony. It will never be null, but it may be empty.
     */
    protected List<AwardCeremonyResponse> mapAwards(List<AwardRequest> awardRequestList) {
        if (awardRequestList == null) {
            log.error("Award request list is null.");
            throw new ValidationException("Award request list cannot be null.");
        }

        List<AwardCeremonyResponse> responses = new ArrayList<>();
        List<AwardRequest> currentGroup = new ArrayList<>();
        String currentCeremonyTitle = null;

        // Group requests by ceremony title and create a response for each group
        for (AwardRequest request : awardRequestList) {
            String ceremonyTitle = request.getCeremonyTitle();

            // Create a new response if the current ceremony title
            // is different from the previous one
            if (currentCeremonyTitle != null && !currentCeremonyTitle.equalsIgnoreCase(ceremonyTitle)) {
                responses.add(new AwardCeremonyResponse(currentGroup));
                currentGroup = new ArrayList<>();
            }

            // Add the current request to the current response
            currentGroup.add(request);
            currentCeremonyTitle = ceremonyTitle;
        }

        // Add the last response if it's not empty'
        if (!currentGroup.isEmpty()) {
            responses.add(new AwardCeremonyResponse(currentGroup));
        }

        return responses;
    }
}
