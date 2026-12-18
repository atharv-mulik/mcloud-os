import os
from fastapi import FastAPI, Header, HTTPException
from app.schemas import (
    CadAnalyzeRequest,
    CadAnalyzeResponse,
    DrawingExtractRequest,
    DrawingExtractResponse,
    PoExtractRequest,
    PoExtractResponse,
)
from app.cad_processor import analyze_cad_geometry
from app.drawing_extractor import extract_drawing_requirements, extract_po_fields

app = FastAPI(title="MCLOUD AI & CAD Processing Service", version="0.1.0")

SHARED_SECRET = os.getenv("AI_SERVICE_SHARED_SECRET", "dev-ai-shared-secret")


def _verify_secret(x_ai_secret: str | None) -> None:
    if SHARED_SECRET and x_ai_secret != SHARED_SECRET:
        raise HTTPException(status_code=401, detail="Invalid AI service secret")


@app.get("/health")
def health():
    return {"status": "ok", "service": "mcloud-ai-service"}


@app.post("/api/ai/cad/analyze", response_model=CadAnalyzeResponse)
def analyze_cad(req: CadAnalyzeRequest, x_ai_secret: str | None = Header(default=None)):
    _verify_secret(x_ai_secret)
    return analyze_cad_geometry(req.file_name, req.s3_key, req.local_path)


@app.post("/api/ai/drawing/extract", response_model=DrawingExtractResponse)
def extract_drawing(req: DrawingExtractRequest, x_ai_secret: str | None = Header(default=None)):
    _verify_secret(x_ai_secret)
    return extract_drawing_requirements(req.file_name, req.raw_text_hint)


@app.post("/api/ai/po/extract", response_model=PoExtractResponse)
def extract_po(req: PoExtractRequest, x_ai_secret: str | None = Header(default=None)):
    _verify_secret(x_ai_secret)
    return extract_po_fields(req.file_name, req.raw_text_hint)
