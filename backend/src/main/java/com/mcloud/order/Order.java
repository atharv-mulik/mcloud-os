package com.mcloud.order;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "receipt_number", nullable = false, unique = true, length = 32)
    private String receiptNumber;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(name = "quote_id", nullable = false)
    private UUID quoteId;

    @Column(name = "payment_method", nullable = false, length = 32)
    private String paymentMethod;

    @Column(name = "po_number", length = 100)
    private String poNumber;

    @Column(name = "po_file_s3_key", length = 512)
    private String poFileS3Key;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "po_extracted_fields", columnDefinition = "jsonb")
    private Map<String, Object> poExtractedFields;

    @Column(name = "payment_auth_token", length = 200)
    private String paymentAuthToken;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "bill_to_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> billToJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ship_to_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> shipToJson;

    @Column(name = "invoice_email", length = 200)
    private String invoiceEmail;

    @Column(name = "shipping_method", length = 100)
    private String shippingMethod;

    @Column(name = "shipping_account", length = 100)
    private String shippingAccount;

    @Column(name = "delivery_terms", length = 40)
    private String deliveryTerms = "DDP";

    @Column(name = "tooling_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal toolingTotal = BigDecimal.ZERO;

    @Column(name = "production_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal productionTotal = BigDecimal.ZERO;

    @Column(name = "grand_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal grandTotal = BigDecimal.ZERO;

    @Column(name = "order_status", nullable = false, length = 40)
    private String orderStatus = "Order Submitted";

    @Column(name = "submitted_by_user_id", nullable = false)
    private UUID submittedByUserId;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPoNumber() { return poNumber; }
    public void setPoNumber(String poNumber) { this.poNumber = poNumber; }
    public String getPoFileS3Key() { return poFileS3Key; }
    public void setPoFileS3Key(String poFileS3Key) { this.poFileS3Key = poFileS3Key; }
    public Map<String, Object> getPoExtractedFields() { return poExtractedFields; }
    public void setPoExtractedFields(Map<String, Object> poExtractedFields) { this.poExtractedFields = poExtractedFields; }
    public String getPaymentAuthToken() { return paymentAuthToken; }
    public void setPaymentAuthToken(String paymentAuthToken) { this.paymentAuthToken = paymentAuthToken; }
    public Map<String, Object> getBillToJson() { return billToJson; }
    public void setBillToJson(Map<String, Object> billToJson) { this.billToJson = billToJson; }
    public Map<String, Object> getShipToJson() { return shipToJson; }
    public void setShipToJson(Map<String, Object> shipToJson) { this.shipToJson = shipToJson; }
    public String getInvoiceEmail() { return invoiceEmail; }
    public void setInvoiceEmail(String invoiceEmail) { this.invoiceEmail = invoiceEmail; }
    public String getShippingMethod() { return shippingMethod; }
    public void setShippingMethod(String shippingMethod) { this.shippingMethod = shippingMethod; }
    public String getShippingAccount() { return shippingAccount; }
    public void setShippingAccount(String shippingAccount) { this.shippingAccount = shippingAccount; }
    public String getDeliveryTerms() { return deliveryTerms; }
    public void setDeliveryTerms(String deliveryTerms) { this.deliveryTerms = deliveryTerms; }
    public BigDecimal getToolingTotal() { return toolingTotal; }
    public void setToolingTotal(BigDecimal toolingTotal) { this.toolingTotal = toolingTotal; }
    public BigDecimal getProductionTotal() { return productionTotal; }
    public void setProductionTotal(BigDecimal productionTotal) { this.productionTotal = productionTotal; }
    public BigDecimal getGrandTotal() { return grandTotal; }
    public void setGrandTotal(BigDecimal grandTotal) { this.grandTotal = grandTotal; }
    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
    public UUID getSubmittedByUserId() { return submittedByUserId; }
    public void setSubmittedByUserId(UUID submittedByUserId) { this.submittedByUserId = submittedByUserId; }
    public Instant getActivatedAt() { return activatedAt; }
    public void setActivatedAt(Instant activatedAt) { this.activatedAt = activatedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
