package com.mcloud.dfm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProjectStakeholderRepository extends JpaRepository<ProjectStakeholder, UUID> {
    List<ProjectStakeholder> findByProjectIdOrderByInvitedAtAsc(UUID projectId);
}
