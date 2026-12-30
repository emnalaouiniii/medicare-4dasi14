package tn.esprit.medicare.appointment.service;

import tn.esprit.medicare.appointment.dto.AppointmentTypeRequest;
import tn.esprit.medicare.appointment.entity.AppointmentType;
import tn.esprit.medicare.appointment.repository.AppointmentTypeRepository;
import tn.esprit.medicare.appointment.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class AppointmentTypeService {
    private final AppointmentTypeRepository repository;

    public AppointmentTypeService(AppointmentTypeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AppointmentType> list() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public AppointmentType get(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("AppointmentType introuvable : " + id));
    }

    public AppointmentType create(AppointmentTypeRequest request) {
        var entry = new AppointmentType();
        entry.revise(request.label(), request.durationMinutes());
        return repository.save(entry);
    }

    public AppointmentType update(Long id, AppointmentTypeRequest request) {
        var entry = get(id);
        entry.revise(request.label(), request.durationMinutes());
        return entry;
    }

    public void delete(Long id) { repository.delete(get(id)); }
}
