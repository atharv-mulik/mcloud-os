package com.mcloud.quote;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Deterministic pricing, margin, family-mold allocation, and Zonos DDP calculation rules (Rules 6.3, 6.4, 6.5, 6.7).
 */
public final class PricingCalculator {

    private PricingCalculator() {}

    public static BigDecimal sellFromCogsAndMargin(BigDecimal cogs, BigDecimal marginPct) {
        if (cogs == null || cogs.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal clampedMargin = clampMargin(marginPct);
        if (clampedMargin.compareTo(BigDecimal.valueOf(100)) >= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal divisor = BigDecimal.ONE.subtract(
                clampedMargin.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
        );
        if (divisor.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cogs.divide(divisor, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal marginFromCogsAndSell(BigDecimal cogs, BigDecimal sell) {
        if (cogs == null || sell == null
                || cogs.compareTo(BigDecimal.ZERO) <= 0
                || sell.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        BigDecimal raw = sell.subtract(cogs)
                .divide(sell, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
        return clampMargin(raw).setScale(1, RoundingMode.HALF_UP);
    }

    public static BigDecimal clampMargin(BigDecimal margin) {
        if (margin == null) return BigDecimal.ZERO;
        if (margin.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (margin.compareTo(BigDecimal.valueOf(95)) > 0) return BigDecimal.valueOf(95);
        return margin;
    }

    public static BigDecimal nextBreakDefaultCogs(BigDecimal previousCogs) {
        if (previousCogs == null || previousCogs.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.valueOf(0.25);
        }
        BigDecimal next = previousCogs.multiply(BigDecimal.valueOf(0.88)).setScale(4, RoundingMode.HALF_UP);
        BigDecimal min = BigDecimal.valueOf(0.25);
        return next.compareTo(min) < 0 ? min : next;
    }

    public static BigDecimal allocateFamilyShare(BigDecimal sharedCost, String mode,
                                                 int memberCount, long memberWeight, long totalWeight) {
        if (sharedCost == null || sharedCost.compareTo(BigDecimal.ZERO) <= 0 || memberCount <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if ("EQUAL".equalsIgnoreCase(mode) || totalWeight <= 0) {
            return sharedCost.divide(BigDecimal.valueOf(memberCount), 2, RoundingMode.HALF_UP);
        }
        return sharedCost.multiply(BigDecimal.valueOf(memberWeight))
                .divide(BigDecimal.valueOf(totalWeight), 2, RoundingMode.HALF_UP);
    }

    public record ZonosRate(double dutyRate, double tariffRate, double customsRate) {}

    public static ZonosRate rateForHsCode(String hsCode) {
        String prefix = hsCode != null && hsCode.trim().length() >= 2 ? hsCode.trim().substring(0, 2) : "";
        return switch (prefix) {
            case "39" -> new ZonosRate(0.055, 0.075, 0.012);
            case "73", "76" -> new ZonosRate(0.038, 0.065, 0.014);
            case "84", "85" -> new ZonosRate(0.026, 0.045, 0.012);
            default -> new ZonosRate(0.045, 0.060, 0.015);
        };
    }

    public static String zonosConfidence(String endUseDescription, List<String> hsCodes, String process) {
        int len = endUseDescription != null ? endUseDescription.trim().length() : 0;
        boolean hasHs = hsCodes.stream().anyMatch(h -> h != null && !h.isBlank());
        boolean hasProcess = process != null && !process.isBlank();
        if (len > 90 && hasHs && hasProcess) return "High";
        if (len > 35 && hasHs) return "Moderate";
        return "Low";
    }
}
