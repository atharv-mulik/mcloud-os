from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)
HEADERS = {"X-AI-Secret": "dev-ai-shared-secret"}


def test_health():
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json()["status"] == "ok"


def test_cad_analyze_fallback():
    res = client.post(
        "/api/ai/cad/analyze",
        headers=HEADERS,
        json={"file_name": "ACM-44102_Housing_RevB.step", "s3_key": "accounts/1/ACM-44102.step"},
    )
    assert res.status_code == 200
    body = res.json()
    assert "mm" in body["dims_mm"]
    assert "in" in body["dims_in"]


def test_drawing_extract_schema_and_evidence():
    res = client.post(
        "/api/ai/drawing/extract",
        headers=HEADERS,
        json={
            "file_name": "ACM-44102_Housing.pdf",
            "s3_key": "accounts/1/ACM-44102.pdf",
            "raw_text_hint": "Material: PC/ABS | Finish: SPI-A2 | Tolerance: Tight | Inspection: FAI",
        },
    )
    assert res.status_code == 200
    body = res.json()
    assert body["material"] == "PC/ABS"
    assert body["finish"] == "SPI-A2"
    assert body["tolerance"] == "Tight"
    assert body["confidence"] >= 0.8
    assert "matched_text" in body["evidence"]
