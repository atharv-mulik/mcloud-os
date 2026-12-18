package com.mcloud.project;

import java.time.Instant;
import java.util.UUID;

public class ProjectDtos {

    public record CreateProjectRequest(
            UUID accountId, // optional for staff creating offline RFQ
            String targetProcess,
            String quotePath, // INSTANT, GUIDED, ENGINEERING
            String complexity,
            String endUseDescription
    ) {}

    public record UpdateBasicsRequest(
            String targetProcess,
            String quotePath,
            Boolean engineeringHelpRequested,
            String complexity,
            String endUseDescription
    ) {}

    public record ProjectSummary(
            UUID id,
            String projectCode,
            UUID accountId,
            String companyName,
            String contactName,
            String contactEmail,
            String contactPhone,
            String rfqOrigin,
            String rfqOriginSource,
            String targetProcess,
            String inferredToolingAsset,
            String quotePath,
            boolean engineeringHelpRequested,
            String complexity,
            String endUseDescription,
            String flowStage,
            String purchasableStatus,
            Instant createdAt
    ) {}
}
