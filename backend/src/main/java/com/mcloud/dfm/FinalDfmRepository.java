package com.mcloud.dfm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface FinalDfmRepository extends JpaRepository<FinalDfm, UUID> {
    Optional<FinalDfm> findByProjectId(UUID projectId);
}
