package com.mcloud.cad;

import com.mcloud.audit.AuditService;
import com.mcloud.auth.AuthenticatedUser;
import com.mcloud.auth.SecurityUtils;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.project.Project;
import com.mcloud.project.ProjectRepository;
import com.mcloud.project.ProjectService;
import com.mcloud.requirements.DesignRequirement;
import com.mcloud.requirements.DesignRequirementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class CadService {

    private static final Set<String> CAD_EXTENSIONS = Set.of(".stp", ".step", ".igs", ".iges", ".sldprt", ".sldasm");

    private final CadFileRepository cadFileRepository;
    private final CadArchiveRepository cadArchiveRepository;
    private final DrawingRepository drawingRepository;
    private final DesignRequirementRepository requirementRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final SequenceGeneratorService sequenceGenerator;
    private final S3StorageService s3StorageService;
    private final AiServiceClient aiServiceClient;
    private final AuditService auditService;

    public CadService(CadFileRepository cadFileRepository,
                      CadArchiveRepository cadArchiveRepository,
                      DrawingRepository drawingRepository,
                      DesignRequirementRepository requirementRepository,
                      ProjectRepository projectRepository,
                      ProjectService projectService,
                      SequenceGeneratorService sequenceGenerator,
                      S3StorageService s3StorageService,
                      AiServiceClient aiServiceClient,
                      AuditService auditService) {
        this.cadFileRepository = cadFileRepository;
        this.cadArchiveRepository = cadArchiveRepository;
        this.drawingRepository = drawingRepository;
        this.requirementRepository = requirementRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.sequenceGenerator = sequenceGenerator;
        this.s3StorageService = s3StorageService;
        this.aiServiceClient = aiServiceClient;
        this.auditService = auditService;
    }

    public CadDtos.LibraryResponse getLibrary(UUID accountId) {
        SecurityUtils.requireAccountAccess(accountId);
        List<CadFile> cadFiles = cadFileRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        List<Drawing> drawings = drawingRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        List<CadArchive> archives = cadFiles.stream()
                .flatMap(c -> cadArchiveRepository.findByCadFileIdOrderByArchivedAtDesc(c.getId()).stream())
                .toList();
        return new CadDtos.LibraryResponse(cadFiles, drawings, archives);
    }

    public CadDtos.PresignResponse presignUpload(UUID accountId, CadDtos.PresignRequest req) {
        SecurityUtils.requireAccountAccess(accountId);
        String sanitized = req.fileName().replaceAll("[^a-zA-Z0-9._-]", "_");
        String s3Key = "accounts/" + accountId + "/" + UUID.randomUUID() + "_" + sanitized;
        String url = s3StorageService.presignUploadUrl(s3Key, req.contentType());
        return new CadDtos.PresignResponse(s3Key, url);
    }

    @Transactional
    public Map<String, Object> confirmUpload(UUID accountId, CadDtos.ConfirmUploadRequest req) {
        SecurityUtils.requireAccountAccess(accountId);
        String lower = req.fileName().toLowerCase();
        boolean isPdf = lower.endsWith(".pdf");
        boolean isCad = CAD_EXTENSIONS.stream().anyMatch(lower::endsWith);

        if (!isPdf && !isCad) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FILE",
                    "Accepted formats: .stp, .step, .igs, .iges, .sldprt, .sldasm, .pdf");
        }

        if (isCad) {
            var parsed = CadFilenameParser.parse(req.fileName());
            var aiRes = aiServiceClient.analyzeCad(req.fileName(), req.s3Key());

            CadFile cad = new CadFile();
            cad.setCadCode("CAD" + sequenceGenerator.nextVal("seq_cad_id"));
            cad.setAccountId(accountId);
            cad.setFileName(req.fileName());
            cad.setS3Key(req.s3Key());
            cad.setThumbnailS3Key(aiRes.thumbnail_s3_key());
            cad.setPartName(parsed.partName());
            cad.setPartNumber(parsed.partNumber());
            cad.setRevision(parsed.revision());
            cad.setDimsMm(aiRes.dims_mm());
            cad.setDimsIn(aiRes.dims_in());
            cad.setGeometryMetadata(Map.of("processorMode", aiRes.processor_mode()));
            cad.setProcessingStatus("COMPLETED");
            cad = cadFileRepository.save(cad);

            // Auto-match any unlinked drawings
            List<Drawing> drawings = drawingRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
            for (Drawing dwg : drawings) {
                if (dwg.getMatchedCadFileId() == null) {
                    DrawingMatcher.findMatch(dwg.getFileName(), List.of(cad))
                            .ifPresent(matched -> {
                                dwg.setMatchedCadFileId(matched.getId());
                                drawingRepository.save(dwg);
                            });
                }
            }

            return Map.of("type", "CAD", "item", cad);
        } else {
            var extracted = aiServiceClient.extractDrawing(req.fileName(), req.s3Key(), req.rawTextHint());
            List<CadFile> accountCads = cadFileRepository.findByAccountIdOrderByCreatedAtDesc(accountId);

            Drawing dwg = new Drawing();
            dwg.setDrawingCode("DWG" + sequenceGenerator.nextVal("seq_dwg_id"));
            dwg.setAccountId(accountId);
            dwg.setFileName(req.fileName());
            dwg.setS3Key(req.s3Key());
            dwg.setExtractedMaterial(extracted.material());
            dwg.setExtractedFinish(extracted.finish());
            dwg.setExtractedTolerance(extracted.tolerance());
            dwg.setExtractedInspection(extracted.inspection());
            dwg.setExtractionConfidence(extracted.confidence());
            dwg.setExtractionEvidence(extracted.evidence() != null ? extracted.evidence() : Map.of());
            dwg.setProcessingStatus("COMPLETED");
            DrawingMatcher.findMatch(req.fileName(), accountCads).ifPresent(c -> dwg.setMatchedCadFileId(c.getId()));
            Drawing saved = drawingRepository.save(dwg);
            return Map.of("type", "DRAWING", "item", saved);
        }
    }

    @Transactional
    public CadFile updateMetadata(UUID accountId, UUID cadId, CadDtos.UpdateCadMetadataRequest req) {
        SecurityUtils.requireAccountAccess(accountId);
        CadFile cad = cadFileRepository.findById(cadId)
                .filter(c -> c.getAccountId().equals(accountId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CAD_NOT_FOUND", "CAD file not found."));
        if (req.partName() != null) cad.setPartName(req.partName());
        if (req.partNumber() != null) cad.setPartNumber(req.partNumber());
        if (req.revision() != null) cad.setRevision(req.revision());
        return cadFileRepository.save(cad);
    }

    @Transactional
    public void deleteCadFiles(UUID accountId, List<UUID> cadIds) {
        SecurityUtils.requireAccountAccess(accountId);
        for (UUID id : cadIds) {
            cadFileRepository.findById(id)
                    .filter(c -> c.getAccountId().equals(accountId))
                    .ifPresent(c -> {
                        drawingRepository.findByMatchedCadFileId(c.getId()).forEach(d -> {
                            d.setMatchedCadFileId(null);
                            drawingRepository.save(d);
                        });
                        cadFileRepository.delete(c);
                    });
        }
    }

    @Transactional
    public CadFile replaceWithRevision(UUID accountId, UUID cadId, AuthenticatedUser user, CadDtos.ReplaceCadRequest req) {
        SecurityUtils.requireAccountAccess(accountId);
        CadFile cad = cadFileRepository.findById(cadId)
                .filter(c -> c.getAccountId().equals(accountId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CAD_NOT_FOUND", "CAD file not found."));

        String nextRev = (req.newRevision() != null && !req.newRevision().isBlank())
                ? req.newRevision()
                : CadFilenameParser.nextRevision(cad.getRevision());

        if (req.archivePriorRevision()) {
            CadArchive archive = new CadArchive();
            archive.setCadFileId(cad.getId());
            archive.setPriorFileName(cad.getFileName());
            archive.setPriorS3Key(cad.getS3Key());
            archive.setPriorPartName(cad.getPartName());
            archive.setPriorPartNumber(cad.getPartNumber());
            archive.setPriorRevision(cad.getRevision());
            archive.setArchiveReason(req.archiveReason() != null && !req.archiveReason().isBlank()
                    ? req.archiveReason()
                    : "Customer uploaded updated revision");
            archive.setReplacedByUserId(user.userId());
            archive.setSupersededByFile(req.newFileName());
            archive.setSupersededByRevision(nextRev);
            archive.setStatus("Superseded");
            cadArchiveRepository.save(archive);
        }

        if (!req.preserveDrawingAssociation()) {
            drawingRepository.findByMatchedCadFileId(cad.getId()).forEach(d -> {
                d.setMatchedCadFileId(null);
                drawingRepository.save(d);
            });
        }

        cad.setFileName(req.newFileName());
        if (req.newS3Key() != null && !req.newS3Key().isBlank()) {
            cad.setS3Key(req.newS3Key());
        }
        cad.setRevision(nextRev);
        cad = cadFileRepository.save(cad);

        auditService.record("CAD_FILE", cad.getId(), "REPLACE_REVISION", user.userId(), user.email(),
                null, Map.of("newFile", cad.getFileName(), "revision", nextRev));
        return cad;
    }

    @Transactional
    public CadFile restoreArchive(UUID accountId, UUID cadId, UUID archiveId, AuthenticatedUser user) {
        SecurityUtils.requireAccountAccess(accountId);
        CadFile cad = cadFileRepository.findById(cadId)
                .filter(c -> c.getAccountId().equals(accountId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CAD_NOT_FOUND", "CAD file not found."));
        CadArchive target = cadArchiveRepository.findById(archiveId)
                .filter(a -> a.getCadFileId().equals(cadId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ARCHIVE_NOT_FOUND", "Archive entry not found."));

        // Archive current revision before restoring
        CadArchive currentBackup = new CadArchive();
        currentBackup.setCadFileId(cad.getId());
        currentBackup.setPriorFileName(cad.getFileName());
        currentBackup.setPriorS3Key(cad.getS3Key());
        currentBackup.setPriorPartName(cad.getPartName());
        currentBackup.setPriorPartNumber(cad.getPartNumber());
        currentBackup.setPriorRevision(cad.getRevision());
        currentBackup.setArchiveReason("Archived before restoring " + target.getPriorRevision());
        currentBackup.setReplacedByUserId(user.userId());
        currentBackup.setSupersededByFile(target.getPriorFileName());
        currentBackup.setSupersededByRevision(target.getPriorRevision());
        cadArchiveRepository.save(currentBackup);

        cad.setFileName(target.getPriorFileName());
        cad.setS3Key(target.getPriorS3Key());
        cad.setPartName(target.getPriorPartName());
        cad.setPartNumber(target.getPriorPartNumber());
        cad.setRevision(target.getPriorRevision());
        return cadFileRepository.save(cad);
    }

    @Transactional
    public void deleteArchive(UUID accountId, UUID archiveId) {
        SecurityUtils.requireAccountAccess(accountId);
        cadArchiveRepository.findById(archiveId).ifPresent(a -> {
            cadFileRepository.findById(a.getCadFileId())
                    .filter(c -> c.getAccountId().equals(accountId))
                    .ifPresent(c -> cadArchiveRepository.delete(a));
        });
    }

    @Transactional
    public Drawing matchDrawing(UUID accountId, UUID drawingId, UUID cadFileId) {
        SecurityUtils.requireAccountAccess(accountId);
        Drawing dwg = drawingRepository.findById(drawingId)
                .filter(d -> d.getAccountId().equals(accountId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DRAWING_NOT_FOUND", "Drawing not found."));
        dwg.setMatchedCadFileId(cadFileId);
        return drawingRepository.save(dwg);
    }

    /**
     * FR-CAD-12 & FR-CAD-13: Confirm intake, build design requirements per CAD file, and return intake confirmation.
     */
    @Transactional
    public List<CadDtos.IntakeDesignSummary> confirmIntake(UUID projectId, CadDtos.ConfirmIntakeRequest req) {
        Project project = projectService.getAuthorizedProject(projectId);
        if (req.selectedCadIds() == null || req.selectedCadIds().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CAD_REQUIRED", "Select at least one CAD file to confirm intake.");
        }

        project.setUploadNotes(req.uploadNotes());
        project.setFlowStage("Requirements Intake");
        project.setUpdatedAt(Instant.now());
        projectRepository.save(project);

        requirementRepository.deleteByProjectId(projectId);

        List<Drawing> allDrawings = drawingRepository.findByAccountIdOrderByCreatedAtDesc(project.getAccountId());
        List<CadDtos.IntakeDesignSummary> summaries = new ArrayList<>();

        for (UUID cadId : req.selectedCadIds()) {
            CadFile cad = cadFileRepository.findById(cadId)
                    .filter(c -> c.getAccountId().equals(project.getAccountId()))
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CAD", "CAD file not in account."));

            Drawing matchedDwg = allDrawings.stream()
                    .filter(d -> cad.getId().equals(d.getMatchedCadFileId()))
                    .filter(d -> req.selectedDrawingIds() == null || req.selectedDrawingIds().isEmpty() || req.selectedDrawingIds().contains(d.getId()))
                    .findFirst()
                    .orElse(null);

            DesignRequirement dr = new DesignRequirement();
            dr.setProjectId(project.getId());
            dr.setCadFileId(cad.getId());
            dr.setPartName(cad.getPartName());
            dr.setPartNumber(cad.getPartNumber());
            dr.setRevision(cad.getRevision());

            Map<String, String> sourceMap = new HashMap<>();
            if (matchedDwg != null) {
                dr.setDrawingId(matchedDwg.getId());
                dr.setMaterial(matchedDwg.getExtractedMaterial());
                dr.setFinish(matchedDwg.getExtractedFinish());
                dr.setTolerance(matchedDwg.getExtractedTolerance());
                dr.setInspection(matchedDwg.getExtractedInspection());
                sourceMap.put("material", "AI_EXTRACTED");
                sourceMap.put("finish", "AI_EXTRACTED");
                sourceMap.put("tolerance", "AI_EXTRACTED");
                sourceMap.put("inspection", "AI_EXTRACTED");
                dr.setAiSummary("Extracted from " + matchedDwg.getFileName());
            } else {
                dr.setMaterial("ABS");
                dr.setFinish("SPI-B2");
                dr.setTolerance("Standard");
                dr.setInspection("Dimensional to Drawing");
                sourceMap.put("material", "CUSTOMER_ENTRY");
                sourceMap.put("finish", "CUSTOMER_ENTRY");
                sourceMap.put("tolerance", "CUSTOMER_ENTRY");
                sourceMap.put("inspection", "CUSTOMER_ENTRY");
            }
            dr.setSourceMap(sourceMap);
            dr = requirementRepository.save(dr);

            summaries.add(new CadDtos.IntakeDesignSummary(
                    dr.getId(),
                    cad.getId(),
                    cad.getCadCode(),
                    cad.getFileName(),
                    cad.getPartName(),
                    cad.getPartNumber(),
                    cad.getRevision(),
                    cad.getDimsMm(),
                    cad.getDimsIn(),
                    cad.getThumbnailS3Key() != null ? s3StorageService.presignDownloadUrl(cad.getThumbnailS3Key()) : null,
                    matchedDwg != null ? matchedDwg.getFileName() : null,
                    dr.getMaterial(),
                    dr.getFinish(),
                    dr.getTolerance(),
                    dr.getInspection(),
                    matchedDwg != null ? matchedDwg.getExtractionConfidence() : null,
                    matchedDwg != null ? matchedDwg.getExtractionEvidence() : Map.of()
            ));
        }

        return summaries;
    }
}
