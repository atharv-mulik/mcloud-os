package com.mcloud.cad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CadFileRepository extends JpaRepository<CadFile, UUID> {
    List<CadFile> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
}
