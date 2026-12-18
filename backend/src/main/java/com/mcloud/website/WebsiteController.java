package com.mcloud.website;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecord;
import com.mcloud.crm.CrmRecordRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/public")
public class WebsiteController {

    private static final List<WebsiteDtos.ResourceCard> RESOURCES = List.of(
            new WebsiteDtos.ResourceCard(
                    "injection-molding-dfm-guide",
                    "Injection Molding DFM & Tooling Guide",
                    "Design Guide",
                    "Draft angles, uniform wall thickness, rib ratios, and gating strategy for production molds.",
                    "/api/v1/public/resources/injection-molding-dfm-guide/download"
            ),
            new WebsiteDtos.ResourceCard(
                    "family-mold-cost-playbook",
                    "Family Mold & Multi-Cavity Playbook",
                    "Cost Optimization",
                    "When to combine parts into a shared family mold vs. standalone tooling.",
                    "/api/v1/public/resources/family-mold-cost-playbook/download"
            ),
            new WebsiteDtos.ResourceCard(
                    "itar-medical-quality-checklist",
                    "Medical & ITAR Production Quality Checklist",
                    "Compliance",
                    "FAI, PPAP Level 3, CMM inspection, and traceability requirements for regulated programs.",
                    "/api/v1/public/resources/itar-medical-quality-checklist/download"
            )
    );

    private final CrmRecordRepository crmRecordRepository;
    private final NewsletterSubscriptionRepository newsletterRepository;
    private final SequenceGeneratorService sequenceGenerator;

    public WebsiteController(CrmRecordRepository crmRecordRepository,
                             NewsletterSubscriptionRepository newsletterRepository,
                             SequenceGeneratorService sequenceGenerator) {
        this.crmRecordRepository = crmRecordRepository;
        this.newsletterRepository = newsletterRepository;
        this.sequenceGenerator = sequenceGenerator;
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String, String> submitContactLead(@Valid @RequestBody WebsiteDtos.ContactLeadRequest req) {
        String email = req.email().trim().toLowerCase();
        String domain = email.contains("@") ? email.substring(email.indexOf('@') + 1) : "Website Lead";

        CrmRecord crm = new CrmRecord();
        crm.setQuoteId(sequenceGenerator.nextCrmQuoteId());
        crm.setRecordType("Website Inquiry");
        crm.setCustomerName(req.name().trim());
        crm.setCompany(domain);
        crm.setEmail(email);
        crm.setProcess(req.programType());
        crm.setStatus("New RFQ");
        crm.setStage("New Lead");
        crm.setRoute("sales");
        crm.setNextFollowUp(LocalDate.now());
        crm.setRfqOrigin("CUSTOMER_DRIVEN");
        crm.setRfqOriginSource("MCLOUD Website Contact");
        crmRecordRepository.save(crm);

        return Map.of("quoteId", crm.getQuoteId(), "status", "submitted");
    }

    @PostMapping("/newsletter")
    @Transactional
    public Map<String, String> subscribeNewsletter(@Valid @RequestBody WebsiteDtos.NewsletterRequest req) {
        String email = req.email().trim().toLowerCase();
        NewsletterSubscription sub = newsletterRepository.findByEmailIgnoreCase(email)
                .orElseGet(NewsletterSubscription::new);
        sub.setEmail(email);
        sub.setProcesses(req.processes() != null ? req.processes() : List.of());
        newsletterRepository.save(sub);
        return Map.of("status", "subscribed", "email", email);
    }

    @GetMapping("/resources")
    public List<WebsiteDtos.ResourceCard> listResources() {
        return RESOURCES;
    }

    @GetMapping("/resources/{slug}/download")
    public ResponseEntity<byte[]> downloadResource(@PathVariable String slug) {
        WebsiteDtos.ResourceCard card = RESOURCES.stream()
                .filter(r -> r.slug().equals(slug))
                .findFirst()
                .orElse(RESOURCES.get(0));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();
        doc.add(new Paragraph("MCLOUD Tooling + Production OS — " + card.title()));
        doc.add(new Paragraph("Category: " + card.category()));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph(card.summary()));
        doc.add(new Paragraph(" "));
        doc.add(new Paragraph("Published by PrintForm / MCLOUD Engineering Team — 3423 Piedmont Rd NE, Atlanta, GA 30305"));
        doc.close();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + card.slug() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(out.toByteArray());
    }
}
