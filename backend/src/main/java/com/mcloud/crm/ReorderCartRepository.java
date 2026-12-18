package com.mcloud.crm;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ReorderCartRepository extends JpaRepository<ReorderCart, UUID> {
    Optional<ReorderCart> findFirstByCreatedByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status);
}
