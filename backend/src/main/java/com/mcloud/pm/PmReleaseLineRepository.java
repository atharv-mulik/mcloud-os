package com.mcloud.pm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PmReleaseLineRepository extends JpaRepository<PmReleaseLine, UUID> {
    List<PmReleaseLine> findByPmProjectId(UUID pmProjectId);
}
