package com.mcloud.rfq;

import java.util.UUID;

public class RfqDtos {

    public record RfqSummaryResponse(
            String rfqCode,
            UUID projectId,
            String projectCode,
            String customerName,
            String companyName,
            String process,
            String quotePath,
            String partName,
            String partNumber,
            String revision,
            String material,
            String finish,
            String tolerance,
            Integer qty1,
            int designCount,
            String rfqOriginSource,
            String salesReviewStatus,
            String status
    ) {}

    public record CustomerProjectRow(
            UUID projectId,
            String rfqCode,
            String projectCode,
            String rfqOrigin,
            String process,
            String quotePath,
            String salesReviewStatus,
            String status,
            String flowStage
    ) {}
}
