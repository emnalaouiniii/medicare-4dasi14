package tn.esprit.medicare.record.dto;

import java.util.List;

/** Mise à jour des informations générales du dossier. */
public record MedicalRecordUpdateRequest(
        String bloodPressure,
        List<String> antecedents,
        List<String> allergies
) {
}
