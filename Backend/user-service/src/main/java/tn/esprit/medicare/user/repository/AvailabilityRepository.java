package tn.esprit.medicare.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.medicare.user.entity.Availability;
import tn.esprit.medicare.user.enums.SlotStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByDoctorIdOrderByDateAscStartTimeAsc(Long doctorId);

    List<Availability> findByDoctorIdAndStatusOrderByDateAscStartTimeAsc(Long doctorId, SlotStatus status);

    List<Availability> findByDoctorIdAndDateOrderByStartTimeAsc(Long doctorId, LocalDate date);

    List<Availability> findByDoctorIdAndDateAndStatusOrderByStartTimeAsc(Long doctorId, LocalDate date, SlotStatus status);

    /** Chevauchement : un créneau existant commence avant la fin ET finit après le début du nouveau. */
    boolean existsByDoctorIdAndDateAndStartTimeLessThanAndEndTimeGreaterThan(
            Long doctorId, LocalDate date, LocalTime newEnd, LocalTime newStart);

    void deleteByDoctorId(Long doctorId);
}
