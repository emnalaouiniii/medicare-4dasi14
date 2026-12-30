package tn.esprit.medicare.certificate.service;

import tn.esprit.medicare.certificate.dto.CertificateTemplateRequest;
import tn.esprit.medicare.certificate.entity.CertificateTemplate;
import tn.esprit.medicare.certificate.repository.CertificateTemplateRepository;
import tn.esprit.medicare.certificate.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class CertificateTemplateService {
    private final CertificateTemplateRepository repository;

    public CertificateTemplateService(CertificateTemplateRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CertificateTemplate> list() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public CertificateTemplate get(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResourceNotFoundException("CertificateTemplate introuvable : " + id));
    }

    public CertificateTemplate create(CertificateTemplateRequest request) {
        var entry = new CertificateTemplate();
        entry.revise(request.label(), request.content());
        return repository.save(entry);
    }

    public CertificateTemplate update(Long id, CertificateTemplateRequest request) {
        var entry = get(id);
        entry.revise(request.label(), request.content());
        return entry;
    }

    public void delete(Long id) { repository.delete(get(id)); }
}
