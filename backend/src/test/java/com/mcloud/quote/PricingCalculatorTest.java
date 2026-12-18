package com.mcloud.quote;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PricingCalculatorTest {

    @Test
    void sellAndMarginRoundTripMatchesRule63() {
        BigDecimal cogs = BigDecimal.valueOf(7000);
        BigDecimal margin = BigDecimal.valueOf(30);
        BigDecimal sell = PricingCalculator.sellFromCogsAndMargin(cogs, margin);
        assertEquals(new BigDecimal("10000.00"), sell);

        BigDecimal backMargin = PricingCalculator.marginFromCogsAndSell(cogs, sell);
        assertEquals(new BigDecimal("30.0"), backMargin);
    }

    @Test
    void familyAllocationFallsBackToEqualWhenTotalWeightZero() {
        BigDecimal share = PricingCalculator.allocateFamilyShare(
                new BigDecimal("12000.00"), "ANNUAL_VOLUME", 3, 0, 0
        );
        assertEquals(new BigDecimal("4000.00"), share);

        BigDecimal weighted = PricingCalculator.allocateFamilyShare(
                new BigDecimal("10000.00"), "ANNUAL_VOLUME", 2, 3000, 10000
        );
        assertEquals(new BigDecimal("3000.00"), weighted);
    }

    @Test
    void zonosRatesAndConfidenceMatchRule67() {
        var r39 = PricingCalculator.rateForHsCode("3926.90");
        assertEquals(0.055, r39.dutyRate());
        assertEquals(0.075, r39.tariffRate());

        String highConf = PricingCalculator.zonosConfidence(
                "Medical handheld enclosure used in hospital diagnostics with continuous daily sterilization and impact protection.",
                List.of("3926.90"),
                "Injection Molding"
        );
        assertEquals("High", highConf);
    }
}
