package tn.esprit.medicare.appointment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Appels synchrones vers user-service (patients, médecins, créneaux), résolus par Eureka. */
@FeignClient(name = "USER-SERVICE")
public interface UserClient {

    /** role = PATIENT ou DOCTOR */
    @GetMapping("/api/users/{id}/exists")
    boolean exists(@PathVariable("id") Long id, @RequestParam("role") String role);

    @GetMapping("/api/availabilities/{slotId}")
    SlotDto getSlot(@PathVariable("slotId") Long slotId);

    @PatchMapping("/api/availabilities/{slotId}/book")
    SlotDto book(@PathVariable("slotId") Long slotId);

    @PatchMapping("/api/availabilities/{slotId}/release")
    SlotDto release(@PathVariable("slotId") Long slotId);
}
