package com.mcloud.crm;

import com.mcloud.auth.Account;
import com.mcloud.auth.AccountRepository;
import com.mcloud.auth.Contact;
import com.mcloud.auth.ContactRepository;
import com.mcloud.common.ApiException;
import com.mcloud.pm.PmProjectRepository;
import com.mcloud.quote.QuoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/crm")
@PreAuthorize("hasAnyRole('SALES_ENGINEER', 'PROJECT_MANAGER', 'CRM_USER', 'ADMIN')")
public class CrmController {

    private final CrmRecordRepository crmRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final QuoteRepository quoteRepository;
    private final PmProjectRepository pmProjectRepository;

    public CrmController(CrmRecordRepository crmRepository,
                         AccountRepository accountRepository,
                         ContactRepository contactRepository,
                         QuoteRepository quoteRepository,
                         PmProjectRepository pmProjectRepository) {
        this.crmRepository = crmRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.quoteRepository = quoteRepository;
        this.pmProjectRepository = pmProjectRepository;
    }

    @GetMapping("/records")
    public Map<String, Object> searchRecords(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean showAll,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        long total = crmRepository.count();
        long openQuotes = crmRepository.countByRoute("sales");
        long projects = crmRepository.countByRoute("pm");

        if (q.isBlank() && !showAll) {
            return Map.of(
                    "records", List.of(),
                    "totalElements", 0,
                    "kpis", Map.of("totalRecords", total, "openQuotes", openQuotes, "projects", projects)
            );
        }

        Page<CrmRecord> result = crmRepository.search(q.trim(), PageRequest.of(page, Math.min(size, 200)));
        return Map.of(
                "records", result.getContent(),
                "totalElements", result.getTotalElements(),
                "kpis", Map.of("totalRecords", total, "openQuotes", openQuotes, "projects", projects)
        );
    }

    @GetMapping("/records/{id}")
    public Map<String, Object> getRecordDetail(@PathVariable UUID id) {
        CrmRecord rec = crmRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CRM_NOT_FOUND", "CRM record not found."));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("record", rec);
        if (rec.getProjectId() != null) {
            quoteRepository.findByProjectId(rec.getProjectId()).ifPresent(q -> out.put("quote", q));
            pmProjectRepository.findByProjectId(rec.getProjectId()).ifPresent(pm -> out.put("pmProject", pm));
        }
        return out;
    }

    @PatchMapping("/records/{id}")
    @Transactional
    public CrmRecord updateRecord(@PathVariable UUID id, @RequestBody Map<String, String> patch) {
        CrmRecord rec = crmRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CRM_NOT_FOUND", "CRM record not found."));
        if (patch.containsKey("status")) rec.setStatus(patch.get("status"));
        if (patch.containsKey("stage")) rec.setStage(patch.get("stage"));
        if (patch.containsKey("poNumber")) rec.setPoNumber(patch.get("poNumber"));
        rec.setUpdatedAt(Instant.now());
        return crmRepository.save(rec);
    }

    @GetMapping("/forecast")
    public List<Map<String, Object>> forecastSummary() {
        List<String> salesStages = List.of("New Lead", "Qualified", "Quoted", "Negotiation", "Verbal Commit", "Won", "Lost");
        List<CrmRecord> all = crmRepository.findAll();
        return salesStages.stream().map(stage -> {
            List<CrmRecord> matching = all.stream().filter(r -> stage.equalsIgnoreCase(r.getStage())).toList();
            BigDecimal revenue = matching.stream().map(CrmRecord::getRevenue).reduce(BigDecimal.ZERO, BigDecimal::add);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("stage", stage);
            row.put("count", matching.size());
            row.put("revenue", revenue);
            return row;
        }).toList();
    }

    @GetMapping("/companies/{accountId}")
    public Map<String, Object> companyPage(@PathVariable UUID accountId) {
        Account account = accountRepository.findById(accountId).orElseThrow();
        List<Contact> contacts = contactRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        List<CrmRecord> records = crmRepository.findByAccountIdOrderByUpdatedAtDesc(accountId);
        return Map.of("account", account, "contacts", contacts, "records", records);
    }

    @GetMapping("/customers/{contactId}")
    public Map<String, Object> customerPage(@PathVariable UUID contactId) {
        Contact contact = contactRepository.findById(contactId).orElseThrow();
        List<CrmRecord> records = crmRepository.findByContactIdOrderByUpdatedAtDesc(contactId);
        return Map.of("contact", contact, "records", records);
    }
}
