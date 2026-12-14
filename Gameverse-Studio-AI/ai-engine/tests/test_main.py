from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_and_models():
    health = client.get("/health")
    assert health.status_code == 200
    assert health.json()["status"] == "ok"
    models = client.get("/models").json()
    assert models["models"]
    assert models["model_name"]


def test_summarize_returns_extractive_summary():
    text = ("The build passed smoke tests on PC. Two critical crashes remain on console. "
            "Telemetry is synthetic and must not be treated as live evidence. "
            "The team will freeze scope on Friday.")
    response = client.post("/summarize", json={"text": text})
    assert response.status_code == 200
    body = response.json()
    assert body["summary"]
    assert body["confidence"] > 0
    assert body["suggestions"]


def test_asset_classification_and_search():
    classified = client.post("/classify/asset", json={
        "name": "Ranger Glide Animation",
        "description": "Mocap clip for traversal",
        "mime_type": "application/octet-stream",
        "tags": "animation traversal",
    })
    assert classified.status_code == 200
    assert classified.json()["asset_type"] == "ANIMATION"

    searched = client.post("/search/assets", json={
        "query": "glide traversal animation",
        "documents": [
            {"id": 1, "name": "Glide Animation", "type": "ANIMATION", "tags": "traversal"},
            {"id": 2, "name": "Rock Texture", "type": "TEXTURE", "tags": "environment"},
        ],
    })
    assert searched.status_code == 200
    matches = searched.json()["matches"]
    assert matches and matches[0]["id"] == 1


def test_bug_and_crash_analysis():
    bug = client.post("/classify/bug", json={
        "title": "Crash when opening the inventory on PS5 build 1.4.2",
        "description": "Access violation in the save system. Expected menu, actual crash.",
    }).json()
    assert bug["category"] == "CRASH"
    assert bug["severity"] == "CRITICAL"

    crash = client.post("/analyze/crash", json={
        "stack_trace": "Access violation\n at SaveSystem.Write(Slot slot)\n at Inventory.Close()",
        "platform": "PS5",
    }).json()
    assert crash["severity"] == "CRITICAL"
    assert crash["frame_count"] == 2


def test_narrative_check_flags_cliche():
    result = client.post("/narrative/check", json={
        "text": "It was a dark and stormy night. The chosen one was certain that the ancient evil was near.",
        "lore_context": "Aetherion crown shattered into seven shards",
    }).json()
    types = {issue["type"] for issue in result["issues"]}
    assert "cliche" in types


def test_release_risk_requires_executions():
    result = client.post("/release/risk", json={
        "executions": 0, "open_bugs": 0, "critical_bugs": 0, "telemetry_synthetic": True,
    }).json()
    assert result["risk_level"] == "INSUFFICIENT_DATA"
    assert any("test executions" in factor.lower() for factor in result["factors"])


def test_assistant_cites_context():
    result = client.post("/assistant", json={
        "message": "What is the status of the netcode crash?",
        "project_name": "Aetherion",
        "context": [
            {"title": "Netcode crash triage", "type": "bug", "text": "netcode crash on reconnect"},
            {"title": "Art brief", "type": "document", "text": "texture palette"},
        ],
    }).json()
    assert result["citations"]
    assert "netcode" in result["citations"][0]["title"].lower()
