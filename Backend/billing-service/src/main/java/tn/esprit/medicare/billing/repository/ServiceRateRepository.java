package tn.esprit.medicare.billing.repository;

import tn.esprit.medicare.billing.entity.ServiceRate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRateRepository extends JpaRepository<ServiceRate, Long> {}
