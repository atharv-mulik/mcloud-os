package com.mcloud.eligibility;

import java.util.List;

public class EligibilityDtos {

    public record EvaluateRequest(
            String sourcingPreference, // Domestic | No preference | Offshore
            boolean partWithin4x6x2,
            int sideActionsCount, // 0, 1, 2, 3+
            boolean complexSideActions,
            boolean insertsOrThreads,
            String goal,
            String priority,
            boolean highCosmetic,
            String environment,
            String compliance,
            String moldType,
            boolean hotRunner
    ) {}

    public record EligibilityCheckItem(String label, boolean met, String status) {}

    public record InstantEstimate(int lowUsd, int highUsd) {}

    public record EvaluateResponse(
            int riskScore,
            String status,      // Eligible for Instant Quote | Review Needed | Guided RFQ Required
            String route,       // INSTANT_QUOTE | DFM_LITE | GUIDED_RFQ
            String confidence,  // High | Medium | Reviewed
            List<EligibilityCheckItem> checks,
            InstantEstimate instantEstimate,
            String purchasableStatus
    ) {}
}
