package za.co.hpsc.web.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Application-specific security settings, bound from {@code hpsc.security.*}. The token validation itself
 * (issuer, audience, algorithms) is configured through Spring Boot's own
 * {@code spring.security.oauth2.resourceserver.jwt.*} properties.
 *
 * @param rolesClaim the name of the JWT claim that lists the caller's roles. Each entry becomes a
 *                   {@code ROLE_<entry>} authority, so a token whose claim contains {@code ADMIN} may write.
 * @since 20.0.0
 */
@ConfigurationProperties("hpsc.security")
public record SecurityProperties(@DefaultValue("roles") String rolesClaim) {
}
