package com.mcloud.quote;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FamilyMoldGroupRepository extends JpaRepository<FamilyMoldGroup, UUID> {
    List<FamilyMoldGroup> findByQuoteIdOrderByGroupCodeAsc(UUID quoteId);
}
