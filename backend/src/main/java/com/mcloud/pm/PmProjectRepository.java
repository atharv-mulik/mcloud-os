package com.mcloud.pm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PmProjectRepository extends JpaRepository<PmProject, UUID> {
    Optional<PmProject> findByProjectId(UUID projectId);
    List<PmProject> findAllByOrderByUpdatedAtDesc();
}
