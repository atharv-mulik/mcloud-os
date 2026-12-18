package com.mcloud.dfm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DfmCommentRepository extends JpaRepository<DfmComment, UUID> {
    List<DfmComment> findByProjectIdOrderByCreatedAtAsc(UUID projectId);
}
