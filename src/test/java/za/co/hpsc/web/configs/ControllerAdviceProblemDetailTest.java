package za.co.hpsc.web.configs;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks what {@link ControllerAdvice} puts on the wire: an RFC 9457 {@code application/problem+json} body, for its
 * own handlers and for the Spring MVC errors it inherits from {@code ResponseEntityExceptionHandler}.
 * {@link ControllerAdviceTest} only checks the handlers' return values.
 */
class ControllerAdviceProblemDetailTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new ControllerAdvice())
                .build();
    }

    @Test
    void testErrorResponse_whenValidationExceptionThrown_thenWritesProblemJson() throws Exception {
        // Act
        String body = mockMvc.perform(get("/fail/validation"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":400"), body);
        assertTrue(body.contains("\"title\":\"Bad Request\""), body);
        assertTrue(body.contains("\"detail\":\"Bad input\""), body);
        assertTrue(body.contains("\"instance\":\"/fail/validation\""), body);
        assertTrue(body.contains("\"timestamp\""), body);
    }

    @Test
    void testErrorResponse_whenNonFatalExceptionThrown_thenWritesProblemJsonWith404() throws Exception {
        // Act
        String body = mockMvc.perform(get("/fail/missing"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":404"), body);
        assertTrue(body.contains("\"detail\":\"Nothing here\""), body);
    }

    @Test
    void testErrorResponse_whenUnexpectedExceptionThrown_thenWritesProblemJsonWith500() throws Exception {
        // Act
        String body = mockMvc.perform(get("/fail/fatal"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":500"), body);
        assertTrue(body.contains("\"title\":\"Internal Server Error\""), body);
    }

    @Test
    void testErrorResponse_whenUnexpectedExceptionThrown_thenHidesItsMessage() throws Exception {
        // Act
        String body = mockMvc.perform(get("/fail/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"detail\":\"An unexpected error occurred.\""), body);
        assertFalse(body.contains("select * from secrets"), body);
    }

    @Test
    void testErrorResponse_whenMethodIsNotSupported_thenWrites405NotA500() throws Exception {
        // Act
        String body = mockMvc.perform(post("/fail/validation"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":405"), body);
        assertTrue(body.contains("\"instance\":\"/fail/validation\""), body);
        assertTrue(body.contains("\"timestamp\""), body);
    }

    @Test
    void testErrorResponse_whenMediaTypeIsNotSupported_thenWrites415NotA500() throws Exception {
        // Act
        String body = mockMvc.perform(post("/fail/body").contentType(MediaType.TEXT_PLAIN).content("name"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":415"), body);
        assertTrue(body.contains("\"timestamp\""), body);
    }

    @Test
    void testErrorResponse_whenBodyIsMalformed_thenWrites400WithoutTheParserMessage() throws Exception {
        // Act
        String body = mockMvc.perform(post("/fail/body").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"status\":400"), body);
        assertFalse(body.contains("Jackson") || body.contains("tools.jackson"), body);
    }

    @Test
    void testErrorResponse_whenBodyFailsValidation_thenWrites400WithTheConstraintMessages() throws Exception {
        // Act
        String body = mockMvc.perform(post("/fail/body").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();

        // Assert
        assertTrue(body.contains("\"detail\":\"Name is required.\""), body);
    }

    record Payload(@NotBlank(message = "Name is required.") String name) {
    }

    @RestController
    static class FailingController {
        @GetMapping("/fail/validation")
        String validation() {
            throw new ValidationException("Bad input");
        }

        @GetMapping("/fail/missing")
        String missing() {
            throw new NonFatalException("Nothing here");
        }

        @GetMapping("/fail/unexpected")
        String unexpected() {
            throw new IllegalStateException("select * from secrets");
        }

        @PostMapping(value = "/fail/body", consumes = MediaType.APPLICATION_JSON_VALUE)
        String body(@Valid @RequestBody Payload payload) {
            return payload.name();
        }

        @GetMapping("/fail/fatal")
        String fatal() throws FatalException {
            throw new FatalException("Boom");
        }
    }
}
