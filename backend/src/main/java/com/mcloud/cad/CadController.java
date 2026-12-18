package com.mcloud.cad;

import com.mcloud.auth.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CadController {

    private final CadService cadService;

    public CadController(CadService cadService) {
        this.cadService = cadService;
    }

    @GetMapping("/accounts/{accountId}/cad/library")
    public CadDtos.LibraryResponse getLibrary(@PathVariable UUID accountId) {
        return cadService.getLibrary(accountId);
    }

    @PostMapping("/accounts/{accountId}/cad/presign")
    public CadDtos.PresignResponse presign(@PathVariable UUID accountId,
                                             @RequestBody CadDtos.PresignRequest req) {
        return cadService.presignUpload(accountId, req);
    }

    @PostMapping("/accounts/{accountId}/cad/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> confirmUpload(@PathVariable UUID accountId,
                                             @RequestBody CadDtos.ConfirmUploadRequest req) {
        return cadService.confirmUpload(accountId, req);
    }

    @PatchMapping("/accounts/{accountId}/cad/{cadId}")
    public CadFile updateMetadata(@PathVariable UUID accountId,
                                  @PathVariable UUID cadId,
                                  @RequestBody CadDtos.UpdateCadMetadataRequest req) {
        return cadService.updateMetadata(accountId, cadId, req);
    }

    @DeleteMapping("/accounts/{accountId}/cad")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCadFiles(@PathVariable UUID accountId,
                               @RequestBody CadDtos.DeleteCadRequest req) {
        cadService.deleteCadFiles(accountId, req.cadIds());
    }

    @PostMapping("/accounts/{accountId}/cad/{cadId}/replace")
    public CadFile replaceWithRevision(@PathVariable UUID accountId,
                                       @PathVariable UUID cadId,
                                       @RequestBody CadDtos.ReplaceCadRequest req) {
        return cadService.replaceWithRevision(accountId, cadId, SecurityUtils.currentUser(), req);
    }

    @PostMapping("/accounts/{accountId}/cad/{cadId}/restore/{archiveId}")
    public CadFile restoreArchive(@PathVariable UUID accountId,
                                  @PathVariable UUID cadId,
                                  @PathVariable UUID archiveId) {
        return cadService.restoreArchive(accountId, cadId, archiveId, SecurityUtils.currentUser());
    }

    @DeleteMapping("/accounts/{accountId}/cad/archives/{archiveId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArchive(@PathVariable UUID accountId, @PathVariable UUID archiveId) {
        cadService.deleteArchive(accountId, archiveId);
    }

    @PostMapping("/accounts/{accountId}/drawings/{drawingId}/match")
    public Drawing matchDrawing(@PathVariable UUID accountId,
                                @PathVariable UUID drawingId,
                                @RequestBody CadDtos.MatchDrawingRequest req) {
        return cadService.matchDrawing(accountId, drawingId, req.cadFileId());
    }

    @PostMapping("/projects/{projectId}/intake/confirm")
    public List<CadDtos.IntakeDesignSummary> confirmIntake(@PathVariable UUID projectId,
                                                           @RequestBody CadDtos.ConfirmIntakeRequest req) {
        return cadService.confirmIntake(projectId, req);
    }
}
