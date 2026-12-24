package tn.esprit.medicare.billing.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Appel synchrone vers user-service, résolu par Eureka (nom USER-SERVICE). */
@FeignClient(name = "USER-SERVICE")
public interface UserClient {

    /** role = PATIENT ou DOCTOR */
    @GetMapping("/api/users/{id}/exists")
    boolean exists(@PathVariable("id") Long id, @RequestParam("role") String role);

    /** Profil complet : utilisé pour récupérer le tarif de consultation du médecin. */
    @GetMapping("/api/users/{id}")
    UserDto getUser(@PathVariable("id") Long id);
}
