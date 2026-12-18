package com.mcloud.rfq;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RfqRepository extends JpaRepository<Rfq, UUID> {
    Optional<Rfq> findByProjectId(UUID projectId);
    List<Rfq> findAllByOrderBySubmittedAtDesc();
}
