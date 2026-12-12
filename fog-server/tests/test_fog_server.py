import sys
import os
import pytest
from fastapi.testclient import TestClient

# Add app to path
sys.path.append(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from app.main import app

client = TestClient(app)

def test_health_check():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ONLINE"

def test_multi_node_registration_and_threat_correlation():
    # 1. Register 3 Independent Fog Nodes
    node1 = client.post("/api/v1/nodes/register", json={"node_id": "node-laptop-01", "name": "Laptop Fog Node 1"})
    node2 = client.post("/api/v1/nodes/register", json={"node_id": "node-laptop-02", "name": "Laptop Fog Node 2"})
    node3 = client.post("/api/v1/nodes/register", json={"node_id": "node-laptop-03", "name": "Laptop Fog Node 3"})

    assert node1.status_code == 200
    assert node2.status_code == 200
    assert node3.status_code == 200

    # 2. Node 1 reports suspicious phishing URL
    alert1 = client.post("/api/v1/alerts", json={
        "node_id": "node-laptop-01",
        "indicator_raw": "http://suspicious-phish-portal.top/login",
        "category": "PHISHING",
        "severity": "HIGH",
        "risk_score": 0.92,
        "details": "Phishing URL pattern detected on Node 1"
    })
    assert alert1.status_code == 200

    # 3. Node 2 reports SAME suspicious URL
    alert2 = client.post("/api/v1/alerts", json={
        "node_id": "node-laptop-02",
        "indicator_raw": "http://suspicious-phish-portal.top/login",
        "category": "PHISHING",
        "severity": "HIGH",
        "risk_score": 0.95,
        "details": "Phishing URL pattern detected on Node 2"
    })
    assert alert2.status_code == 200

    # 4. Verify Correlated Threat escalation
    corr = client.get("/api/v1/threats/correlated")
    assert corr.status_code == 200
    correlated_list = corr.json()
    assert len(correlated_list) >= 1

    # 5. Node 3 reports SAME URL -> Escalates to VERIFIED (3 nodes)
    alert3 = client.post("/api/v1/alerts", json={
        "node_id": "node-laptop-03",
        "indicator_raw": "http://suspicious-phish-portal.top/login",
        "category": "PHISHING",
        "severity": "CRITICAL",
        "risk_score": 0.98,
        "details": "Phishing URL pattern detected on Node 3"
    })
    assert alert3.status_code == 200

    # 6. Verify Collaborative Recommendations generated
    recs = client.get("/api/v1/recommendations")
    assert recs.status_code == 200
    assert len(recs.json()) >= 1
