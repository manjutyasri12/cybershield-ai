from sqlalchemy import Column, Integer, String, Float, Boolean, DateTime, Text
from datetime import datetime
from app.database import Base

class FogNodeModel(Base):
    __tablename__ = "fog_nodes"

    id = Column(Integer, primary_key=True, index=True)
    node_id = Column(String, unique=True, index=True, nullable=False)
    name = Column(String, nullable=False)
    ip_address = Column(String, nullable=True)
    status = Column(String, default="ONLINE")
    last_heartbeat = Column(DateTime, default=datetime.utcnow)
    alert_count = Column(Integer, default=0)
    registered_at = Column(DateTime, default=datetime.utcnow)

class AlertModel(Base):
    __tablename__ = "security_alerts"

    id = Column(Integer, primary_key=True, index=True)
    alert_id = Column(String, unique=True, index=True, nullable=False)
    node_id = Column(String, index=True, nullable=False)
    indicator_hash = Column(String, index=True, nullable=False)
    category = Column(String, nullable=False)
    severity = Column(String, default="MEDIUM")
    details = Column(Text, nullable=True)
    risk_score = Column(Float, default=0.5)
    timestamp = Column(DateTime, default=datetime.utcnow)

class CorrelatedThreatModel(Base):
    __tablename__ = "correlated_threats"

    id = Column(Integer, primary_key=True, index=True)
    correlation_id = Column(String, unique=True, index=True, nullable=False)
    indicator_hash = Column(String, index=True, nullable=False)
    category = Column(String, nullable=False)
    severity = Column(String, default="HIGH")
    node_count = Column(Integer, default=1)
    reporting_nodes_json = Column(Text, nullable=False)
    first_seen = Column(DateTime, default=datetime.utcnow)
    last_seen = Column(DateTime, default=datetime.utcnow)
    confidence_score = Column(Float, default=0.5)
    status = Column(String, default="CORRELATED")

class RecommendationModel(Base):
    __tablename__ = "security_recommendations"

    id = Column(Integer, primary_key=True, index=True)
    recommendation_id = Column(String, unique=True, index=True, nullable=False)
    threat_id = Column(String, index=True, nullable=False)
    priority = Column(String, default="HIGH")
    description = Column(Text, nullable=False)
    reason = Column(Text, nullable=False)
    created_at = Column(DateTime, default=datetime.utcnow)
    target_nodes = Column(String, default="ALL")
    status = Column(String, default="ACTIVE")
