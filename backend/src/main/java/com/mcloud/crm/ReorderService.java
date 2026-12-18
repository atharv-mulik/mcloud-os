package com.mcloud.crm;

import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.dfm.FinalDfm;
import com.mcloud.dfm.FinalDfmRepository;
import com.mcloud.order.Order;
import com.mcloud.order.OrderLine;
import com.mcloud.order.OrderLineRepository;
import com.mcloud.order.OrderRepository;
import com.mcloud.pm.PmProject;
import com.mcloud.pm.PmProjectRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.quote.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReorderService {

    private static final DateTimeFormatter YYMMDD = DateTimeFormatter.ofPattern("yyMMdd");

    private final ReorderCartRepository cartRepository;
    private final ReorderCartLineRepository cartLineRepository;
    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final QuoteRepository quoteRepository;
    private final QuoteLineRepository quoteLineRepository;
    private final QuoteQtyBreakRepository breakRepository;
    private final PmProjectRepository pmProjectRepository;
    private final ProjectRepository projectRepository;
    private final FinalDfmRepository finalDfmRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final SequenceGeneratorService sequenceGenerator;

    public ReorderService(ReorderCartRepository cartRepository,
                          ReorderCartLineRepository cartLineRepository,
                          OrderRepository orderRepository,
                          OrderLineRepository orderLineRepository,
                          QuoteRepository quoteRepository,
                          QuoteLineRepository quoteLineRepository,
                          QuoteQtyBreakRepository breakRepository,
                          PmProjectRepository pmProjectRepository,
                          ProjectRepository projectRepository,
                          FinalDfmRepository finalDfmRepository,
                          CrmRecordRepository crmRecordRepository,
                          SequenceGeneratorService sequenceGenerator) {
        this.cartRepository = cartRepository;
        this.cartLineRepository = cartLineRepository;
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.quoteRepository = quoteRepository;
        this.quoteLineRepository = quoteLineRepository;
        this.breakRepository = breakRepository;
        this.pmProjectRepository = pmProjectRepository;
        this.projectRepository = projectRepository;
        this.finalDfmRepository = finalDfmRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.sequenceGenerator = sequenceGenerator;
    }

    public record HistoricalLineDto(
            UUID orderLineId,
            UUID accountId,
            UUID projectId,
            String projectCode,
            String partNumber,
            String designName,
            String revision,
            String toolingId,
            String previousPo,
            String previousQuoteNumber,
            String supplierName,
            int lastQty,
            BigDecimal lastUnitPrice
    ) {}

    public record CartResponse(
            ReorderCart cart,
            List<ReorderCartLine> lines,
            BigDecimal includedSubtotal
    ) {}

    public List<HistoricalLineDto> searchHistoricalLines(String q) {
        String query = q != null ? q.trim().toLowerCase() : "";
        List<Order> orders = orderRepository.findAll();
        List<HistoricalLineDto> results = new ArrayList<>();

        for (Order order : orders) {
            Project project = projectRepository.findById(order.getProjectId()).orElse(null);
            Quote quote = quoteRepository.findById(order.getQuoteId()).orElse(null);
            PmProject pm = pmProjectRepository.findByProjectId(order.getProjectId()).orElse(null);
            List<OrderLine> lines = orderLineRepository.findByOrderId(order.getId());

            for (OrderLine ol : lines) {
                QuoteLine ql = quoteLineRepository.findById(ol.getQuoteLineId()).orElse(null);
                String partNo = ol.getPartNumber() != null ? ol.getPartNumber() : "";
                String designName = ql != null && ql.getDesignName() != null ? ql.getDesignName() : "";
                String po = order.getPoNumber() != null ? order.getPoNumber() : "";
                String qNum = quote != null ? quote.getQuoteNumber() : "";
                String supplier = pm != null ? pm.getCustomSupplierName() : "Hord";

                if (!query.isEmpty()
                        && !partNo.toLowerCase().contains(query)
                        && !designName.toLowerCase().contains(query)
                        && !po.toLowerCase().contains(query)
                        && !qNum.toLowerCase().contains(query)
                        && !supplier.toLowerCase().contains(query)) {
                    continue;
                }

                BigDecimal unitPrice = ol.getOrderedQty() > 0 && ol.getProductionPrice().compareTo(BigDecimal.ZERO) > 0
                        ? ol.getProductionPrice().divide(BigDecimal.valueOf(ol.getOrderedQty()), 2, RoundingMode.HALF_UP)
                        : BigDecimal.valueOf(1.50);

                results.add(new HistoricalLineDto(
                        ol.getId(),
                        project != null ? project.getAccountId() : null,
                        order.getProjectId(),
                        project != null ? project.getProjectCode() : "",
                        partNo,
                        designName,
                        ql != null ? ql.getRevision() : "Rev A",
                        ql != null && ql.getToolNumber() != null ? ql.getToolNumber() : "EXISTING-TOOL",
                        po,
                        qNum,
                        supplier,
                        ol.getOrderedQty(),
                        unitPrice
                ));
            }
        }
        return results;
    }

    public CartResponse getActiveCart(AuthenticatedUser user) {
        return cartRepository.findFirstByCreatedByUserIdAndStatusOrderByCreatedAtDesc(user.userId(), "ACTIVE")
                .map(this::toCartResponse)
                .orElse(null);
    }

    @Transactional
    public CartResponse addLineToCart(AuthenticatedUser user, HistoricalLineDto line) {
        ReorderCart cart = cartRepository.findFirstByCreatedByUserIdAndStatusOrderByCreatedAtDesc(user.userId(), "ACTIVE")
                .orElseGet(() -> {
                    ReorderCart c = new ReorderCart();
                    c.setCartCode("RC-" + LocalDate.now().format(YYMMDD) + "-" + (100 + new Random().nextInt(900)));
                    c.setAccountId(line.accountId());
                    c.setCreatedByUserId(user.userId());
                    c.setSourceLabel("CRM Reorder Cart");
                    return cartRepository.save(c);
                });

        // FR-RO-04: Enforce single-account cart
        if (line.accountId() != null && !cart.getAccountId().equals(line.accountId())) {
            throw new ApiException(HttpStatus.CONFLICT, "MIXED_ACCOUNT_CART",
                    "Reorder cart belongs to another customer account. Clear the cart first.");
        }

        List<ReorderCartLine> existing = cartLineRepository.findByReorderCartId(cart.getId());
        boolean duplicate = existing.stream()
                .anyMatch(e -> line.orderLineId() != null && line.orderLineId().equals(e.getSourceOrderLineId()));
        if (!duplicate) {
            ReorderCartLine cl = new ReorderCartLine();
            cl.setReorderCartId(cart.getId());
            cl.setSourceOrderLineId(line.orderLineId());
            cl.setPartNumber(line.partNumber());
            cl.setDesignName(line.designName());
            cl.setRevision(line.revision());
            cl.setToolingId(line.toolingId());
            cl.setPreviousPo(line.previousPo());
            cl.setPreviousQuoteNumber(line.previousQuoteNumber());
            cl.setSupplierName(line.supplierName());
            cl.setIncluded(true);
            cl.setQty(Math.max(1, line.lastQty()));
            cl.setUnitPrice(line.lastUnitPrice().compareTo(BigDecimal.ZERO) > 0 ? line.lastUnitPrice() : BigDecimal.ONE);
            cartLineRepository.save(cl);
        }
        return toCartResponse(cart);
    }

    @Transactional
    public CartResponse updateCartLine(UUID lineId, Boolean included, Integer qty, BigDecimal unitPrice,
                                       LocalDate requestedShipDate, String notes) {
        ReorderCartLine cl = cartLineRepository.findById(lineId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CART_LINE_NOT_FOUND", "Cart line not found."));
        if (included != null) cl.setIncluded(included);
        if (qty != null) {
            if (qty <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QTY", "Quantity must be positive.");
            cl.setQty(qty);
        }
        if (unitPrice != null) {
            if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRICE", "Unit price must be positive.");
            }
            cl.setUnitPrice(unitPrice);
        }
        if (requestedShipDate != null) cl.setRequestedShipDate(requestedShipDate);
        if (notes != null) cl.setNotes(notes);
        cartLineRepository.save(cl);

        ReorderCart cart = cartRepository.findById(cl.getReorderCartId()).orElseThrow();
        return toCartResponse(cart);
    }

    @Transactional
    public void clearCart(UUID cartId) {
        cartLineRepository.deleteByReorderCartId(cartId);
        cartRepository.findById(cartId).ifPresent(c -> {
            c.setStatus("CLEARED");
            cartRepository.save(c);
        });
    }

    /**
     * FR-RO-07 & FR-RO-08: Finalize Reorder into a Purchasable Sales-Driven Reorder project & quote (RQ-YYMMDD-###).
     */
    @Transactional
    public Map<String, Object> finalizeReorder(UUID cartId, AuthenticatedUser user) {
        ReorderCart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CART_NOT_FOUND", "Reorder cart not found."));
        List<ReorderCartLine> included = cartLineRepository.findByReorderCartId(cartId).stream()
                .filter(ReorderCartLine::isIncluded)
                .toList();
        if (included.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_INCLUDED_LINES", "Include at least one line to finalize reorder.");
        }

        Project project = new Project();
        project.setProjectCode(sequenceGenerator.nextProjectCode());
        project.setAccountId(cart.getAccountId());
        project.setRfqOrigin("SALES_DRIVEN_REORDER");
        project.setRfqOriginSource("CRM Reorder Cart from previous PO / historical PM PUP shipment");
        project.setTargetProcess("Injection Molding");
        project.setInferredToolingAsset("Mold");
        project.setQuotePath("GUIDED");
        project.setFlowStage("Purchasable Quote");
        project.setPurchasableStatus("Purchasable");
        project = projectRepository.save(project);

        // Existing tooling already DFM-approved
        FinalDfm dfm = new FinalDfm();
        dfm.setProjectId(project.getId());
        dfm.setSupplierName(included.get(0).getSupplierName());
        dfm.setFileName("Existing_Tool_Approved_DFM.pdf");
        dfm.setAccepted(true);
        finalDfmRepository.save(dfm);

        Quote quote = new Quote();
        quote.setQuoteNumber("RQ-" + LocalDate.now().format(YYMMDD) + "-" + (100 + new Random().nextInt(900)));
        quote.setProjectId(project.getId());
        quote.setFinalized(true);
        quote.setLocked(true);
        quote = quoteRepository.save(quote);

        int sort = 1;
        BigDecimal total = BigDecimal.ZERO;
        for (ReorderCartLine cl : included) {
            QuoteLine ql = new QuoteLine();
            ql.setQuoteId(quote.getId());
            ql.setSortOrder(sort++);
            ql.setDesignName(cl.getDesignName());
            ql.setPartNumber(cl.getPartNumber());
            ql.setRevision(cl.getRevision());
            ql.setToolingStrategy("Reorder from existing tooling");
            ql.setToolSteel("Existing tool");
            ql.setCustomerToolPrice(BigDecimal.ZERO);
            ql.setNreCost(BigDecimal.ZERO);
            ql.setLineNotes("Reorder copied from " + (cl.getPreviousPo() != null ? cl.getPreviousPo() : "previous PO")
                    + (cl.getRequestedShipDate() != null ? " | Requested Ship: " + cl.getRequestedShipDate() : ""));
            ql = quoteLineRepository.save(ql);

            QuoteQtyBreak qb = new QuoteQtyBreak();
            qb.setQuoteLineId(ql.getId());
            qb.setBreakOrder(1);
            qb.setQty(cl.getQty());
            qb.setUnitPrice(cl.getUnitPrice());
            breakRepository.save(qb);

            total = total.add(cl.getUnitPrice().multiply(BigDecimal.valueOf(cl.getQty())));
        }

        CrmRecord crm = new CrmRecord();
        crm.setQuoteId(sequenceGenerator.nextCrmQuoteId());
        crm.setProjectId(project.getId());
        crm.setAccountId(cart.getAccountId());
        crm.setRecordType("Opportunity");
        crm.setCustomerName("Reorder Customer");
        crm.setCompany("Existing Account");
        crm.setEmail(user.email());
        crm.setProcess("Injection Molding");
        crm.setStatus("Awaiting Customer");
        crm.setStage("Quoted");
        crm.setRoute("sales");
        crm.setRevenue(total);
        crm.setRfqOrigin("SALES_DRIVEN_REORDER");
        crm.setRfqOriginSource("CRM Reorder Cart");
        crmRecordRepository.save(crm);

        cart.setStatus("FINALIZED");
        cartRepository.save(cart);

        return Map.of(
                "projectId", project.getId(),
                "projectCode", project.getProjectCode(),
                "quoteNumber", quote.getQuoteNumber(),
                "subtotal", total
        );
    }

    private CartResponse toCartResponse(ReorderCart cart) {
        List<ReorderCartLine> lines = cartLineRepository.findByReorderCartId(cart.getId());
        BigDecimal subtotal = lines.stream()
                .filter(ReorderCartLine::isIncluded)
                .map(l -> l.getUnitPrice().multiply(BigDecimal.valueOf(l.getQty())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart, lines, subtotal);
    }
}
