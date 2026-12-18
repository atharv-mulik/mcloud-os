package com.mcloud.crm;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrmRecordRepository extends JpaRepository<CrmRecord, UUID> {
    Optional<CrmRecord> findByProjectId(UUID projectId);
    Optional<CrmRecord> findByQuoteId(String quoteId);
    List<CrmRecord> findByAccountIdOrderByUpdatedAtDesc(UUID accountId);
    List<CrmRecord> findByContactIdOrderByUpdatedAtDesc(UUID contactId);

    long countByRoute(String route);

    @Query("""
            SELECT c FROM CrmRecord c
            WHERE (:q = '' OR
                   LOWER(c.customerName) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(c.company) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(c.quoteId) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(COALESCE(c.poNumber, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(COALESCE(c.process, '')) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(c.status) LIKE LOWER(CONCAT('%', :q, '%')) OR
                   LOWER(c.stage) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY c.updatedAt DESC
            """)
    Page<CrmRecord> search(@Param("q") String q, Pageable pageable);
}
