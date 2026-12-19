from typing import Optional
from pydantic import BaseModel, Field


class CadAnalyzeRequest(BaseModel):
    file_name: str
    s3_key: str
    local_path: Optional[str] = None


class CadAnalyzeResponse(BaseModel):
    dims_mm: str
    dims_in: str
    volume_cm3: Optional[float] = None
    surface_area_cm2: Optional[float] = None
    processor_mode: str = Field(description="opencascade | fallback")
    thumbnail_s3_key: Optional[str] = None


class DrawingExtractRequest(BaseModel):
    file_name: str
    s3_key: str
    raw_text_hint: Optional[str] = None


class DrawingExtractResponse(BaseModel):
    material: Optional[str] = None
    finish: Optional[str] = None
    tolerance: Optional[str] = None
    inspection: Optional[str] = None
    confidence: float = Field(ge=0.0, le=1.0)
    evidence: dict = Field(default_factory=dict)
    mode: str = Field(description="gemini | openai | mock")


class PoExtractRequest(BaseModel):
    file_name: str
    s3_key: str
    raw_text_hint: Optional[str] = None


class PoExtractResponse(BaseModel):
    po_number: Optional[str] = None
    bill_to: Optional[str] = None
    ship_to: Optional[str] = None
    invoice_email: Optional[str] = None
    attention: Optional[str] = None
    carrier: Optional[str] = None
    carrier_account: Optional[str] = None
    shipping_method: Optional[str] = None
    confidence: float = Field(ge=0.0, le=1.0)
    mode: str
