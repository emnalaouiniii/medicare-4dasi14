package tn.esprit.medicare.appointment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.appointment.entity.Appointment;
import tn.esprit.medicare.appointment.enums.AppointmentStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientIdOrderByDateTimeDesc(Long patientId);

    List<Appointment> findByDoctorIdOrderByDateTimeAsc(Long doctorId);

    List<Appointment> findByDoctorIdAndDateTimeBetweenOrderByDateTimeAsc(Long doctorId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByStatusOrderByDateTimeAsc(AppointmentStatus status);
}
