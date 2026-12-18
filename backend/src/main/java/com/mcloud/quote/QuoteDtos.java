package com.mcloud.quote;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class QuoteDtos {

    public record QtyBreakDto(
            UUID id,
            int breakOrder,
            int qty,
            BigDecimal supplierCogs,
            BigDecimal marginPct,
            BigDecimal unitPrice
    ) {}

    public record QuoteLineDto(
            UUID id,
            UUID designRequirementId,
            UUID familyGroupId,
            int sortOrder,
            boolean includeOnPrintedQuote,
            String designName,
            String partNumber,
            String revision,
            String fileName,
            String process,
            String material,
            String colour,
            String finish,
            String texture,
            String tolerance,
            String hsCode,
            String toolingStrategy,
            Integer cavitation,
            String toolNumber,
            String toolSteel,
            String leadTime,
            BigDecimal toolingSupplierCogs,
            BigDecimal toolingMarginPct,
            BigDecimal customerToolPrice,
            BigDecimal nreCost,
            Integer annualVolume,
            Integer moq,
            Integer batchSize,
            boolean zonosDdpEnabled,
            String lineNotes,
            List<QtyBreakDto> qtyBreaks
    ) {}

    public record QuoteWorkspaceResponse(
            Quote quote,
            List<QuoteLineDto> lines,
            List<FamilyMoldGroup> familyGroups,
            ZonosPackage zonosPackage,
            BigDecimal printedSubtotal,
            BigDecimal totalLandedCost,
            int printedEntryCount,
            String companyName,
            String customerName,
            String customerEmail,
            String customerPhone,
            String rfqOrigin,
            String purchasableStatus
    ) {}

    public record UpdateHeaderRequest(
            LocalDate quoteDate,
            LocalDate validTill,
            String incoterms,
            String paymentTerms,
            String pricingDisplayMode,
            String customerNotes,
            String internalNotes,
            String rfqOrigin
    ) {}

    public record UpdateLineRequest(
            Boolean includeOnPrintedQuote,
            String designName,
            String partNumber,
            String revision,
            String material,
            String colour,
            String finish,
            String texture,
            String tolerance,
            String hsCode,
            String toolingStrategy,
            Integer cavitation,
            String toolNumber,
            String toolSteel,
            String leadTime,
            BigDecimal toolingSupplierCogs,
            BigDecimal toolingMarginPct,
            BigDecimal customerToolPrice,
            BigDecimal nreCost,
            Integer annualVolume,
            Integer moq,
            Integer batchSize,
            Boolean zonosDdpEnabled,
            String lineNotes,
            List<QtyBreakDto> qtyBreaks
    ) {}

    public record CreateFamilyGroupRequest(
            String name,
            String allocationMode,
            BigDecimal sharedToolCost,
            Boolean includeOnPrintedQuote,
            List<UUID> lineIds
    ) {}
}
