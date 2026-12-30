package tn.esprit.medicare.user.service;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.medicare.user.dto.AvailabilityRequest;
import tn.esprit.medicare.user.dto.AvailabilityResponse;
import tn.esprit.medicare.user.entity.Availability;
import tn.esprit.medicare.user.entity.User;
import tn.esprit.medicare.user.enums.Role;
import tn.esprit.medicare.user.enums.SlotStatus;
import tn.esprit.medicare.user.exception.BadRequestException;
import tn.esprit.medicare.user.exception.ConflictException;
import tn.esprit.medicare.user.exception.ResourceNotFoundException;
import tn.esprit.medicare.user.mapper.UserMapper;
import tn.esprit.medicare.user.repository.AvailabilityRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class AvailabilityService {

    private final AvailabilityRepository repository;
    private final UserService userService;
    private final UserMapper mapper;

    public AvailabilityService(AvailabilityRepository repository, UserService userService, UserMapper mapper) {
        this.repository = repository;
        this.userService = userService;
        this.mapper = mapper;
    }

    public AvailabilityResponse update(Long slotId, Long doctorId, AvailabilityRequest r) {
        Availability slot = findOrThrow(slotId);
        if (!doctorId.equals(slot.getDoctor().getId())) {
            throw new tn.esprit.medicare.user.exception.ProfileAccessDenied();
        }
        if (slot.getStatus() != SlotStatus.FREE) {
            throw new ConflictException("Impossible de modifier un créneau réservé");
        }
        if (!r.endTime().isAfter(r.startTime())) {
            throw new BadRequestException("L'heure de fin doit être après l'heure de début");
        }
        boolean overlaps = repository.findByDoctorIdAndDateOrderByStartTimeAsc(doctorId, r.date())
                .stream().anyMatch(other -> !slotId.equals(other.getId())
                        && other.getStartTime().isBefore(r.endTime()) && other.getEndTime().isAfter(r.startTime()));
        if (overlaps) throw new ConflictException("Chevauchement avec un autre créneau");
        slot.setDate(r.date());
        slot.setStartTime(r.startTime());
        slot.setEndTime(r.endTime());
        return mapper.toResponse(repository.saveAndFlush(slot));
    }

    public AvailabilityResponse create(Long doctorId, AvailabilityRequest r) {
        User doctor = findDoctor(doctorId);
        if (!r.endTime().isAfter(r.startTime())) {
            throw new BadRequestException("L'heure de fin doit être après l'heure de début");
        }
        if (repository.existsByDoctorIdAndDateAndStartTimeLessThanAndEndTimeGreaterThan(
                doctorId, r.date(), r.endTime(), r.startTime())) {
            throw new ConflictException("Ce créneau chevauche un créneau existant du médecin");
        }
        Availability a = new Availability();
        a.setDoctor(doctor);
        a.setDate(r.date());
        a.setStartTime(r.startTime());
        a.setEndTime(r.endTime());
        a.setStatus(SlotStatus.FREE);
        return mapper.toResponse(repository.save(a));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getByDoctor(Long doctorId, LocalDate date, boolean onlyFree) {
        findDoctor(doctorId);
        List<Availability> slots;
        if (date != null) {
            slots = onlyFree
                    ? repository.findByDoctorIdAndDateAndStatusOrderByStartTimeAsc(doctorId, date, SlotStatus.FREE)
                    : repository.findByDoctorIdAndDateOrderByStartTimeAsc(doctorId, date);
        } else {
            slots = onlyFree
                    ? repository.findByDoctorIdAndStatusOrderByDateAscStartTimeAsc(doctorId, SlotStatus.FREE)
                    : repository.findByDoctorIdOrderByDateAscStartTimeAsc(doctorId);
        }
        return slots.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse getById(Long slotId) {
        return mapper.toResponse(findOrThrow(slotId));
    }

    /** Appelé par appointment-service : FREE → BOOKED, 409 si déjà réservé. */
    public AvailabilityResponse book(Long slotId) {
        Availability a = findOrThrow(slotId);
        if (a.getStatus() == SlotStatus.BOOKED) {
            throw new ConflictException("Le créneau " + slotId + " est déjà réservé");
        }
        a.setStatus(SlotStatus.BOOKED);
        try {
            return mapper.toResponse(repository.saveAndFlush(a));
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new ConflictException("Le créneau " + slotId + " vient d'être réservé par quelqu'un d'autre");
        }
    }

    /** Appelé par appointment-service à l'annulation : BOOKED → FREE. */
    public AvailabilityResponse release(Long slotId) {
        Availability a = findOrThrow(slotId);
        a.setStatus(SlotStatus.FREE);
        return mapper.toResponse(repository.save(a));
    }

    public void delete(Long slotId) {
        Availability a = findOrThrow(slotId);
        if (a.getStatus() == SlotStatus.BOOKED) {
            throw new ConflictException("Impossible de supprimer un créneau réservé");
        }
        repository.delete(a);
    }

    private User findDoctor(Long doctorId) {
        User u = userService.findOrThrow(doctorId);
        if (u.getRole() != Role.DOCTOR) {
            throw new BadRequestException("L'utilisateur " + doctorId + " n'est pas un médecin");
        }
        return u;
    }

    private Availability findOrThrow(Long slotId) {
        return repository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("Créneau introuvable avec l'id " + slotId));
    }
}
