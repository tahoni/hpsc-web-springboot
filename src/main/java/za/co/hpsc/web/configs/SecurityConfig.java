package za.co.hpsc.web.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Secures the API as an OAuth2 resource server that accepts JWT bearer tokens from an external identity provider.
 *
 * <p>
 * The token's signature, issuer, audience and expiry are validated by Spring Security from the
 * {@code spring.security.oauth2.resourceserver.jwt.*} properties. Access is then deny-by-default:
 * </p>
 * <ul>
 *     <li>{@code GET} and {@code HEAD} requests under {@code /ipsc/**} (the published club results) are public;</li>
 *     <li>the health probe is public, and so are the OpenAPI document and Swagger UI when they are switched on
 *     (the {@code dev} profile);</li>
 *     <li>everything else, including every create, update, delete and CSV import, needs the {@code ADMIN} role.</li>
 * </ul>
 *
 * <p>
 * The API is stateless and takes no cookies, so there is no session or ambient credential for a cross-site request
 * to ride on; CSRF protection is therefore off. Form login, HTTP Basic and logout are off too, as there is no login
 * here: tokens are obtained from the identity provider.
 * </p>
 *
 * @since 20.0.0
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {
    /** The role that may call anything that changes data. */
    public static final String ADMIN_ROLE = "ADMIN";

    /**
     * Builds the filter chain that protects every request.
     *
     * @param http         the security builder.
     * @param problems     writes the 401 and 403 responses as problem details.
     * @param jwtConverter maps a validated token's roles claim to authorities.
     * @param docsEnabled  whether Swagger UI is switched on, which makes it and the OpenAPI document public.
     * @return the filter chain.
     * @throws Exception if the chain cannot be built.
     * @since 20.0.0
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProblemHandler problems,
                                                   JwtAuthenticationConverter jwtConverter,
                                                   @Value("${springdoc.swagger-ui.enabled:false}") boolean docsEnabled)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(requests -> {
                    requests.requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll();
                    if (docsEnabled) {
                        requests.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    }
                    requests.requestMatchers(HttpMethod.GET, "/ipsc/**").permitAll();
                    requests.requestMatchers(HttpMethod.HEAD, "/ipsc/**").permitAll();
                    requests.anyRequest().hasRole(ADMIN_ROLE);
                })
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems));
        return http.build();
    }

    /**
     * Maps the roles in a validated token to {@code ROLE_*} authorities, so {@code hasRole("ADMIN")} matches a token
     * whose roles claim contains {@code ADMIN}. The scope-based default ({@code SCOPE_*} from the {@code scope}
     * claim) is replaced: scopes say what a client may ask for, roles say what a user may do.
     *
     * @param properties the application's security settings, naming the roles claim.
     * @return the converter.
     * @since 20.0.0
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(SecurityProperties properties) {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(properties.rolesClaim());
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
