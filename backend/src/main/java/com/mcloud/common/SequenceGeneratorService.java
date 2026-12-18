package com.mcloud.common;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates collision-free business identifiers using PostgreSQL sequences (FR-DATA-02).
 */
@Service
public class SequenceGeneratorService {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public long nextVal(String sequenceName) {
        Object result = entityManager.createNativeQuery("SELECT nextval(:seq)")
                .setParameter("seq", sequenceName)
                .getSingleResult();
        return ((Number) result).longValue();
    }

    @Transactional
    public String nextCrmQuoteId() {
        return "PF" + nextVal("seq_crm_pf_id");
    }

    @Transactional
    public String nextQuoteNumber() {
        return "PFQ" + nextVal("seq_quote_pfq_id");
    }

    @Transactional
    public String nextProjectCode() {
        return "PF-" + nextVal("seq_project_pf_id");
    }

    @Transactional
    public String nextRfqCode() {
        return "RFQ-" + nextVal("seq_rfq_id");
    }

    @Transactional
    public String nextOrderReceipt() {
        return "ORD-" + nextVal("seq_order_id");
    }
}
