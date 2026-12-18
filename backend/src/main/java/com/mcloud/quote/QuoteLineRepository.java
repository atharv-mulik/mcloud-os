package com.mcloud.quote;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface QuoteLineRepository extends JpaRepository<QuoteLine, UUID> {
    List<QuoteLine> findByQuoteIdOrderBySortOrderAsc(UUID quoteId);
}
