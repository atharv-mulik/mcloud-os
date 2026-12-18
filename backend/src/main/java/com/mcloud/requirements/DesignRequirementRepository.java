package com.mcloud.requirements;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DesignRequirementRepository extends JpaRepository<DesignRequirement, UUID> {
    List<DesignRequirement> findByProjectIdOrderByUpdatedAtAsc(UUID projectId);
    void deleteByProjectId(UUID projectId);
}
