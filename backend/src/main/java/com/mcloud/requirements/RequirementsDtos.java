package com.mcloud.requirements;

import java.util.List;
import java.util.UUID;

public class RequirementsDtos {

    public record SharedDefaultsRequest(
            String material,
            String colour,
            String finish,
            String tolerance,
            String toolLife,
            Boolean familyMoldAllowed,
            String gatingRestrictions,
            String leadTime,
            Integer qty1,
            Integer qty2,
            Integer qty3,
            List<UUID> targetDesignIds
    ) {}

    public record UpdateDesignRequest(
            String partName,
            String partNumber,
            String revision,
            String material,
            String materialGrade,
            String colour,
            String pmsCode,
            String finish,
            String customFinish,
            String texture,
            String tolerance,
            String criticalDimensions,
            String inspection,
            String customInspection,
            String inspectionNotes,
            String toolLife,
            Boolean familyMoldAllowed,
            String gatingRestrictions,
            String leadTime,
            Integer qty1,
            Integer qty2,
            Integer qty3
    ) {}
}
