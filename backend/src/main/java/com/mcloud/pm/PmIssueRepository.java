package com.mcloud.pm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PmIssueRepository extends JpaRepository<PmIssue, UUID> {
    List<PmIssue> findByPmProjectIdOrderByCreatedAtDesc(UUID pmProjectId);
}
