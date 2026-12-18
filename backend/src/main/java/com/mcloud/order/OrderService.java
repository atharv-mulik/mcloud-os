package com.mcloud.order;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.auth.SecurityUtils;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.dfm.FinalDfm;
import com.mcloud.dfm.FinalDfmRepository;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.quote.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final AddressRepository addressRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final QuoteRepository quoteRepository;
    private final QuoteLineRepository quoteLineRepository;
    private final QuoteQtyBreakRepository breakRepository;
    private final FinalDfmRepository finalDfmRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final AuditService auditService;

    public OrderService(OrderRepository orderRepository,
                        OrderLineRepository orderLineRepository,
                        AddressRepository addressRepository,
                        ProjectRepository projectRepository,
                        ProjectService projectService,
                        QuoteRepository quoteRepository,
                        QuoteLineRepository quoteLineRepository,
                        QuoteQtyBreakRepository breakRepository,
                        FinalDfmRepository finalDfmRepository,
                        CrmRecordRepository crmRecordRepository,
                        SequenceGeneratorService sequenceGenerator,
                        AuditService auditService) {
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.addressRepository = addressRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.quoteRepository = quoteRepository;
        this.quoteLineRepository = quoteLineRepository;
        this.breakRepository = breakRepository;
        this.finalDfmRepository = finalDfmRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.auditService = auditService;
    }

    public record SubmitOrderRequest(
            List<UUID> selectedQuoteLineIds,
            String paymentMethod, // PURCHASE_ORDER | CREDIT_CARD
            String poNumber,
            String poFileS3Key,
            String paymentAuthToken,
            Map<String, Object> billTo,
            Map<String, Object> shipTo,
            String invoiceEmail,
            String shippingMethod,
            String shippingAccount,
            String deliveryTerms,
            boolean termsAccepted
    ) {}

    public record OrderReceiptResponse(
            Order order,
            List<OrderLine> lines,
            int quoteRevision,
            boolean quoteLocked,
            String finalDfmStatus,
            String submittedByEmail
    ) {}

    @Transactional
    public OrderReceiptResponse submitOrder(UUID projectId, SubmitOrderRequest req, AuthenticatedUser user) {
        Project project = projectService.getAuthorizedProject(projectId);
        Quote quote = quoteRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "QUOTE_MISSING", "Quote not found for project."));

        FinalDfm dfm = finalDfmRepository.findByProjectId(projectId).orElse(null);
        if (dfm == null || !dfm.isAccepted()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DFM_NOT_ACCEPTED", "Final DFM must be accepted before submitting an order.");
        }
        if (!"Purchasable".equalsIgnoreCase(project.getPurchasableStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "QUOTE_NOT_PURCHASABLE", "Quote must be finalized and Purchasable before ordering.");
        }
        if (!req.termsAccepted()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TERMS_REQUIRED", "You must accept the Terms & Conditions.");
        }
        if ("PURCHASE_ORDER".equalsIgnoreCase(req.paymentMethod())
                && (req.poNumber() == null || req.poNumber().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PO_REQUIRED", "PO reference number is required.");
        }
        if ("CREDIT_CARD".equalsIgnoreCase(req.paymentMethod())
                && (req.paymentAuthToken() == null || req.paymentAuthToken().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CARD_AUTH_REQUIRED", "Payment authorization token is required.");
        }
        if (req.selectedQuoteLineIds() == null || req.selectedQuoteLineIds().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LINES_REQUIRED", "Select at least one quote line to order.");
        }

        List<QuoteLine> selectedLines = quoteLineRepository.findAllById(req.selectedQuoteLineIds());
        BigDecimal toolingTotal = BigDecimal.ZERO;
        BigDecimal productionTotal = BigDecimal.ZERO;

        Order order = new Order();
        order.setReceiptNumber(sequenceGenerator.nextOrderReceipt());
        order.setProjectId(projectId);
        order.setQuoteId(quote.getId());
        order.setPaymentMethod(req.paymentMethod());
        order.setPoNumber(req.poNumber());
        order.setPoFileS3Key(req.poFileS3Key());
        order.setPaymentAuthToken(req.paymentAuthToken());
        order.setBillToJson(req.billTo() != null ? req.billTo() : Map.of());
        order.setShipToJson(req.shipTo() != null ? req.shipTo() : Map.of());
        order.setInvoiceEmail(req.invoiceEmail());
        order.setShippingMethod(req.shippingMethod());
        order.setShippingAccount(req.shippingAccount());
        order.setDeliveryTerms(req.deliveryTerms() != null ? req.deliveryTerms() : "DDP");
        order.setOrderStatus("Order Submitted");
        order.setSubmittedByUserId(user.userId());
        order = orderRepository.save(order);

        List<OrderLine> savedLines = new ArrayList<>();
        for (QuoteLine ql : selectedLines) {
            List<QuoteQtyBreak> breaks = breakRepository.findByQuoteLineIdOrderByBreakOrderAsc(ql.getId());
            int orderedQty = breaks.isEmpty() ? 1 : breaks.get(0).getQty();
            BigDecimal prodPrice = breaks.isEmpty()
                    ? BigDecimal.ZERO
                    : breaks.get(0).getUnitPrice().multiply(BigDecimal.valueOf(orderedQty));

            toolingTotal = toolingTotal.add(ql.getCustomerToolPrice());
            productionTotal = productionTotal.add(prodPrice);

            OrderLine ol = new OrderLine();
            ol.setOrderId(order.getId());
            ol.setQuoteLineId(ql.getId());
            ol.setPartNumber(ql.getPartNumber());
            ol.setToolingPrice(ql.getCustomerToolPrice());
            ol.setProductionPrice(prodPrice);
            ol.setOrderedQty(orderedQty);
            savedLines.add(orderLineRepository.save(ol));
        }

        order.setToolingTotal(toolingTotal);
        order.setProductionTotal(productionTotal);
        order.setGrandTotal(toolingTotal.add(productionTotal).add(quote.getDutiesTaxesShipping()));
        order = orderRepository.save(order);

        quote.setLocked(true);
        quoteRepository.save(quote);

        project.setFlowStage("Order Submitted");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        String finalPo = req.poNumber();
        BigDecimal finalGrand = order.getGrandTotal();
        crmRecordRepository.findByProjectId(projectId).ifPresent(crm -> {
            crm.setStatus("Purchased");
            crm.setStage("Won");
            crm.setPoNumber(finalPo);
            crm.setRevenue(finalGrand);
            crmRecordRepository.save(crm);
        });

        auditService.record("ORDER", order.getId(), "SUBMIT_ORDER", user.userId(), user.email(),
                null, Map.of("receiptNumber", order.getReceiptNumber(), "grandTotal", order.getGrandTotal()));

        return new OrderReceiptResponse(order, savedLines, quote.getRevision(), quote.isLocked(), "Accepted", user.email());
    }

    public OrderReceiptResponse getReceipt(UUID projectId) {
        projectService.getAuthorizedProject(projectId);
        Order order = orderRepository.findByProjectId(projectId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "No order found for project."));
        Quote quote = quoteRepository.findById(order.getQuoteId()).orElseThrow();
        List<OrderLine> lines = orderLineRepository.findByOrderId(order.getId());
        return new OrderReceiptResponse(order, lines, quote.getRevision(), quote.isLocked(), "Accepted", "");
    }

    public List<Address> listAddresses(UUID accountId) {
        SecurityUtils.requireAccountAccess(accountId);
        return addressRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    @Transactional
    public Address addAddress(UUID accountId, Address address) {
        SecurityUtils.requireAccountAccess(accountId);
        address.setAccountId(accountId);
        return addressRepository.save(address);
    }
}
