from pydantic import BaseModel, Field
from typing import List, Optional
from datetime import datetime

class NodeRegisterRequest(BaseModel):
    node_id: str = Field(..., example="node-laptop-01")
    name: str = Field(..., example="Laptop Fog Node 1")
    ip_address: Optional[str] = Field("127.0.0.1", example="192.168.1.10")

class NodeStatusResponse(BaseModel):
    node_id: str
    name: str
    status: str
    last_heartbeat: datetime
    alert_count: int
    registered_at: datetime

    class Config:
        from_attributes = True

class AlertCreateRequest(BaseModel):
    node_id: str = Field(..., example="node-laptop-01")
    indicator_raw: str = Field(..., example="http://suspicious-bank-login.top/verify")
    category: str = Field(..., example="PHISHING")
    severity: str = Field("HIGH", example="HIGH")
    risk_score: float = Field(0.95, example=0.95)
    details: Optional[str] = Field(None, example="Phishing TLD and keyword detected")

class AlertResponse(BaseModel):
    alert_id: str
    node_id: str
    indicator_hash: str
    category: str
    severity: str
    risk_score: float
    details: Optional[str]
    timestamp: datetime

    class Config:
        from_attributes = True

class CorrelatedThreatResponse(BaseModel):
    correlation_id: str
    indicator_hash: str
    category: str
    severity: str
    node_count: int
    reporting_nodes: List[str]
    first_seen: datetime
    last_seen: datetime
    confidence_score: float
    status: str

    class Config:
        from_attributes = True

class RecommendationResponse(BaseModel):
    recommendation_id: str
    threat_id: str
    priority: str
    description: str
    reason: str
    created_at: datetime
    target_nodes: str
    status: str

    class Config:
        from_attributes = True

class FogOverviewResponse(BaseModel):
    status: str
    total_nodes: int
    online_nodes: int
    total_alerts: int
    correlated_threats: int
    verified_threats: int
    active_recommendations: int
