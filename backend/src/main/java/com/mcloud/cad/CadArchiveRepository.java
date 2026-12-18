package com.mcloud.cad;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CadArchiveRepository extends JpaRepository<CadArchive, UUID> {
    List<CadArchive> findByCadFileIdOrderByArchivedAtDesc(UUID cadFileId);
}
