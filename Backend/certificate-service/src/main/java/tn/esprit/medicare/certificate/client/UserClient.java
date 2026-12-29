package tn.esprit.medicare.certificate.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Appel synchrone vers user-service, résolu par Eureka (nom USER-SERVICE). */
@FeignClient(name = "USER-SERVICE")
public interface UserClient {
    record CurrentUser(Long id, String role) {}

    @GetMapping("/api/auth/me")
    CurrentUser current(@org.springframework.web.bind.annotation.RequestHeader("Authorization") String token);


    /** role = PATIENT ou DOCTOR */
    @GetMapping("/api/users/{id}/exists")
    boolean exists(@PathVariable("id") Long id, @RequestParam("role") String role);
}
