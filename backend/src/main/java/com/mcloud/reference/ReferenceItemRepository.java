package com.mcloud.reference;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReferenceItemRepository extends JpaRepository<ReferenceItem, UUID> {
    List<ReferenceItem> findByActiveTrueOrderByCategoryAscSortOrderAsc();
    List<ReferenceItem> findByCategoryAndActiveTrueOrderBySortOrderAsc(String category);
    Optional<ReferenceItem> findByCategoryAndCode(String category, String code);
}
