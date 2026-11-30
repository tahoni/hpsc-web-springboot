package za.co.hpsc.web.models.image.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.exc.MismatchedInputException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ImageRequestForCSVTest {

    // JSON serialization
    @Test
    void testJsonSerialization_whenFullyPopulated_thenSerializesAllFields() throws Exception {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder().build();
        TestImageRequestForCsv request = new TestImageRequestForCsv("Range Photo", "/images/2026/04", "range-photo.jpg");
        request.setSummary("A photo from the range");
        request.setDescription("Taken during the club shoot on 24 April 2026");
        request.setCategory("Gallery");
        request.setTags(List.of("club", "finals"));

        // Act
        String json = mapper.writeValueAsString(request);
        JsonNode node = mapper.readTree(json);

        // Assert
        assertEquals("Range Photo", node.get("title").asText());
        assertEquals("/images/2026/04", node.get("filePath").asText());
        assertEquals("range-photo.jpg", node.get("fileName").asText());
        assertEquals("A photo from the range", node.get("summary").asText());
        assertEquals("club", node.get("tags").get(0).asText());
    }

    @Test
    void testJsonSerialization_whenOnlyRequiredFieldsSet_thenSerializesWithNullOptionals() throws Exception {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder().build();
        TestImageRequestForCsv request = new TestImageRequestForCsv("Range Photo", "/images/2026/04", "range-photo.jpg");

        // Act
        String json = mapper.writeValueAsString(request);
        JsonNode node = mapper.readTree(json);

        // Assert
        assertEquals("Range Photo", node.get("title").asText());
        assertEquals("/images/2026/04", node.get("filePath").asText());
        assertEquals("range-photo.jpg", node.get("fileName").asText());
        assertTrue(node.get("summary").isNull());
        assertTrue(node.get("description").isNull());
        assertTrue(node.get("category").isNull());
        assertTrue(node.get("tags").isNull());
    }

    // JSON deserialization
    @Test
    void testJsonDeserialization_whenTitleMissing_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String json = """
                {
                  "filePath": "/images/2026/04",
                  "fileName": "range-photo.jpg"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> mapper.readValue(json, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenFilePathMissing_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String json = """
                {
                  "title": "Range Photo",
                  "fileName": "range-photo.jpg"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> mapper.readValue(json, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenFileNameMissing_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String json = """
                {
                  "title": "Range Photo",
                  "filePath": "/images/2026/04"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> mapper.readValue(json, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenAllRequiredFieldsMissing_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String json = """
                {
                  "summary": "A photo from the range",
                  "category": "Gallery"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> mapper.readValue(json, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenEmptyObject_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String json = "{}";

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> mapper.readValue(json, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenUnknownProperty_thenThrowsMismatchedInputException() {
        // Arrange
        ObjectMapper objectMapper = JsonMapper.builder()
                .configure(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES, true)
                .build();
        String jsonUnknownProperty = """
                {
                  "title": "Podium Shot",
                  "name": "Podium Shot"
                }
                """;

        // Act & Assert
        assertThrows(MismatchedInputException.class,
                () -> objectMapper.readValue(jsonUnknownProperty, TestImageRequestForCsv.class));
    }

    @Test
    void testJsonDeserialization_whenValidPayloadProvided_thenCreatesInstanceWithAllFields() throws Exception {
        // Arrange
        ObjectMapper mapper = JsonMapper.builder().build();
        String json = """
                {
                  "title": "Range Photo",
                  "filePath": "/images/2026/04",
                  "fileName": "range-photo.jpg",
                  "summary": "A photo from the range",
                  "description": "Taken during the club shoot on 24 April 2026",
                  "category": "Gallery",
                  "tags": ["club", "finals"]
                }
                """;

        // Act
        TestImageRequestForCsv request = mapper.readValue(json, TestImageRequestForCsv.class);

        // Assert
        assertEquals("Range Photo", request.getTitle());
        assertEquals("/images/2026/04", request.getFilePath());
        assertEquals("range-photo.jpg", request.getFileName());
        assertEquals("A photo from the range", request.getSummary());
        assertEquals("Taken during the club shoot on 24 April 2026", request.getDescription());
        assertEquals("Gallery", request.getCategory());
        assertEquals(List.of("club", "finals"), request.getTags());
    }

    private static class TestImageRequestForCsv extends ImageRequestForCsv {
        @JsonCreator
        TestImageRequestForCsv(@JsonProperty(value = "title", required = true) String title,
                               @JsonProperty(value = "filePath", required = true) String filePath,
                               @JsonProperty(value = "fileName", required = true) String fileName) {
            super(title, filePath, fileName);
        }
    }
}
