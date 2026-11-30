package cl.duoc.ejemplo.ms.administracion.archivos.config;

import java.util.Base64;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> {}));

        return http.build();
    }

    @Bean
    @Profile("local")
    public JwtDecoder localJwtDecoder(
            @Value("${tickets.jwt.secret}") String secret) {

        byte[] key = Base64.getDecoder().decode(secret);

        SecretKeySpec secretKey =
            new SecretKeySpec(key, "HmacSHA256");

        NimbusJwtDecoder decoder =
            NimbusJwtDecoder.withSecretKey(secretKey).build();

        decoder.setJwtValidator(
            JwtValidators.createDefaultWithIssuer("tickets-local"));

        return decoder;
    }

    @Bean
    @Profile("!local")
    public JwtDecoder azureJwtDecoder(
            @Value("${azure.issuer}") String issuer,
            @Value("${azure.audience}") String audience) {

        NimbusJwtDecoder decoder =
            JwtDecoders.fromIssuerLocation(issuer);

        OAuth2TokenValidator<Jwt> audienceValidator = jwt ->
            jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token",
                        "Invalid audience", null));

        decoder.setJwtValidator(
            new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                audienceValidator));

        return decoder;
    }
}
