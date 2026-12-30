package tn.esprit.medicare.appointment.repository;

import tn.esprit.medicare.appointment.entity.AppointmentType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentTypeRepository extends JpaRepository<AppointmentType, Long> {}
