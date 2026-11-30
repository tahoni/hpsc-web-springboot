package za.co.hpsc.web.configs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.hpsc.web.exceptions.FatalException;
import za.co.hpsc.web.exceptions.NonFatalException;
import za.co.hpsc.web.exceptions.ValidationException;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks what {@link ControllerAdvice} puts on the wire: an RFC 9457 {@code application/problem+json} body, as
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

        @GetMapping("/fail/fatal")
        String fatal() throws FatalException {
            throw new FatalException("Boom");
        }
    }
}
