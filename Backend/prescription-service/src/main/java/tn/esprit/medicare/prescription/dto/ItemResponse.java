package tn.esprit.medicare.prescription.dto;

import tn.esprit.medicare.prescription.entity.PrescriptionItem;

public record ItemResponse(Long id, String medicationName, String dosage, String duration) {
    public static ItemResponse from(PrescriptionItem item) {
        return new ItemResponse(item.getId(), item.getMedicationName(), item.getDosage(), item.getDuration());
    }
}
