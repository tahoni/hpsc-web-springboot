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
import za.co.hpsc.web.models.image.request.ImageRequest;
import za.co.hpsc.web.models.image.request.ImageRequestForCsv;
import za.co.hpsc.web.models.image.response.ImageResponse;
import za.co.hpsc.web.models.image.response.ImageResponseHolder;
import za.co.hpsc.web.services.ImageService;

import java.util.List;
import java.util.Objects;

import static za.co.hpsc.web.utils.StringUtil.hasText;

@Slf4j
@Service
public class ImageServiceImpl implements ImageService {
    /** Reads the CSV rows. Jackson 3 mappers are immutable and thread-safe, so one is shared. */
    private static final CsvMapper CSV_MAPPER = CsvMapper.builder()
            .addMixIn(ImageRequest.class, ImageRequestForCsv.class)
            .build();
    /** The schema for the CSV rows: the header row names the columns, and columns may be reordered. */
    private static final CsvSchema CSV_SCHEMA = CSV_MAPPER
            .schemaFor(ImageRequestForCsv.class)
            .withArrayElementSeparator(SystemConstants.ARRAY_SEPARATOR)
            .withColumnReordering(true)
            .withHeader();

    @Override
    public ImageResponseHolder createImages(String csvData)
            throws FatalException {

        if (!hasText(csvData)) {
            log.error("The provided csv data is null or empty.");
            throw new ValidationException("CSV data cannot be null or blank.");
        }

        // Processes CSV data; returns image response holder
        List<ImageRequest> imageRequestList = readImages(csvData);
        List<ImageResponse> imageResponseList = mapImages(imageRequestList);
        return new ImageResponseHolder(imageResponseList);
    }

    /**
     * Reads image data from a CSV-formatted string and converts it into a list of
     * {@link ImageRequest} objects.
     *
     * <p>
     * The method uses a {@link CsvMapper} and a custom {@link CsvSchema} configuration
     * to read, map and convert the input CSV data into instances of {@link ImageRequest}.
     * It ensures that CSV headers are correctly processed and supports reordering of columns.
     * </p>
     *
     * @param csvData the CSV data containing information about image requests.
     *                Each row in the CSV should represent an image request with fields
     *                such as title, ceremony title, first place recipient, second place recipient,
     *                and third place recipient, and optional metadata.
     *                Must not be null or blank.
     * @return a list of {@link ImageRequest} objects parsed from the provided CSV data.
     * @throws FatalException if an I/O error occurs while processing the CSV data.
     */
    protected List<ImageRequest> readImages(@NonNull @NotBlank String csvData)
            throws FatalException {

        // Read the CSV data using the mapper and schema
        try (MappingIterator<ImageRequest> requestMappingIterator =
                     CSV_MAPPER.readerFor(ImageRequest.class)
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
     * Maps a list of {@link ImageRequest} objects to a list of {@link ImageResponse} objects.
     * Each {@link ImageRequest} object in the input list is transformed into a corresponding
     * {@link ImageResponse} object.
     *
     * <p>
     * If the input list is null, an empty list is returned.
     * </p>
     *
     * @param imageRequestList the list of {@link ImageRequest} objects to be mapped.
     * @return a list of {@link ImageResponse} objects resulting from mapping the input list.
     * It will never be null, but it may be empty.
     */
    protected List<ImageResponse> mapImages(List<ImageRequest> imageRequestList) {

        if (imageRequestList == null) {
            throw new ValidationException("Image request list cannot be null.");
        }

        // Map each request to a response
        return imageRequestList.stream()
                .filter(Objects::nonNull)
                .map(ImageResponse::new)
                .toList();
    }
}
