package tn.esprit.medicare.gateway;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;
import static org.springframework.http.HttpMethod.*;

@Configuration
public class GatewaySecurity {
    @Bean
    ReactiveJwtDecoder decoder(@Value("${keycloak.base-url}") String base) {
        String realm = base + "/realms/medicare";
        var decoder = NimbusReactiveJwtDecoder.withJwkSetUri(realm + "/protocol/openid-connect/certs").build();
        OAuth2TokenValidator<Jwt> client = jwt ->
            ("medicare-app".equals(jwt.getClaimAsString("azp"))
             && "Bearer".equals(jwt.getClaimAsString("typ")) && jwt.getExpiresAt() != null)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer(realm), client));
        return decoder;
    }

    private JwtAuthenticationToken authentication(Jwt jwt) {
        List<GrantedAuthority> roles = new ArrayList<>();
        Map<String,Object> realm = jwt.getClaimAsMap("realm_access");
        if (realm != null && realm.get("roles") instanceof Collection<?> values) {
            for (String role : List.of("PATIENT", "DOCTOR")) {
                if (values.contains(role)) roles.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
        }
        return new JwtAuthenticationToken(jwt, roles);
    }

    @Bean
    SecurityWebFilterChain chain(ServerHttpSecurity http) {
        // Traiter aussi les erreurs 401 et 403 avant le routage de la Gateway.
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:4200"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        http.cors(config -> config.configurationSource(source));

        // Stateless API: bearer tokens in the Authorization header, no session cookie.
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .logout(ServerHttpSecurity.LogoutSpec::disable)
            .authorizeExchange(a -> a
                .pathMatchers(OPTIONS, "/**").permitAll()
                .pathMatchers(POST, "/api/auth/login", "/api/auth/signup").permitAll()
                .pathMatchers(GET, "/actuator/health", "/swagger-ui.html", "/swagger-ui/**",
                    "/webjars/**", "/v3/api-docs/**", "/*-service/v3/api-docs").permitAll()
                .pathMatchers("/api/appointments/types/**", "/api/invoices/rates/**",
                    "/api/certificates/templates/**", "/api/prescriptions/*/items/**").hasRole("DOCTOR")
                .pathMatchers(PUT, "/api/availabilities/*").hasRole("DOCTOR")
                .pathMatchers("/api/notification-templates/**").hasRole("DOCTOR")
                .pathMatchers(POST, "/api/users/*/availabilities", "/api/prescriptions",
                    "/api/invoices", "/api/forms/doctor", "/api/certificates/requests/*/issue",
                    "/api/medical-records/*/consultations").hasRole("DOCTOR")
                .pathMatchers(POST, "/api/appointments", "/api/invoices/*/pay",
                    "/api/forms/patient", "/api/certificates/requests").hasRole("PATIENT")
                .pathMatchers(PATCH, "/api/appointments/*/complete", "/api/invoices/*/cancel",
                    "/api/certificates/requests/*/reject", "/api/prescriptions/*/dispense").hasRole("DOCTOR")
                .pathMatchers(PUT, "/api/forms/patient/**", "/api/certificates/requests/*").hasRole("PATIENT")
                .pathMatchers(PUT, "/api/forms/doctor/**", "/api/prescriptions/**",
                    "/api/notifications/*", "/api/invoices/**", "/api/medical-records/**", "/api/appointments/**").hasRole("DOCTOR")
                .pathMatchers(DELETE, "/api/certificates/requests/**","/api/forms/patient/**").hasRole("PATIENT")
                .pathMatchers(DELETE, "/api/availabilities/**", "/api/appointments/**",
                    "/api/prescriptions/**", "/api/invoices/**", "/api/medical-records/consultations/**", "/api/medical-records/*",
                    "/api/forms/doctor/**", "/api/certificates/**").hasRole("DOCTOR")
                .pathMatchers("/api/availabilities/*/book","/api/availabilities/*/release").denyAll()
                .pathMatchers(GET, "/api/**").hasAnyRole("PATIENT","DOCTOR")
                .pathMatchers(POST, "/api/auth/logout", "/api/notifications", "/api/medical-records",
                    "/api/medical-records/*/images").hasAnyRole("PATIENT","DOCTOR")
                .pathMatchers(PATCH, "/api/appointments/*/cancel", "/api/notifications/*/read").hasAnyRole("PATIENT","DOCTOR")
                .pathMatchers(PUT, "/api/users/*", "/api/users/*/photo").hasAnyRole("PATIENT","DOCTOR")
                .pathMatchers(DELETE, "/api/users/*", "/api/users/*/photo", "/api/medical-records/*/images/*",
                    "/api/notifications/*").hasAnyRole("PATIENT","DOCTOR")
                .anyExchange().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwt -> Mono.just(authentication(jwt)))))
            .build();
    }
}
