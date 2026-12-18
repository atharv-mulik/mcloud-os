package com.mcloud.quote;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "zonos_packages")
public class ZonosPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quote_id", nullable = false, unique = true)
    private UUID quoteId;

    @Column(nullable = false, length = 40)
    private String provider = "MOCK_ZONOS";

    @Column(nullable = false, length = 32)
    private String mode = "MOCK";

    @Column(nullable = false, length = 20)
    private String confidence = "LOW";

    @Column(name = "total_adders", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAdders = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "line_breakdown", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> lineBreakdown = List.of();

    @Column(name = "calculated_at", nullable = false)
    private Instant calculatedAt = Instant.now();

    @Column(name = "pushed_to_pm_at")
    private Instant pushedToPmAt;

    public UUID getId() { return id; }
    public UUID getQuoteId() { return quoteId; }
    public void setQuoteId(UUID quoteId) { this.quoteId = quoteId; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }
    public BigDecimal getTotalAdders() { return totalAdders; }
    public void setTotalAdders(BigDecimal totalAdders) { this.totalAdders = totalAdders; }
    public List<Map<String, Object>> getLineBreakdown() { return lineBreakdown; }
    public void setLineBreakdown(List<Map<String, Object>> lineBreakdown) { this.lineBreakdown = lineBreakdown; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
    public Instant getPushedToPmAt() { return pushedToPmAt; }
    public void setPushedToPmAt(Instant pushedToPmAt) { this.pushedToPmAt = pushedToPmAt; }
}
