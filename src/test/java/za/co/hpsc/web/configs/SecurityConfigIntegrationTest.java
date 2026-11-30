package za.co.hpsc.web.configs;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Spring-context integration test of {@link SecurityConfig}: which requests need a token, which role they need and
 * how the 401 and 403 answers look. Requests authenticate with {@code jwt()}, which stands in for a decoded token, so
 * no identity provider is contacted.
 */
@ActiveProfiles("test")
@EnableAutoConfiguration(excludeName = "org.springframework.boot.amqp.autoconfigure.RabbitAutoConfiguration")
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigIntegrationTest {
    private static final String MATCH_JSON = "{}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    // Public endpoints
    @Test
    void testReads_whenAnonymous_thenArePublic() throws Exception {
        mockMvc.perform(get("/ipsc/matches")).andExpect(status().isOk());
    }

    @Test
    void testHealth_whenAnonymous_thenIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    // Unauthenticated writes
    @Test
    void testWrite_whenAnonymous_thenReturns401AsProblemJsonWithABearerChallenge() throws Exception {
        // Act
        MvcResult result = mockMvc.perform(post("/ipsc/matches").contentType(MediaType.APPLICATION_JSON)
                        .content(MATCH_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn();

        // Assert
        String body = result.getResponse().getContentAsString();
        assertTrue(body.contains("\"status\":401"), body);
        assertTrue(body.contains("\"title\":\"Unauthorized\""), body);
        assertTrue(body.contains("\"instance\":\"/ipsc/matches\""), body);
        assertTrue(body.contains("\"timestamp\""), body);
        String challenge = result.getResponse().getHeader(HttpHeaders.WWW_AUTHENTICATE);
        assertNotNull(challenge);
        assertTrue(challenge.startsWith("Bearer"), challenge);
    }

    @Test
    void testBulkImport_whenAnonymous_thenReturns401() throws Exception {
        mockMvc.perform(post("/ipsc/competitors/bulk").contentType(MediaType.TEXT_PLAIN).content("a,b"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testDelete_whenAnonymous_thenReturns401() throws Exception {
        mockMvc.perform(delete("/ipsc/matches/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void testUnknownPath_whenAnonymous_thenReturns401NotA404() throws Exception {
        // Deny by default: an anonymous caller learns nothing about which paths exist
        mockMvc.perform(get("/no/such/path")).andExpect(status().isUnauthorized());
    }

    @Test
    void testOpenApiDocument_whenDocsAreOff_thenIsNotPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    }

    @Test
    void testRequest_whenBearerTokenIsMalformed_thenIsNotAuthenticated() throws Exception {
        // The authorization header has no token, which the bearer filter rejects before any decoding
        mockMvc.perform(post("/ipsc/matches").header(HttpHeaders.AUTHORIZATION, "Bearer")
                        .contentType(MediaType.APPLICATION_JSON).content(MATCH_JSON))
                .andExpect(status().isUnauthorized());
    }

    // Wrong role
    @Test
    void testWrite_whenTokenHasNoAdminRole_thenReturns403AsProblemJson() throws Exception {
        // Act
        MvcResult result = mockMvc.perform(post("/ipsc/matches")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(MATCH_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn();

        // Assert
        String body = result.getResponse().getContentAsString();
        assertTrue(body.contains("\"status\":403"), body);
        assertTrue(body.contains("\"title\":\"Forbidden\""), body);
    }

    @Test
    void testWrite_whenTokenOnlyHasAnAdminScope_thenReturns403() throws Exception {
        // A scope is what a client may ask for, not what the user may do
        mockMvc.perform(post("/ipsc/matches")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(MATCH_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void testDelete_whenTokenHasNoAdminRole_thenReturns403() throws Exception {
        mockMvc.perform(delete("/ipsc/matches/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    // Admin
    @Test
    void testWrite_whenTokenHasTheAdminRole_thenReachesTheController() throws Exception {
        // The empty body is rejected by validation (400), which proves the request got past security
        mockMvc.perform(post("/ipsc/matches")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(MATCH_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // jwtAuthenticationConverter()
    private Jwt token(String claimName, Object claimValue) {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("user")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                .claim(claimName, claimValue).build();
    }

    private Set<String> authoritiesOf(Jwt jwt) {
        return jwtAuthenticationConverter.convert(jwt).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                // Spring Security 7 adds a FACTOR_BEARER authority recording how the caller authenticated
                .filter(authority -> !authority.startsWith("FACTOR_"))
                .collect(Collectors.toSet());
    }

    @Test
    void testJwtAuthenticationConverter_whenRolesClaimListsRoles_thenMapsEachToARoleAuthority() {
        assertEquals(Set.of("ROLE_ADMIN", "ROLE_EDITOR"), authoritiesOf(token("roles", List.of("ADMIN", "EDITOR"))));
    }

    @Test
    void testJwtAuthenticationConverter_whenOnlyAScopeClaimIsPresent_thenGrantsNoAuthority() {
        assertTrue(authoritiesOf(token("scope", "admin openid")).isEmpty());
    }
}
