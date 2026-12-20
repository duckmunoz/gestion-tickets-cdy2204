
package cl.duoc.ejemplo.ms.administracion.archivos.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/msal-browser.min.js")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/eventos")
                        .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/eventos/comprar")
                        .hasAnyRole("CLIENTE", "ADMIN")
                        .requestMatchers(HttpMethod.GET,
                                "/api/tickets/descargar/**",
                                "/api/tickets/buscar")
                        .hasRole("CLIENTE")
                        .anyRequest().hasRole("ADMIN"))
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(converter)));

        return http.build();
    }

    @Bean
    public JwtDecoder azureJwtDecoder(
            @Value("${azure.issuer}") String issuer,
            @Value("${azure.audience}") String audience,
            @Value("${azure.jwk-set-uri}") String jwkSetUri,
            @Value("${azure.policy}") String policy,
            @Value("${azure.scope}") String scope) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience() != null &&
                jwt.getAudience().contains(audience)
                        ? OAuth2TokenValidatorResult.success()
                        : invalidToken("Invalid audience");

        OAuth2TokenValidator<Jwt> policyValidator = jwt -> {
            String tokenPolicy = jwt.getClaimAsString("tfp");

            if (tokenPolicy == null) {
                tokenPolicy = jwt.getClaimAsString("acr");
            }

            return policy.equalsIgnoreCase(tokenPolicy)
                    ? OAuth2TokenValidatorResult.success()
                    : invalidToken("Invalid policy");
        };

        OAuth2TokenValidator<Jwt> scopeValidator = jwt -> {
            String scopes = jwt.getClaimAsString("scp");

            return scopes != null &&
                    Arrays.asList(scopes.split(" ")).contains(scope)
                            ? OAuth2TokenValidatorResult.success()
                            : invalidToken("Invalid scope");
        };

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(issuer),
                        audienceValidator,
                        policyValidator,
                        scopeValidator));

        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter(
            @Value("${azure.admin.oid:}") String adminOid) {

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String oid = jwt.getClaimAsString("oid");

            boolean isAdmin = !adminOid.isBlank()
                    && adminOid.equals(oid);

            String role = isAdmin
                    ? "ROLE_ADMIN"
                    : "ROLE_CLIENTE";

            return List.of(new SimpleGrantedAuthority(role));
        });

        return converter;
    }

    private OAuth2TokenValidatorResult invalidToken(String message) {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", message, null));
    }
}
