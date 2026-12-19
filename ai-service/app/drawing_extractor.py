import json
import os
import re
import httpx
from app.schemas import DrawingExtractResponse, PoExtractResponse


def _call_gemini_json(prompt_system: str, prompt_user: str) -> dict | None:
    """
    Calls Google Gemini API (generateContent) with structured JSON output.
    Returns parsed dict on success, or None if GEMINI_API_KEY is unset or call fails.
    """
    gemini_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not gemini_key:
        return None

    model = os.getenv("GEMINI_MODEL", "gemini-2.5-flash").strip() or "gemini-2.5-flash"
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"

    payload = {
        "systemInstruction": {"parts": [{"text": prompt_system}]},
        "contents": [{"role": "user", "parts": [{"text": prompt_user}]}],
        "generationConfig": {
            "temperature": 0.0,
            "responseMimeType": "application/json",
        },
    }

    try:
        with httpx.Client(timeout=20.0) as client:
            resp = client.post(
                url,
                headers={"Content-Type": "application/json", "x-goog-api-key": gemini_key},
                json=payload,
            )
            resp.raise_for_status()
            data = resp.json()
            text = data["candidates"][0]["content"]["parts"][0]["text"]
            return json.loads(text)
    except Exception:
        return None


def _call_openai_json(prompt_system: str, prompt_user: str) -> dict | None:
    api_key = os.getenv("OPENAI_API_KEY", "").strip()
    if not api_key:
        return None
    try:
        from openai import OpenAI

        base_url = os.getenv("OPENAI_BASE_URL", "").strip() or None
        client = OpenAI(api_key=api_key, base_url=base_url)
        resp = client.chat.completions.create(
            model=os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
            response_format={"type": "json_object"},
            messages=[
                {"role": "system", "content": prompt_system},
                {"role": "user", "content": prompt_user},
            ],
            temperature=0.0,
        )
        return json.loads(resp.choices[0].message.content or "{}")
    except Exception:
        return None


def extract_drawing_requirements(file_name: str, raw_text_hint: str | None = None) -> DrawingExtractResponse:
    """
    Extracts Material, Finish, Tolerance, and Inspection from PDF drawing text
    using Google Gemini API (primary), OpenAI API (optional fallback), or deterministic mock.
    Preserves confidence and evidence snippets.
    """
    text = raw_text_hint or file_name
    system_prompt = (
        "You are an engineering drawing extractor. Extract requirements strictly as JSON with keys: "
        "material (string or null), finish (string or null), tolerance (string or null), "
        "inspection (string or null), confidence (number 0..1), evidence (object with matched_text)."
    )

    if raw_text_hint:
        gemini_data = _call_gemini_json(system_prompt, text)
        if gemini_data:
            return DrawingExtractResponse(
                material=gemini_data.get("material"),
                finish=gemini_data.get("finish"),
                tolerance=gemini_data.get("tolerance"),
                inspection=gemini_data.get("inspection"),
                confidence=float(gemini_data.get("confidence", 0.9)),
                evidence=gemini_data.get("evidence", {"source": "gemini"}),
                mode="gemini",
            )

        openai_data = _call_openai_json(system_prompt, text)
        if openai_data:
            return DrawingExtractResponse(
                material=openai_data.get("material"),
                finish=openai_data.get("finish"),
                tolerance=openai_data.get("tolerance"),
                inspection=openai_data.get("inspection"),
                confidence=float(openai_data.get("confidence", 0.85)),
                evidence=openai_data.get("evidence", {"source": "openai"}),
                mode="openai",
            )

    # Deterministic structured fallback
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
    system_prompt = (
        "Extract Purchase Order fields strictly as JSON with keys: "
        "po_number, bill_to, ship_to, invoice_email, attention, carrier, carrier_account, shipping_method, confidence (0..1)."
    )

    if raw_text_hint:
        gemini_data = _call_gemini_json(system_prompt, text)
        if gemini_data:
            return PoExtractResponse(
                po_number=gemini_data.get("po_number"),
                bill_to=gemini_data.get("bill_to"),
                ship_to=gemini_data.get("ship_to"),
                invoice_email=gemini_data.get("invoice_email"),
                attention=gemini_data.get("attention"),
                carrier=gemini_data.get("carrier"),
                carrier_account=gemini_data.get("carrier_account"),
                shipping_method=gemini_data.get("shipping_method"),
                confidence=float(gemini_data.get("confidence", 0.9)),
                mode="gemini",
            )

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
