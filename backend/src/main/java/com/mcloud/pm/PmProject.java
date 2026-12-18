package com.mcloud.pm;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "pm_projects")
public class PmProject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_id", nullable = false, unique = true)
    private UUID projectId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "supplier_id")
    private UUID supplierId;

    @Column(name = "custom_supplier_name", length = 120)
    private String customSupplierName = "Hord";

    @Column(name = "ship_to_option", length = 100)
    private String shipToOption = "Customer Ship To on Order";

    @Column(name = "shipping_method", length = 100)
    private String shippingMethod = "UPS Worldwide Express";

    @Column(name = "shipping_account", length = 100)
    private String shippingAccount;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "ship_date")
    private LocalDate shipDate;

    @Column(name = "pm_notes", columnDefinition = "text")
    private String pmNotes;

    @Column(name = "shipment_status", length = 40)
    private String shipmentStatus = "Not shipped";

    @Column(length = 40)
    private String carrier = "UPS";

    @Column(name = "tracking_number", length = 120)
    private String trackingNumber;

    @Column(name = "delivery_terms", length = 40)
    private String deliveryTerms = "DDP";

    @Column(name = "quality_status", length = 40)
    private String qualityStatus = "Pending";

    @Column(name = "inspection_plan", columnDefinition = "text")
    private String inspectionPlan = "Dimensional to Drawing";

    @Column(name = "compliance_spec", columnDefinition = "text")
    private String complianceSpec;

    @Column(name = "tolerance_baseline", columnDefinition = "text")
    private String toleranceBaseline = "Standard";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "pricing_package_snapshot", columnDefinition = "jsonb")
    private Map<String, Object> pricingPackageSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "zonos_package_snapshot", columnDefinition = "jsonb")
    private Map<String, Object> zonosPackageSnapshot;

    @Column(name = "last_pushed_at")
    private Instant lastPushedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getSupplierId() { return supplierId; }
    public void setSupplierId(UUID supplierId) { this.supplierId = supplierId; }
    public String getCustomSupplierName() { return customSupplierName; }
    public void setCustomSupplierName(String customSupplierName) { this.customSupplierName = customSupplierName; }
    public String getShipToOption() { return shipToOption; }
    public void setShipToOption(String shipToOption) { this.shipToOption = shipToOption; }
    public String getShippingMethod() { return shippingMethod; }
    public void setShippingMethod(String shippingMethod) { this.shippingMethod = shippingMethod; }
    public String getShippingAccount() { return shippingAccount; }
    public void setShippingAccount(String shippingAccount) { this.shippingAccount = shippingAccount; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getShipDate() { return shipDate; }
    public void setShipDate(LocalDate shipDate) { this.shipDate = shipDate; }
    public String getPmNotes() { return pmNotes; }
    public void setPmNotes(String pmNotes) { this.pmNotes = pmNotes; }
    public String getShipmentStatus() { return shipmentStatus; }
    public void setShipmentStatus(String shipmentStatus) { this.shipmentStatus = shipmentStatus; }
    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }
    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public String getDeliveryTerms() { return deliveryTerms; }
    public void setDeliveryTerms(String deliveryTerms) { this.deliveryTerms = deliveryTerms; }
    public String getQualityStatus() { return qualityStatus; }
    public void setQualityStatus(String qualityStatus) { this.qualityStatus = qualityStatus; }
    public String getInspectionPlan() { return inspectionPlan; }
    public void setInspectionPlan(String inspectionPlan) { this.inspectionPlan = inspectionPlan; }
    public String getComplianceSpec() { return complianceSpec; }
    public void setComplianceSpec(String complianceSpec) { this.complianceSpec = complianceSpec; }
    public String getToleranceBaseline() { return toleranceBaseline; }
    public void setToleranceBaseline(String toleranceBaseline) { this.toleranceBaseline = toleranceBaseline; }
    public Map<String, Object> getPricingPackageSnapshot() { return pricingPackageSnapshot; }
    public void setPricingPackageSnapshot(Map<String, Object> pricingPackageSnapshot) { this.pricingPackageSnapshot = pricingPackageSnapshot; }
    public Map<String, Object> getZonosPackageSnapshot() { return zonosPackageSnapshot; }
    public void setZonosPackageSnapshot(Map<String, Object> zonosPackageSnapshot) { this.zonosPackageSnapshot = zonosPackageSnapshot; }
    public Instant getLastPushedAt() { return lastPushedAt; }
    public void setLastPushedAt(Instant lastPushedAt) { this.lastPushedAt = lastPushedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
