package com.mcloud.quote;

import com.mcloud.auth.SecurityUtils;
import com.mcloud.cad.S3StorageService;
import com.mcloud.document.FormalQuotationPdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/quotes")
public class QuoteController {

    private final QuoteService quoteService;
    private final QuoteRepository quoteRepository;
    private final FormalQuotationPdfService pdfService;

    public QuoteController(QuoteService quoteService,
                           QuoteRepository quoteRepository,
                           FormalQuotationPdfService pdfService) {
        this.quoteService = quoteService;
        this.quoteRepository = quoteRepository;
        this.pdfService = pdfService;
    }

    @GetMapping("/by-project/{projectId}")
    public QuoteDtos.QuoteWorkspaceResponse getOrCreateByProject(@PathVariable UUID projectId) {
        return quoteService.getOrCreateForProject(projectId);
    }

    @GetMapping("/{quoteId}")
    public QuoteDtos.QuoteWorkspaceResponse getWorkspace(@PathVariable UUID quoteId) {
        return quoteService.getWorkspace(quoteId);
    }

    @PutMapping("/{quoteId}/header")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse updateHeader(@PathVariable UUID quoteId,
                                                         @RequestBody QuoteDtos.UpdateHeaderRequest req) {
        return quoteService.updateHeader(quoteId, req, SecurityUtils.currentUser());
    }

    @PutMapping("/{quoteId}/lines/{lineId}")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse updateLine(@PathVariable UUID quoteId,
                                                       @PathVariable UUID lineId,
                                                       @RequestBody QuoteDtos.UpdateLineRequest req) {
        return quoteService.updateLine(quoteId, lineId, req, SecurityUtils.currentUser());
    }

    @PostMapping("/{quoteId}/lines")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse addLine(@PathVariable UUID quoteId) {
        return quoteService.addLine(quoteId);
    }

    @DeleteMapping("/{quoteId}/lines/{lineId}")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse removeLine(@PathVariable UUID quoteId, @PathVariable UUID lineId) {
        return quoteService.removeLine(quoteId, lineId);
    }

    @PostMapping("/{quoteId}/family-groups")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse createFamilyGroup(@PathVariable UUID quoteId,
                                                              @RequestBody QuoteDtos.CreateFamilyGroupRequest req) {
        return quoteService.createFamilyGroup(quoteId, req);
    }

    @DeleteMapping("/{quoteId}/family-groups/{groupId}")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse deleteFamilyGroup(@PathVariable UUID quoteId, @PathVariable UUID groupId) {
        return quoteService.deleteFamilyGroup(quoteId, groupId);
    }

    @PostMapping("/{quoteId}/zonos/calculate")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public ZonosPackage calculateZonos(@PathVariable UUID quoteId) {
        return quoteService.calculateZonos(quoteId);
    }

    @PostMapping("/{quoteId}/finalize")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse finalizeQuote(@PathVariable UUID quoteId,
                                                          @RequestParam(defaultValue = "false") boolean finalDfmAccepted) {
        return quoteService.finalizeQuote(quoteId, finalDfmAccepted, SecurityUtils.currentUser());
    }

    @PostMapping("/{quoteId}/unlock")
    @PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
    public QuoteDtos.QuoteWorkspaceResponse unlock(@PathVariable UUID quoteId) {
        return quoteService.unlockNextRevision(quoteId, SecurityUtils.currentUser());
    }

    @GetMapping("/{quoteId}/pdf")
    public ResponseEntity<byte[]> generatePdf(@PathVariable UUID quoteId,
                                              @RequestParam(defaultValue = "true") boolean preview) {
        var ws = quoteService.getWorkspace(quoteId);
        if (!preview) {
            Quote q = ws.quote();
            q.setPrintStatus("Issued Rev " + q.getRevision());
            quoteRepository.save(q);
        } else {
            Quote q = ws.quote();
            q.setPreviewStatus("Previewed");
            quoteRepository.save(q);
        }
        byte[] pdf = pdfService.generatePdf(ws, preview);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + ws.quote().getQuoteNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
