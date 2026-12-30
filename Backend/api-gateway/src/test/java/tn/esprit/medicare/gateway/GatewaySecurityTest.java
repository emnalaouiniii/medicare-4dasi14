package tn.esprit.medicare.gateway;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.config.EnableWebFlux;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

class GatewaySecurityTest {
    @Configuration
    @EnableWebFlux
    @EnableWebFluxSecurity
    @Import({GatewaySecurity.class, StubApi.class})
    static class Config {
        // Only the decoder is replaced. Actual role mapping and route rules run here.
        @Bean @Primary ReactiveJwtDecoder testDecoder() {
            return t -> Mono.just(Jwt.withTokenValue(t).header("alg","RS256").subject("test")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                .claim("realm_access", Map.of("roles", List.of(t))).build());
        }
        @Bean static org.springframework.context.support.PropertySourcesPlaceholderConfigurer properties() {
            var config = new org.springframework.context.support.PropertySourcesPlaceholderConfigurer();
            var p = new java.util.Properties();
            p.put("keycloak.base-url", "http://localhost:8180");
            config.setProperties(p);
            return config;
        }
    }

    @RestController static class StubApi {
        @RequestMapping("/api/**") String endpoint() { return "ok"; }
    }

    @org.junit.jupiter.api.Test
    void angularCanCallGatewayAndReadAuthenticationErrors() {
        try (var ctx = new AnnotationConfigApplicationContext(Config.class)) {
            var client = WebTestClient.bindToApplicationContext(ctx).build();
            String origin = "http://localhost:4200";
            String path = "http://localhost:5000/api/forms/patient?doctorId=9";
            client.options().uri(path).header("Origin", origin)
                    .header("Access-Control-Request-Method", "GET")
                    .header("Access-Control-Request-Headers", "authorization")
                    .exchange().expectStatus().isOk()
                    .expectHeader().valueEquals("Access-Control-Allow-Origin", origin);
            client.get().uri(path).header("Origin", origin).exchange().expectStatus().isUnauthorized()
                    .expectHeader().valueEquals("Access-Control-Allow-Origin", origin);
            client.get().uri(path).header("Origin", origin).headers(h -> h.setBearerAuth("DOCTOR"))
                    .exchange().expectStatus().isOk().expectHeader().valueEquals("Access-Control-Allow-Origin", origin);
            client.post().uri("http://localhost:5000/api/appointments").header("Origin", origin).headers(h -> h.setBearerAuth("DOCTOR"))
                    .exchange().expectStatus().isForbidden().expectHeader().valueEquals("Access-Control-Allow-Origin", origin);
            client.options().uri(path).header("Origin", "https://example.invalid")
                    .header("Access-Control-Request-Method", "GET").exchange().expectStatus().isForbidden();
        }
    }

    static Stream<String> routes() {
        return Stream.of("PUT DOCTOR availabilities/1", "POST DOCTOR appointments/types",
            "GET DOCTOR invoices/rates/1", "DELETE DOCTOR certificates/templates/1",
            "POST DOCTOR prescriptions/1/items", "PUT DOCTOR prescriptions/1/items/2",
            "GET DOCTOR prescriptions/1/items", "DELETE DOCTOR prescriptions/1/items/2",
            "PUT PATIENT certificates/requests/2", "DELETE DOCTOR medical-records/abc", "PUT DOCTOR notifications/sample", "POST DOCTOR users/1/availabilities", "POST PATIENT appointments",
            "POST DOCTOR medical-records/1/consultations", "POST DOCTOR prescriptions",
            "POST DOCTOR invoices", "GET DOCTOR notification-templates",
            "POST DOCTOR forms/doctor", "POST PATIENT certificates/requests");
    }

    @ParameterizedTest @MethodSource("routes")
    void access(String row) {
        var parts = row.split(" ");
        var verb = HttpMethod.valueOf(parts[0]);
        String role = parts[1], path = "/api/" + parts[2];
        try (var ctx = new AnnotationConfigApplicationContext(Config.class)) {
            var client = WebTestClient.bindToApplicationContext(ctx).build();
            client.method(verb).uri(path).exchange().expectStatus().isUnauthorized();
            client.method(verb).uri(path).headers(h -> h.setBearerAuth(role.equals("DOCTOR") ? "PATIENT" : "DOCTOR"))
                .exchange().expectStatus().isForbidden();
            client.method(verb).uri(path).headers(h -> h.setBearerAuth(role)).exchange().expectStatus().isOk();
        }
    }
}
