package com.mcloud.cad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DrawingRepository extends JpaRepository<Drawing, UUID> {
    List<Drawing> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
    List<Drawing> findByMatchedCadFileId(UUID matchedCadFileId);
}
