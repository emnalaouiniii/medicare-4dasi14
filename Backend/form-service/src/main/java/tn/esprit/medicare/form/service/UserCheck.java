package tn.esprit.medicare.form.service;

import org.springframework.stereotype.Component;
import tn.esprit.medicare.form.client.UserClient;
import tn.esprit.medicare.form.exception.ResourceNotFoundException;

/** Vérifie dans user-service (OpenFeign) que le patient et le médecin existent avec le bon rôle. */
@Component
public class UserCheck {

    private final UserClient userClient;

    public UserCheck(UserClient userClient) {
        this.userClient = userClient;
    }

    public void requirePatientAndDoctor(Long patientId, Long doctorId) {
        if (!userClient.exists(patientId, "PATIENT")) {
            throw new ResourceNotFoundException("Patient introuvable avec l'id " + patientId);
        }
        if (!userClient.exists(doctorId, "DOCTOR")) {
            throw new ResourceNotFoundException("Médecin introuvable avec l'id " + doctorId);
        }
    }
}
