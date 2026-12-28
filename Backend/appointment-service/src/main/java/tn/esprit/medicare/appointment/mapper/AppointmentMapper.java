package tn.esprit.medicare.appointment.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.medicare.appointment.dto.AppointmentResponse;
import tn.esprit.medicare.appointment.entity.Appointment;

@Component
public class AppointmentMapper {

    public AppointmentResponse toResponse(Appointment a) {
        return toResponse(a, false);
    }

    public AppointmentResponse toResponse(Appointment a, boolean notificationQueued) {
        return new AppointmentResponse(a.getId(), a.getPatientId(), a.getDoctorId(), a.getAvailabilityId(),
                a.getDateTime(), a.getReason(), a.getStatus(), a.getCreatedAt(), a.getUpdatedAt(), notificationQueued);
    }
}
