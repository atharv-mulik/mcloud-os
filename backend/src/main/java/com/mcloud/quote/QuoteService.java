package com.mcloud.quote;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.*;
import com.mcloud.cad.CadFile;
import com.mcloud.cad.CadFileRepository;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirement;
import com.mcloud.requirements.DesignRequirementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class QuoteService {

    private final QuoteRepository quoteRepository;
    private final QuoteLineRepository lineRepository;
    private final QuoteQtyBreakRepository breakRepository;
    private final FamilyMoldGroupRepository familyRepository;
    private final ZonosPackageRepository zonosRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final DesignRequirementRepository requirementRepository;
    private final CadFileRepository cadFileRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final AuditService auditService;

    public QuoteService(QuoteRepository quoteRepository,
                        QuoteLineRepository lineRepository,
                        QuoteQtyBreakRepository breakRepository,
                        FamilyMoldGroupRepository familyRepository,
                        ZonosPackageRepository zonosRepository,
                        ProjectRepository projectRepository,
                        ProjectService projectService,
                        DesignRequirementRepository requirementRepository,
                        CadFileRepository cadFileRepository,
                        AccountRepository accountRepository,
                        ContactRepository contactRepository,
                        CrmRecordRepository crmRecordRepository,
                        SequenceGeneratorService sequenceGenerator,
                        AuditService auditService) {
        this.quoteRepository = quoteRepository;
        this.lineRepository = lineRepository;
        this.breakRepository = breakRepository;
        this.familyRepository = familyRepository;
        this.zonosRepository = zonosRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.requirementRepository = requirementRepository;
        this.cadFileRepository = cadFileRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.auditService = auditService;
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse getOrCreateForProject(UUID projectId) {
        Project project = projectService.getAuthorizedProject(projectId);
        Quote quote = quoteRepository.findByProjectId(projectId).orElseGet(() -> createInitialQuote(project));
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse getWorkspace(UUID quoteId) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found."));
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        return buildWorkspace(quote, project);
    }

    private Quote createInitialQuote(Project project) {
        Quote q = new Quote();
        q.setQuoteNumber(sequenceGenerator.nextQuoteNumber());
        q.setProjectId(project.getId());
        q = quoteRepository.save(q);

        List<DesignRequirement> designs = requirementRepository.findByProjectIdOrderByUpdatedAtAsc(project.getId());
        if (designs.isEmpty()) {
            QuoteLine line = new QuoteLine();
            line.setQuoteId(q.getId());
            line.setSortOrder(1);
            line.setDesignName("Part 1");
            line.setPartNumber("PART-001");
            line.setRevision("Rev A");
            line.setProcess(project.getTargetProcess());
            line = lineRepository.save(line);
            seedDefaultBreaks(line, List.of(1000, 2500, 10000));
        } else {
            int order = 1;
            for (DesignRequirement dr : designs) {
                CadFile cad = cadFileRepository.findById(dr.getCadFileId()).orElse(null);
                QuoteLine line = new QuoteLine();
                line.setQuoteId(q.getId());
                line.setDesignRequirementId(dr.getId());
                line.setSortOrder(order++);
                line.setDesignName(dr.getPartName());
                line.setPartNumber(dr.getPartNumber());
                line.setRevision(dr.getRevision());
                line.setFileName(cad != null ? cad.getFileName() : "");
                line.setProcess(project.getTargetProcess());
                line.setMaterial(dr.getMaterial());
                line.setColour(dr.getColour());
                line.setFinish(dr.getFinish());
                line.setTolerance(dr.getTolerance());
                line.setLeadTime(dr.getLeadTime());
                line = lineRepository.save(line);
                seedDefaultBreaks(line, List.of(
                        dr.getQty1() != null ? dr.getQty1() : 1000,
                        dr.getQty2() != null ? dr.getQty2() : 2500,
                        dr.getQty3() != null ? dr.getQty3() : 10000
                ));
            }
        }
        return q;
    }

    private void seedDefaultBreaks(QuoteLine line, List<Integer> qtys) {
        int order = 1;
        for (Integer qty : qtys) {
            QuoteQtyBreak b = new QuoteQtyBreak();
            b.setQuoteLineId(line.getId());
            b.setBreakOrder(order++);
            b.setQty(qty);
            b.setSupplierCogs(BigDecimal.ZERO);
            b.setMarginPct(BigDecimal.valueOf(34.0));
            b.setUnitPrice(BigDecimal.ZERO);
            breakRepository.save(b);
        }
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse updateHeader(UUID quoteId, QuoteDtos.UpdateHeaderRequest req, AuthenticatedUser user) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());

        if (req.quoteDate() != null) quote.setQuoteDate(req.quoteDate());
        if (req.validTill() != null) quote.setValidTill(req.validTill());
        if (req.incoterms() != null) quote.setIncoterms(req.incoterms());
        if (req.paymentTerms() != null) quote.setPaymentTerms(req.paymentTerms());
        if (req.pricingDisplayMode() != null) quote.setPricingDisplayMode(req.pricingDisplayMode());
        if (req.customerNotes() != null) quote.setCustomerNotes(req.customerNotes());
        if (req.internalNotes() != null) quote.setInternalNotes(req.internalNotes());
        if (req.rfqOrigin() != null) {
            project.setRfqOrigin(req.rfqOrigin());
            projectRepository.save(project);
            crmRecordRepository.findByProjectId(project.getId()).ifPresent(crm -> {
                crm.setRfqOrigin(req.rfqOrigin());
                crmRecordRepository.save(crm);
            });
        }
        quote.setUpdatedAt(Instant.now());
        quote = quoteRepository.save(quote);
        auditService.record("QUOTE", quote.getId(), "UPDATE_HEADER", user.userId(), user.email(), null, null);
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse updateLine(UUID quoteId, UUID lineId, QuoteDtos.UpdateLineRequest req, AuthenticatedUser user) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        QuoteLine line = lineRepository.findById(lineId)
                .filter(l -> l.getQuoteId().equals(quoteId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LINE_NOT_FOUND", "Quote line not found."));

        if (req.includeOnPrintedQuote() != null) line.setIncludeOnPrintedQuote(req.includeOnPrintedQuote());
        if (req.designName() != null) line.setDesignName(req.designName());
        if (req.partNumber() != null) line.setPartNumber(req.partNumber());
        if (req.revision() != null) line.setRevision(req.revision());
        if (req.material() != null) line.setMaterial(req.material());
        if (req.colour() != null) line.setColour(req.colour());
        if (req.finish() != null) line.setFinish(req.finish());
        if (req.texture() != null) line.setTexture(req.texture());
        if (req.tolerance() != null) line.setTolerance(req.tolerance());
        if (req.hsCode() != null) line.setHsCode(req.hsCode());
        if (req.toolingStrategy() != null) line.setToolingStrategy(req.toolingStrategy());
        if (req.cavitation() != null) line.setCavitation(req.cavitation());
        if (req.toolNumber() != null) line.setToolNumber(req.toolNumber());
        if (req.toolSteel() != null) line.setToolSteel(req.toolSteel());
        if (req.leadTime() != null) line.setLeadTime(req.leadTime());
        if (req.nreCost() != null) line.setNreCost(req.nreCost());
        if (req.annualVolume() != null) line.setAnnualVolume(req.annualVolume());
        if (req.moq() != null) line.setMoq(req.moq());
        if (req.batchSize() != null) line.setBatchSize(req.batchSize());
        if (req.zonosDdpEnabled() != null) line.setZonosDdpEnabled(req.zonosDdpEnabled());
        if (req.lineNotes() != null) line.setLineNotes(req.lineNotes());

        // Rule 6.3: Tooling COGS / Margin / Price bidirectional deterministic sync
        if (req.toolingSupplierCogs() != null) line.setToolingSupplierCogs(req.toolingSupplierCogs());
        if (req.customerToolPrice() != null && req.toolingMarginPct() == null && req.toolingSupplierCogs() == null) {
            line.setCustomerToolPrice(req.customerToolPrice());
            line.setToolingMarginPct(PricingCalculator.marginFromCogsAndSell(line.getToolingSupplierCogs(), req.customerToolPrice()));
        } else {
            if (req.toolingMarginPct() != null) {
                line.setToolingMarginPct(PricingCalculator.clampMargin(req.toolingMarginPct()));
            }
            line.setCustomerToolPrice(PricingCalculator.sellFromCogsAndMargin(line.getToolingSupplierCogs(), line.getToolingMarginPct()));
        }

        lineRepository.save(line);

        if (req.qtyBreaks() != null) {
            breakRepository.deleteByQuoteLineId(line.getId());
            int order = 1;
            for (var b : req.qtyBreaks()) {
                QuoteQtyBreak entity = new QuoteQtyBreak();
                entity.setQuoteLineId(line.getId());
                entity.setBreakOrder(order++);
                entity.setQty(Math.max(1, b.qty()));
                BigDecimal cogs = b.supplierCogs() != null ? b.supplierCogs() : BigDecimal.ZERO;
                BigDecimal margin = PricingCalculator.clampMargin(b.marginPct() != null ? b.marginPct() : BigDecimal.valueOf(34.0));
                entity.setSupplierCogs(cogs);
                entity.setMarginPct(margin);
                entity.setUnitPrice(PricingCalculator.sellFromCogsAndMargin(cogs, margin));
                breakRepository.save(entity);
            }
        }

        // Auto-recalculate Zonos DDP (FR-ZON-05)
        recalculateZonosInternal(quote, project);
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse addLine(UUID quoteId) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        List<QuoteLine> existing = lineRepository.findByQuoteIdOrderBySortOrderAsc(quoteId);

        QuoteLine line = new QuoteLine();
        line.setQuoteId(quoteId);
        line.setSortOrder(existing.size() + 1);
        line.setDesignName("New Part " + (existing.size() + 1));
        line.setPartNumber("PART-00" + (existing.size() + 1));
        line.setRevision("Rev A");
        line.setProcess(project.getTargetProcess());
        line = lineRepository.save(line);
        seedDefaultBreaks(line, List.of(1000, 2500, 10000));
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse removeLine(UUID quoteId, UUID lineId) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        List<QuoteLine> existing = lineRepository.findByQuoteIdOrderBySortOrderAsc(quoteId);
        if (existing.size() <= 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LAST_LINE_REQUIRED", "Cannot remove the last quote line.");
        }
        lineRepository.deleteById(lineId);
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse createFamilyGroup(UUID quoteId, QuoteDtos.CreateFamilyGroupRequest req) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        if (req.lineIds() == null || req.lineIds().size() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MIN_TWO_LINES", "A family mold requires at least 2 lines.");
        }
        List<FamilyMoldGroup> existingGroups = familyRepository.findByQuoteIdOrderByGroupCodeAsc(quoteId);
        char letter = (char) ('A' + existingGroups.size());

        FamilyMoldGroup group = new FamilyMoldGroup();
        group.setQuoteId(quoteId);
        group.setGroupCode("FG" + sequenceGenerator.nextVal("seq_fg_id"));
        group.setName(req.name() != null && !req.name().isBlank() ? req.name() : "Family Mold " + letter);
        group.setAllocationMode(req.allocationMode() != null ? req.allocationMode() : "EQUAL");
        group.setIncludeOnPrintedQuote(req.includeOnPrintedQuote() == null || req.includeOnPrintedQuote());

        BigDecimal sumMemberTooling = BigDecimal.ZERO;
        List<QuoteLine> members = lineRepository.findAllById(req.lineIds());
        for (QuoteLine m : members) {
            sumMemberTooling = sumMemberTooling.add(m.getCustomerToolPrice());
        }
        group.setSharedToolCost(req.sharedToolCost() != null && req.sharedToolCost().compareTo(BigDecimal.ZERO) > 0
                ? req.sharedToolCost()
                : sumMemberTooling);
        group = familyRepository.save(group);

        for (QuoteLine m : members) {
            m.setFamilyGroupId(group.getId());
            m.setToolingStrategy("Shared family mold");
            lineRepository.save(m);
        }
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse deleteFamilyGroup(UUID quoteId, UUID groupId) {
        Quote quote = requireUnlockedQuote(quoteId);
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        lineRepository.findByQuoteIdOrderBySortOrderAsc(quoteId).stream()
                .filter(l -> groupId.equals(l.getFamilyGroupId()))
                .forEach(l -> {
                    l.setFamilyGroupId(null);
                    l.setToolingStrategy("Standalone tool");
                    lineRepository.save(l);
                });
        familyRepository.deleteById(groupId);
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse finalizeQuote(UUID quoteId, boolean finalDfmAccepted, AuthenticatedUser user) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found."));
        Project project = projectService.getAuthorizedProject(quote.getProjectId());

        quote.setFinalized(true);
        quote.setLocked(true);
        quote.setUpdatedAt(Instant.now());
        quoteRepository.save(quote);

        project.setPurchasableStatus(finalDfmAccepted ? "Purchasable" : "Awaiting DFM Acceptance");
        project.setFlowStage(finalDfmAccepted ? "Purchasable Quote" : "Customer DFM Review");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        auditService.record("QUOTE", quote.getId(), "FINALIZE", user.userId(), user.email(),
                null, Map.of("revision", quote.getRevision(), "purchasableStatus", project.getPurchasableStatus()));
        return buildWorkspace(quote, project);
    }

    @Transactional
    public QuoteDtos.QuoteWorkspaceResponse unlockNextRevision(UUID quoteId, AuthenticatedUser user) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found."));
        Project project = projectService.getAuthorizedProject(quote.getProjectId());

        quote.setLocked(false);
        quote.setFinalized(false);
        quote.setRevision(quote.getRevision() + 1);
        quote.setPrintStatus("Not Issued");
        quote.setUpdatedAt(Instant.now());
        quoteRepository.save(quote);

        auditService.record("QUOTE", quote.getId(), "UNLOCK_REVISION", user.userId(), user.email(),
                null, Map.of("newRevision", quote.getRevision()));
        return buildWorkspace(quote, project);
    }

    @Transactional
    public ZonosPackage calculateZonos(UUID quoteId) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found."));
        Project project = projectService.getAuthorizedProject(quote.getProjectId());
        return recalculateZonosInternal(quote, project);
    }

    private ZonosPackage recalculateZonosInternal(Quote quote, Project project) {
        List<QuoteLine> lines = lineRepository.findByQuoteIdOrderBySortOrderAsc(quote.getId());
        List<Map<String, Object>> breakdown = new ArrayList<>();
        BigDecimal totalAdders = BigDecimal.ZERO;
        List<String> hsCodes = new ArrayList<>();

        for (QuoteLine line : lines) {
            hsCodes.add(line.getHsCode());
            if (!line.isZonosDdpEnabled()) {
                continue;
            }
            List<QuoteQtyBreak> breaks = breakRepository.findByQuoteLineIdOrderByBreakOrderAsc(line.getId());
            int firstQty = breaks.isEmpty() ? 1 : Math.max(1, breaks.get(0).getQty());
            BigDecimal firstUnitPrice = breaks.isEmpty() ? BigDecimal.ZERO : breaks.get(0).getUnitPrice();
            BigDecimal goodsValue = firstUnitPrice.multiply(BigDecimal.valueOf(firstQty));

            var rate = PricingCalculator.rateForHsCode(line.getHsCode());
            BigDecimal duty = goodsValue.multiply(BigDecimal.valueOf(rate.dutyRate())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal tariff = goodsValue.multiply(BigDecimal.valueOf(rate.tariffRate())).setScale(2, RoundingMode.HALF_UP);
            BigDecimal customs = goodsValue.multiply(BigDecimal.valueOf(rate.customsRate())).max(BigDecimal.valueOf(18)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal shipping = goodsValue.multiply(BigDecimal.valueOf(0.035)).max(BigDecimal.valueOf(35)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal other = goodsValue.multiply(BigDecimal.valueOf(0.008)).max(BigDecimal.valueOf(12)).setScale(2, RoundingMode.HALF_UP);

            BigDecimal lineTotal = duty.add(tariff).add(customs).add(shipping).add(other);
            BigDecimal unitAdder = lineTotal.divide(BigDecimal.valueOf(firstQty), 4, RoundingMode.HALF_UP);
            totalAdders = totalAdders.add(lineTotal);

            breakdown.add(Map.ofEntries(
                    Map.entry("lineId", line.getId().toString()),
                    Map.entry("partNumber", line.getPartNumber() != null ? line.getPartNumber() : ""),
                    Map.entry("hsCode", line.getHsCode() != null ? line.getHsCode() : ""),
                    Map.entry("goodsValue", goodsValue),
                    Map.entry("duty", duty),
                    Map.entry("tariff", tariff),
                    Map.entry("customs", customs),
                    Map.entry("shipping", shipping),
                    Map.entry("other", other),
                    Map.entry("lineTotal", lineTotal),
                    Map.entry("unitAdder", unitAdder)
            ));
        }

        ZonosPackage pkg = zonosRepository.findByQuoteId(quote.getId()).orElseGet(() -> {
            ZonosPackage z = new ZonosPackage();
            z.setQuoteId(quote.getId());
            return z;
        });
        pkg.setProvider("MOCK_ZONOS");
        pkg.setMode("Mock calculation only");
        pkg.setConfidence(PricingCalculator.zonosConfidence(project.getEndUseDescription(), hsCodes, project.getTargetProcess()));
        pkg.setTotalAdders(totalAdders);
        pkg.setLineBreakdown(breakdown);
        pkg.setCalculatedAt(Instant.now());
        pkg = zonosRepository.save(pkg);

        quote.setDutiesTaxesShipping(totalAdders);
        quoteRepository.save(quote);
        return pkg;
    }

    private Quote requireUnlockedQuote(UUID quoteId) {
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "QUOTE_NOT_FOUND", "Quote not found."));
        if (quote.isLocked()) {
            throw new ApiException(HttpStatus.LOCKED, "QUOTE_REVISION_LOCKED",
                    "Quote Rev " + quote.getRevision() + " is locked. Unlock to create Rev " + (quote.getRevision() + 1) + ".");
        }
        return quote;
    }

    public QuoteDtos.QuoteWorkspaceResponse buildWorkspace(Quote quote, Project project) {
        List<QuoteLine> lines = lineRepository.findByQuoteIdOrderBySortOrderAsc(quote.getId());
        List<FamilyMoldGroup> groups = familyRepository.findByQuoteIdOrderByGroupCodeAsc(quote.getId());
        ZonosPackage zonos = zonosRepository.findByQuoteId(quote.getId()).orElse(null);

        List<QuoteDtos.QuoteLineDto> lineDtos = lines.stream().map(l -> {
            List<QuoteDtos.QtyBreakDto> breaks = breakRepository.findByQuoteLineIdOrderByBreakOrderAsc(l.getId()).stream()
                    .map(b -> new QuoteDtos.QtyBreakDto(b.getId(), b.getBreakOrder(), b.getQty(),
                            b.getSupplierCogs(), b.getMarginPct(), b.getUnitPrice()))
                    .toList();
            return new QuoteDtos.QuoteLineDto(
                    l.getId(), l.getDesignRequirementId(), l.getFamilyGroupId(), l.getSortOrder(),
                    l.isIncludeOnPrintedQuote(), l.getDesignName(), l.getPartNumber(), l.getRevision(),
                    l.getFileName(), l.getProcess(), l.getMaterial(), l.getColour(), l.getFinish(),
                    l.getTexture(), l.getTolerance(), l.getHsCode(), l.getToolingStrategy(),
                    l.getCavitation(), l.getToolNumber(), l.getToolSteel(), l.getLeadTime(),
                    l.getToolingSupplierCogs(), l.getToolingMarginPct(), l.getCustomerToolPrice(),
                    l.getNreCost(), l.getAnnualVolume(), l.getMoq(), l.getBatchSize(),
                    l.isZonosDdpEnabled(), l.getLineNotes(), breaks
            );
        }).toList();

        // Rule 6.5: Printed entries & subtotal
        BigDecimal printedSubtotal = BigDecimal.ZERO;
        int entryCount = 0;
        Set<UUID> printedFamilyIds = new HashSet<>();

        for (FamilyMoldGroup fg : groups) {
            if (fg.isIncludeOnPrintedQuote()) {
                printedFamilyIds.add(fg.getId());
                entryCount++;
                printedSubtotal = printedSubtotal.add(fg.getSharedToolCost());
            }
        }

        boolean includeProdTotals = "Unit pricing + line totals".equalsIgnoreCase(quote.getPricingDisplayMode());
        for (var l : lineDtos) {
            boolean inPrintedFamily = l.familyGroupId() != null && printedFamilyIds.contains(l.familyGroupId());
            if (!inPrintedFamily && l.includeOnPrintedQuote()) {
                entryCount++;
                printedSubtotal = printedSubtotal.add(l.customerToolPrice());
            }
            if (includeProdTotals && l.includeOnPrintedQuote()) {
                for (var b : l.qtyBreaks()) {
                    if (b.qty() > 0 && b.unitPrice().compareTo(BigDecimal.ZERO) > 0) {
                        printedSubtotal = printedSubtotal.add(b.unitPrice().multiply(BigDecimal.valueOf(b.qty())));
                    }
                }
            }
        }

        BigDecimal landed = printedSubtotal.add(quote.getDutiesTaxesShipping());

        Account account = accountRepository.findById(project.getAccountId()).orElse(null);
        Contact contact = project.getPrimaryContactId() != null
                ? contactRepository.findById(project.getPrimaryContactId()).orElse(null)
                : null;

        return new QuoteDtos.QuoteWorkspaceResponse(
                quote, lineDtos, groups, zonos, printedSubtotal, landed, entryCount,
                account != null ? account.getCompanyName() : "",
                contact != null ? contact.getFullName() : "",
                contact != null ? contact.getEmail() : "",
                contact != null ? contact.getPhone() : "",
                project.getRfqOrigin(),
                project.getPurchasableStatus()
        );
    }
}
