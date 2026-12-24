package tn.esprit.medicare.appointment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.appointment.entity.AppointmentHistory;

import java.util.List;

public interface AppointmentHistoryRepository extends JpaRepository<AppointmentHistory, Long> {

    List<AppointmentHistory> findByAppointment_IdOrderByChangedAtAsc(Long appointmentId);

    void deleteByAppointment_Id(Long appointmentId);
}
