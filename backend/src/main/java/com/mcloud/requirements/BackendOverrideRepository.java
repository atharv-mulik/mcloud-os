package com.mcloud.requirements;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface BackendOverrideRepository extends JpaRepository<BackendOverride, UUID> {
    List<BackendOverride> findByProjectIdOrderByCreatedAtDesc(UUID projectId);
}
