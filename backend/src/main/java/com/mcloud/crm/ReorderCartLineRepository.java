package com.mcloud.crm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ReorderCartLineRepository extends JpaRepository<ReorderCartLine, UUID> {
    List<ReorderCartLine> findByReorderCartId(UUID reorderCartId);
    void deleteByReorderCartId(UUID reorderCartId);
}
