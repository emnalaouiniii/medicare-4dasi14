package tn.esprit.medicare.billing.service;

import tn.esprit.medicare.billing.dto.ServiceRateRequest;
import tn.esprit.medicare.billing.entity.ServiceRate;
import tn.esprit.medicare.billing.repository.ServiceRateRepository;
import tn.esprit.medicare.billing.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ServiceRateService {
    private final ServiceRateRepository repository;

    public ServiceRateService(ServiceRateRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ServiceRate> list() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public ServiceRate get(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("ServiceRate introuvable : " + id));
    }

    public ServiceRate create(ServiceRateRequest request) {
        var entry = new ServiceRate();
        entry.revise(request.label(), request.amount());
        return repository.save(entry);
    }

    public ServiceRate update(Long id, ServiceRateRequest request) {
        var entry = get(id);
        entry.revise(request.label(), request.amount());
        return entry;
    }

    public void delete(Long id) { repository.delete(get(id)); }
}
