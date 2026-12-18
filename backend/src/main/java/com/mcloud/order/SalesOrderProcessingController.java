package com.mcloud.order;

import com.mcloud.common.ApiException;
import com.mcloud.crm.CrmRecordRepository;
import com.mcloud.pm.*;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.quote.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sales/orders")
@PreAuthorize("hasAnyRole('SALES_ENGINEER', 'ADMIN')")
public class SalesOrderProcessingController {

    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final QuoteLineRepository quoteLineRepository;
    private final ZonosPackageRepository zonosRepository;
    private final ProjectRepository projectRepository;
    private final PmProjectRepository pmProjectRepository;
    private final PmReleaseLineRepository pmReleaseLineRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final RestClient aiClient;
    private final String aiSecret;

    public SalesOrderProcessingController(OrderRepository orderRepository,
                                        OrderLineRepository orderLineRepository,
                                        QuoteLineRepository quoteLineRepository,
                                        ZonosPackageRepository zonosRepository,
                                        ProjectRepository projectRepository,
                                        PmProjectRepository pmProjectRepository,
                                        PmReleaseLineRepository pmReleaseLineRepository,
                                        CrmRecordRepository crmRecordRepository,
                                        @Value("${mcloud.ai.service-url:http://localhost:8000}") String aiUrl,
                                        @Value("${mcloud.ai.shared-secret:dev-ai-shared-secret}") String aiSecret) {
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.quoteLineRepository = quoteLineRepository;
        this.zonosRepository = zonosRepository;
        this.projectRepository = projectRepository;
        this.pmProjectRepository = pmProjectRepository;
        this.pmReleaseLineRepository = pmReleaseLineRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.aiClient = RestClient.builder().baseUrl(aiUrl).build();
        this.aiSecret = aiSecret;
    }

    @PostMapping("/{orderId}/po-extract")
    @Transactional
    public Order extractPo(@PathVariable UUID orderId, @RequestBody Map<String, String> payload) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));
        String fileName = payload.getOrDefault("fileName", "customer_po.pdf");
        String hint = payload.getOrDefault("rawTextHint", "");

        Map<String, Object> extracted;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> res = aiClient.post()
                    .uri("/api/ai/po/extract")
                    .header("X-AI-Secret", aiSecret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("file_name", fileName, "s3_key", "po/" + orderId + "/" + fileName, "raw_text_hint", hint))
                    .retrieve()
                    .body(Map.class);
            extracted = res != null ? res : fallbackPo(fileName);
        } catch (Exception e) {
            extracted = fallbackPo(fileName);
        }
        order.setPoExtractedFields(extracted);
        return orderRepository.save(order);
    }

    @PostMapping("/{orderId}/accept-extracted")
    @Transactional
    public Order acceptExtractedFields(@PathVariable UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));
        Map<String, Object> f = order.getPoExtractedFields();
        if (f == null || f.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_EXTRACTED_FIELDS", "Run PO extraction first.");
        }
        if (f.get("po_number") != null) order.setPoNumber(String.valueOf(f.get("po_number")));
        if (f.get("invoice_email") != null) order.setInvoiceEmail(String.valueOf(f.get("invoice_email")));
        if (f.get("shipping_method") != null) order.setShippingMethod(String.valueOf(f.get("shipping_method")));
        if (f.get("carrier_account") != null) order.setShippingAccount(String.valueOf(f.get("carrier_account")));
        return orderRepository.save(order);
    }

    @PostMapping("/{orderId}/activate")
    @Transactional
    public PmProject activateOrder(@PathVariable UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));
        Project project = projectRepository.findById(order.getProjectId()).orElseThrow();

        order.setOrderStatus("Activated");
        order.setActivatedAt(Instant.now());
        orderRepository.save(order);

        project.setFlowStage("PM PUP Processing");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        ZonosPackage zonos = zonosRepository.findByQuoteId(order.getQuoteId()).orElse(null);
        if (zonos != null) {
            zonos.setPushedToPmAt(Instant.now());
            zonosRepository.save(zonos);
        }

        PmProject pm = pmProjectRepository.findByProjectId(project.getId()).orElseGet(() -> {
            PmProject p = new PmProject();
            p.setProjectId(project.getId());
            return p;
        });
        pm.setOrderId(order.getId());
        pm.setStartDate(LocalDate.now());
        pm.setShipDate(LocalDate.now().plusDays(28));
        pm.setShippingMethod(order.getShippingMethod() != null ? order.getShippingMethod() : "UPS Worldwide Express");
        pm.setShippingAccount(order.getShippingAccount());
        pm.setPricingPackageSnapshot(Map.of(
                "toolingTotal", order.getToolingTotal(),
                "productionTotal", order.getProductionTotal(),
                "grandTotal", order.getGrandTotal()
        ));
        if (zonos != null) {
            pm.setZonosPackageSnapshot(Map.of(
                    "provider", zonos.getProvider(),
                    "confidence", zonos.getConfidence(),
                    "totalAdders", zonos.getTotalAdders()
            ));
        }
        pm.setLastPushedAt(Instant.now());
        pm = pmProjectRepository.save(pm);

        if (pmReleaseLineRepository.findByPmProjectId(pm.getId()).isEmpty()) {
            List<OrderLine> orderLines = orderLineRepository.findByOrderId(order.getId());
            for (OrderLine ol : orderLines) {
                QuoteLine ql = quoteLineRepository.findById(ol.getQuoteLineId()).orElse(null);
                PmReleaseLine rl = new PmReleaseLine();
                rl.setPmProjectId(pm.getId());
                rl.setQuoteLineId(ol.getQuoteLineId());
                rl.setToolingCogs(ql != null ? ql.getToolingSupplierCogs() : ol.getToolingPrice());
                rl.setOrderedQty(ol.getOrderedQty());
                pmReleaseLineRepository.save(rl);
            }
        }

        crmRecordRepository.findByProjectId(project.getId()).ifPresent(crm -> {
            crm.setRoute("pm");
            crm.setStatus("In PM");
            crm.setStage("Order Received");
            crmRecordRepository.save(crm);
        });

        return pm;
    }

    private Map<String, Object> fallbackPo(String fileName) {
        return Map.of(
                "po_number", "PO-100245",
                "invoice_email", "ap@customer.com",
                "shipping_method", "UPS Worldwide Express",
                "carrier_account", "UPS-ACCT-8841",
                "mode", "mock",
                "fileName", fileName
        );
    }
}
