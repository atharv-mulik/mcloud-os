package com.mcloud.cad;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CadDtos {

    public record PresignRequest(String fileName, String contentType) {}
    public record PresignResponse(String s3Key, String uploadUrl) {}

    public record ConfirmUploadRequest(
            String fileName,
            String s3Key,
            String rawTextHint
    ) {}

    public record UpdateCadMetadataRequest(
            String partName,
            String partNumber,
            String revision
    ) {}

    public record DeleteCadRequest(List<UUID> cadIds) {}

    public record ReplaceCadRequest(
            String newFileName,
            String newS3Key,
            String newRevision,
            String archiveReason,
            boolean preserveDrawingAssociation,
            boolean archivePriorRevision
    ) {}

    public record MatchDrawingRequest(UUID cadFileId) {}

    public record ConfirmIntakeRequest(
            List<UUID> selectedCadIds,
            List<UUID> selectedDrawingIds,
            String uploadNotes
    ) {}

    public record IntakeDesignSummary(
            UUID designId,
            UUID cadFileId,
            String cadCode,
            String cadFileName,
            String partName,
            String partNumber,
            String revision,
            String dimsMm,
            String dimsIn,
            String thumbnailUrl,
            String matchedDrawingFileName,
            String material,
            String finish,
            String tolerance,
            String inspection,
            BigDecimal extractionConfidence,
            Map<String, Object> extractionEvidence
    ) {}

    public record LibraryResponse(
            List<CadFile> cadFiles,
            List<Drawing> drawings,
            List<CadArchive> archives
    ) {}
}
