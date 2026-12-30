package tn.esprit.medicare.certificate.repository;

import tn.esprit.medicare.certificate.entity.CertificateTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateTemplateRepository extends JpaRepository<CertificateTemplate, Long> {}
