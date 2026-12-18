package com.mcloud.quote;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface QuoteQtyBreakRepository extends JpaRepository<QuoteQtyBreak, UUID> {
    List<QuoteQtyBreak> findByQuoteLineIdOrderByBreakOrderAsc(UUID quoteLineId);
    void deleteByQuoteLineId(UUID quoteLineId);
}
