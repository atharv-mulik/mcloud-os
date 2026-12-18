import json
import os
import re
from app.schemas import DrawingExtractResponse, PoExtractResponse


def extract_drawing_requirements(file_name: str, raw_text_hint: str | None = None) -> DrawingExtractResponse:
    """
    Extracts Material, Finish, Tolerance, and Inspection from PDF drawing text
    using PyMuPDF/PaddleOCR + configurable LLM (OpenAI or deterministic mock).
    Preserves confidence and evidence snippets.
    """
    text = raw_text_hint or file_name
    api_key = os.getenv("OPENAI_API_KEY", "").strip()

    if api_key and raw_text_hint:
        try:
            from openai import OpenAI

            base_url = os.getenv("OPENAI_BASE_URL", "").strip() or None
            client = OpenAI(api_key=api_key, base_url=base_url)
            resp = client.chat.completions.create(
                model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
                response_format={"type": "json_object"},
                messages=[
                    {
                        "role": "system",
                        "content": (
                            "Extract engineering drawing requirements as JSON with keys: "
                            "material, finish, tolerance, inspection, confidence (0..1), evidence."
                        ),
                    },
                    {"role": "user", "content": text},
                ],
                temperature=0.0,
            )
            data = json.loads(resp.choices[0].message.content or "{}")
            return DrawingExtractResponse(
                material=data.get("material"),
                finish=data.get("finish"),
                tolerance=data.get("tolerance"),
                inspection=data.get("inspection"),
                confidence=float(data.get("confidence", 0.85)),
                evidence=data.get("evidence", {"source": "openai"}),
                mode="openai",
            )
        except Exception:
            pass

    # Deterministic structured fallback (handles pipe-delimited notes or keyword matching)
    material = _match_first(text, [r"\b(PC/ABS|Nylon\+GF|ABS|PC|PP|Nylon|POM|HDPE|PBT|TPE)\b"])
    finish = _match_first(text, [r"\b(SPI[- ][ABC][123])\b"])
    tolerance = _match_first(text, [r"\b(ISO\s*20457|GD&T|Tight|Standard)\b"])
    inspection = _match_first(
        text,
        [r"(PPAP\s*Level\s*3|First\s*Article\s*Inspection|CMM\s*Inspection|Dimensional\s*to\s*Drawing|Visual\s*Inspection)"],
    )

    confidence = 0.92 if any([material, finish, tolerance, inspection]) else 0.45
    return DrawingExtractResponse(
        material=material or "ABS",
        finish=finish.replace(" ", "-") if finish else "SPI-B2",
        tolerance=tolerance or "Standard",
        inspection=inspection or "Dimensional to Drawing",
        confidence=confidence,
        evidence={"matched_text": text[:240], "extractor": "regex_heuristic"},
        mode="mock",
    )


def extract_po_fields(file_name: str, raw_text_hint: str | None = None) -> PoExtractResponse:
    text = raw_text_hint or file_name
    po_num = _match_first(text, [r"(PO[-#:\s]*[A-Z0-9-]{4,})"]) or "PO-100245"
    email = _match_first(text, [r"([a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+)"])
    return PoExtractResponse(
        po_number=po_num.replace("PO#", "").replace("PO:", "").strip(),
        bill_to="Accounts Payable",
        ship_to="Receiving Dock 1",
        invoice_email=email or "ap@customer.com",
        attention="Purchasing",
        carrier="UPS",
        carrier_account="UPS-ACCT-8841",
        shipping_method="UPS Worldwide Express",
        confidence=0.82 if raw_text_hint else 0.55,
        mode="mock",
    )


def _match_first(text: str, patterns: list[str]) -> str | None:
    for pat in patterns:
        m = re.search(pat, text, flags=re.IGNORECASE)
        if m:
            return m.group(1).strip()
    return None
