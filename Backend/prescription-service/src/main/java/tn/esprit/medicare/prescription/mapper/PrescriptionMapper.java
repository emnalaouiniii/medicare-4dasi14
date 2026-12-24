package tn.esprit.medicare.prescription.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.medicare.prescription.dto.PrescriptionItemDto;
import tn.esprit.medicare.prescription.dto.PrescriptionRequest;
import tn.esprit.medicare.prescription.dto.PrescriptionResponse;
import tn.esprit.medicare.prescription.entity.Prescription;
import tn.esprit.medicare.prescription.entity.PrescriptionItem;

@Component
public class PrescriptionMapper {

    /** Copie les champs modifiables et remplace toutes les lignes. */
    public void update(Prescription p, PrescriptionRequest r) {
        p.setPatientId(r.patientId());
        p.setDoctorId(r.doctorId());
        p.setAppointmentId(r.appointmentId());
        p.setNotes(r.notes());
        p.getItems().clear();
        for (PrescriptionItemDto dto : r.items()) {
            PrescriptionItem item = new PrescriptionItem();
            item.setMedicationName(dto.medicationName());
            item.setDosage(dto.dosage());
            item.setDuration(dto.duration());
            p.addItem(item);
        }
    }

    public PrescriptionResponse toResponse(Prescription p) {
        return new PrescriptionResponse(p.getId(), p.getPatientId(), p.getDoctorId(), p.getAppointmentId(),
                p.getIssueDate(), p.getStatus(), p.getNotes(), p.getDispensedAt(),
                p.getItems().stream()
                        .map(i -> new PrescriptionItemDto(i.getId(), i.getMedicationName(), i.getDosage(), i.getDuration()))
                        .toList());
    }
}
