import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useAuthStore } from '../stores/authStore';
import { useProjectStore } from '../stores/projectStore';
import { apiFetch, ApiError } from '../lib/api';
import { UploadCloud, Trash2, RefreshCw, History, FileBox, FileText } from 'lucide-react';

interface CadFile {
  id: string;
  cadCode: string;
  fileName: string;
  partName: string;
  partNumber: string;
  revision: string;
  dimsMm: string;
  dimsIn: string;
}

interface Drawing {
  id: string;
  drawingCode: string;
  fileName: string;
  matchedCadFileId: string | null;
  extractedMaterial: string | null;
  extractedFinish: string | null;
  extractedTolerance: string | null;
  extractedInspection: string | null;
  extractionConfidence: number | null;
}

interface CadArchive {
  id: string;
  cadFileId: string;
  priorFileName: string;
  priorRevision: string;
  archiveReason: string;
  supersededByFile: string;
  supersededByRevision: string;
  archivedAt: string;
}

export const CadUploadPage: React.FC = () => {
  const { user } = useAuthStore();
  const { activeProject } = useProjectStore();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const accountId = activeProject?.accountId || user?.accountId;
  const [selectedCadIds, setSelectedCadIds] = useState<string[]>([]);
  const [selectedDwgIds, setSelectedDwgIds] = useState<string[]>([]);
  const [uploadNotes, setUploadNotes] = useState('');
  const [rawTextHint, setRawTextHint] = useState('');
  const [uploading, setUploading] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [replaceModalCad, setReplaceModalCad] = useState<CadFile | null>(null);
  const [newRevFileName, setNewRevFileName] = useState('');
  const [newRevCode, setNewRevCode] = useState('');
  const [archiveReason, setArchiveReason] = useState('Customer uploaded updated revision');
  const [historyCad, setHistoryCad] = useState<CadFile | null>(null);

  const { data: library } = useQuery({
    queryKey: ['cad-library', accountId],
    enabled: !!accountId,
    queryFn: () =>
      apiFetch<{ cadFiles: CadFile[]; drawings: Drawing[]; archives: CadArchive[] }>(
        `/api/v1/accounts/${accountId}/cad/library`
      ),
  });

  const handleFiles = async (files: FileList | null) => {
    if (!files || !accountId) return;
    setUploading(true);
    setError(null);
    try {
      for (const file of Array.from(files)) {
        const presign = await apiFetch<{ s3Key: string; uploadUrl: string }>(
          `/api/v1/accounts/${accountId}/cad/presign`,
          {
            method: 'POST',
            body: JSON.stringify({ fileName: file.name, contentType: file.type || 'application/octet-stream' }),
          }
        );
        // Best-effort direct S3 PUT (falls back cleanly if MinIO is offline in dev)
        try {
          await fetch(presign.uploadUrl, { method: 'PUT', body: file });
        } catch {
          // S3 offline in local dev
        }
        const confirmed = await apiFetch<{ type: string; item: { id: string } }>(
          `/api/v1/accounts/${accountId}/cad/confirm`,
          {
            method: 'POST',
            body: JSON.stringify({
              fileName: file.name,
              s3Key: presign.s3Key,
              rawTextHint,
            }),
          }
        );
        if (confirmed.type === 'CAD') {
          setSelectedCadIds((prev) => [...new Set([...prev, confirmed.item.id])]);
        } else {
          setSelectedDwgIds((prev) => [...new Set([...prev, confirmed.item.id])]);
        }
      }
      await queryClient.invalidateQueries({ queryKey: ['cad-library', accountId] });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'File upload failed.');
    } finally {
      setUploading(false);
    }
  };

  const handleDeleteSelected = async () => {
    if (!accountId || selectedCadIds.length === 0) return;
    await apiFetch(`/api/v1/accounts/${accountId}/cad`, {
      method: 'DELETE',
      body: JSON.stringify({ cadIds: selectedCadIds }),
    });
    setSelectedCadIds([]);
    await queryClient.invalidateQueries({ queryKey: ['cad-library', accountId] });
  };

  const handleReplaceSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!accountId || !replaceModalCad) return;
    await apiFetch(`/api/v1/accounts/${accountId}/cad/${replaceModalCad.id}/replace`, {
      method: 'POST',
      body: JSON.stringify({
        newFileName: newRevFileName,
        newRevision: newRevCode,
        archiveReason,
        preserveDrawingAssociation: true,
        archivePriorRevision: true,
      }),
    });
    setReplaceModalCad(null);
    await queryClient.invalidateQueries({ queryKey: ['cad-library', accountId] });
  };

  const handleConfirmIntake = async () => {
    if (!activeProject || selectedCadIds.length === 0) return;
    setConfirming(true);
    setError(null);
    try {
      const summaries = await apiFetch<unknown[]>(`/api/v1/projects/${activeProject.id}/intake/confirm`, {
        method: 'POST',
        body: JSON.stringify({
          selectedCadIds,
          selectedDrawingIds: selectedDwgIds,
          uploadNotes,
        }),
      });
      sessionStorage.setItem('mcloud_last_intake', JSON.stringify(summaries));
      navigate('/customer/cad-confirm');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to confirm intake.');
    } finally {
      setConfirming(false);
    }
  };

  const cadFiles = library?.cadFiles || [];
  const drawings = library?.drawings || [];
  const archives = library?.archives || [];

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="CAD Upload"
      rfqOrigin={activeProject?.rfqOrigin || 'CUSTOMER_DRIVEN'}
      statusLabel="CAD & Drawing Intake"
    >
      {error && (
        <div className="mb-4 rounded-lg bg-red-50 border border-red-200 text-red-700 px-4 py-3 text-sm">
          {error}
        </div>
      )}

      {/* Counters (FR-CAD-05) */}
      <div className="grid grid-cols-3 gap-4 mb-5">
        <div className="bg-white border border-slate-200 rounded-xl p-4">
          <div className="text-xs text-slate-500">CAD Selected</div>
          <div className="text-2xl font-bold text-slate-900">{selectedCadIds.length}</div>
        </div>
        <div className="bg-white border border-slate-200 rounded-xl p-4">
          <div className="text-xs text-slate-500">Drawings Selected</div>
          <div className="text-2xl font-bold text-slate-900">{selectedDwgIds.length}</div>
        </div>
        <div className="bg-white border border-slate-200 rounded-xl p-4">
          <div className="text-xs text-slate-500">AI Metadata Cards</div>
          <div className="text-2xl font-bold text-blue-600">{selectedCadIds.length}</div>
        </div>
      </div>

      {/* Dropzone (FR-CAD-01) */}
      <div className="bg-white border-2 border-dashed border-slate-300 rounded-xl p-6 text-center mb-6">
        <UploadCloud className="h-8 w-8 text-blue-600 mx-auto" />
        <p className="mt-2 text-sm font-semibold text-slate-800">
          Drop 3D CAD (.stp, .step, .igs, .iges, .sldprt, .sldasm) or 2D Drawings (.pdf)
        </p>
        <input
          type="text"
          value={rawTextHint}
          onChange={(e) => setRawTextHint(e.target.value)}
          placeholder="Optional drawing spec note hint (e.g., Material: PC/ABS | Finish: SPI-A2 | Tolerance: Tight)"
          className="mt-3 w-full max-w-xl mx-auto block rounded-md border border-slate-200 px-3 py-1.5 text-xs"
        />
        <label className="mt-3 inline-block cursor-pointer px-4 py-2 rounded-md bg-blue-600 hover:bg-blue-700 text-white text-xs font-medium">
          {uploading ? 'Uploading & Analyzing...' : 'Select Files to Upload'}
          <input
            type="file"
            multiple
            accept=".stp,.step,.igs,.iges,.sldprt,.sldasm,.pdf"
            className="hidden"
            onChange={(e) => handleFiles(e.target.files)}
          />
        </label>
      </div>

      {/* Master CAD Library */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 mb-6">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
          <h2 className="font-bold text-slate-900 text-sm flex items-center gap-2">
            <FileBox className="h-4 w-4 text-blue-600" /> Master CAD Library ({cadFiles.length})
          </h2>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={selectedCadIds.length !== 1}
              onClick={() => {
                const cad = cadFiles.find((c) => c.id === selectedCadIds[0]);
                if (cad) {
                  setReplaceModalCad(cad);
                  setNewRevFileName(cad.fileName);
                  setNewRevCode('');
                }
              }}
              className="inline-flex items-center gap-1 px-3 py-1.5 rounded border border-slate-300 text-xs disabled:opacity-40"
            >
              <RefreshCw className="h-3.5 w-3.5" /> Replace Revision
            </button>
            <button
              type="button"
              disabled={selectedCadIds.length === 0}
              onClick={handleDeleteSelected}
              className="inline-flex items-center gap-1 px-3 py-1.5 rounded border border-red-200 text-red-700 text-xs disabled:opacity-40"
            >
              <Trash2 className="h-3.5 w-3.5" /> Delete
            </button>
          </div>
        </div>

        <div className="space-y-2">
          {cadFiles.map((cad) => {
            const checked = selectedCadIds.includes(cad.id);
            const matchedDwg = drawings.find((d) => d.matchedCadFileId === cad.id);
            return (
              <div key={cad.id} className="border border-slate-200 rounded-lg p-3 flex flex-wrap items-center justify-between gap-3 text-xs">
                <label className="flex items-center gap-3 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={checked}
                    onChange={() =>
                      setSelectedCadIds((prev) =>
                        prev.includes(cad.id) ? prev.filter((id) => id !== cad.id) : [...prev, cad.id]
                      )
                    }
                  />
                  <div>
                    <div className="font-semibold text-slate-900">
                      {cad.cadCode} · {cad.fileName} ({cad.revision})
                    </div>
                    <div className="text-slate-500">
                      {cad.partName} · {cad.partNumber} · {cad.dimsMm} ({cad.dimsIn})
                    </div>
                    <div className="text-blue-600">
                      {matchedDwg ? `Matched Drawing: ${matchedDwg.fileName}` : 'No PDF attached'}
                    </div>
                  </div>
                </label>
                <button
                  type="button"
                  onClick={() => setHistoryCad(cad)}
                  className="inline-flex items-center gap-1 text-slate-600 hover:text-slate-900"
                >
                  <History className="h-3.5 w-3.5" /> History
                </button>
              </div>
            );
          })}
          {cadFiles.length === 0 && <p className="text-xs text-slate-500">No CAD files uploaded yet.</p>}
        </div>
      </div>

      {/* Master Drawing Library */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 mb-6">
        <h2 className="font-bold text-slate-900 text-sm flex items-center gap-2 mb-3">
          <FileText className="h-4 w-4 text-emerald-600" /> Master Drawing Library ({drawings.length})
        </h2>
        <div className="space-y-2">
          {drawings.map((dwg) => (
            <label key={dwg.id} className="border border-slate-200 rounded-lg p-3 flex items-center gap-3 text-xs cursor-pointer">
              <input
                type="checkbox"
                checked={selectedDwgIds.includes(dwg.id)}
                onChange={() =>
                  setSelectedDwgIds((prev) =>
                    prev.includes(dwg.id) ? prev.filter((id) => id !== dwg.id) : [...prev, dwg.id]
                  )
                }
              />
              <div>
                <div className="font-semibold text-slate-900">{dwg.drawingCode} · {dwg.fileName}</div>
                <div className="text-slate-600">
                  AI Extracted: {dwg.extractedMaterial || '—'} | {dwg.extractedFinish || '—'} | {dwg.extractedTolerance || '—'} | {dwg.extractedInspection || '—'}
                  {dwg.extractionConfidence != null && ` (Confidence: ${Math.round(dwg.extractionConfidence * 100)}%)`}
                </div>
              </div>
            </label>
          ))}
        </div>
      </div>

      {/* Upload Notes + Confirm Intake */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 flex flex-col sm:flex-row items-stretch sm:items-end justify-between gap-4">
        <div className="flex-1">
          <label className="block text-xs font-medium text-slate-700">Upload Notes</label>
          <input
            value={uploadNotes}
            onChange={(e) => setUploadNotes(e.target.value)}
            placeholder="Special intake notes for Solutions Engineering..."
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-xs"
          />
        </div>
        <button
          type="button"
          disabled={selectedCadIds.length === 0 || confirming || !activeProject}
          onClick={handleConfirmIntake}
          className="px-6 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-700 disabled:opacity-50 text-white text-sm font-semibold"
        >
          {confirming ? 'Confirming Intake...' : 'Confirm Intake →'}
        </button>
      </div>

      {/* Replace Modal */}
      {replaceModalCad && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <form onSubmit={handleReplaceSubmit} className="bg-white rounded-xl max-w-md w-full p-5 space-y-3">
            <h3 className="font-bold text-slate-900">Replace {replaceModalCad.fileName}</h3>
            <input
              required
              value={newRevFileName}
              onChange={(e) => setNewRevFileName(e.target.value)}
              placeholder="New File Name"
              className="w-full rounded border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              value={newRevCode}
              onChange={(e) => setNewRevCode(e.target.value)}
              placeholder="New Revision (leave blank for auto next letter)"
              className="w-full rounded border border-slate-300 px-3 py-2 text-xs"
            />
            <input
              value={archiveReason}
              onChange={(e) => setArchiveReason(e.target.value)}
              placeholder="Archive Reason"
              className="w-full rounded border border-slate-300 px-3 py-2 text-xs"
            />
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setReplaceModalCad(null)} className="px-3 py-1.5 text-xs border rounded">Cancel</button>
              <button type="submit" className="px-4 py-1.5 text-xs bg-blue-600 text-white rounded">Archive &amp; Replace</button>
            </div>
          </form>
        </div>
      )}

      {/* Revision History Modal */}
      {historyCad && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-xl max-w-lg w-full p-5 space-y-3">
            <h3 className="font-bold text-slate-900">Revision History — {historyCad.fileName}</h3>
            <div className="space-y-2 max-h-60 overflow-y-auto text-xs">
              {archives
                .filter((a) => a.cadFileId === historyCad.id)
                .map((a) => (
                  <div key={a.id} className="border rounded p-2.5 flex items-center justify-between">
                    <div>
                      <div className="font-semibold">{a.priorFileName} ({a.priorRevision})</div>
                      <div className="text-slate-500">{a.archiveReason} · Superseded by {a.supersededByRevision}</div>
                    </div>
                    <button
                      type="button"
                      onClick={async () => {
                        await apiFetch(`/api/v1/accounts/${accountId}/cad/${historyCad.id}/restore/${a.id}`, { method: 'POST' });
                        setHistoryCad(null);
                        await queryClient.invalidateQueries({ queryKey: ['cad-library', accountId] });
                      }}
                      className="px-2.5 py-1 rounded bg-slate-900 text-white"
                    >
                      Restore
                    </button>
                  </div>
                ))}
              {archives.filter((a) => a.cadFileId === historyCad.id).length === 0 && (
                <p className="text-slate-500">No archived revisions for this CAD file.</p>
              )}
            </div>
            <div className="flex justify-end">
              <button type="button" onClick={() => setHistoryCad(null)} className="px-3 py-1.5 text-xs border rounded">Close</button>
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
};
