import uuid
from sqlalchemy.orm import Session
from datetime import datetime
from app.models import AlertModel, FogNodeModel
from app.schemas import AlertCreateRequest
from app.security import hash_indicator

def process_and_store_alert(db: Session, request: AlertCreateRequest) -> AlertModel:
    indicator_hash = hash_indicator(request.indicator_raw)
    alert_id = f"alert-{uuid.uuid4().hex[:8]}"

    alert = AlertModel(
        alert_id=alert_id,
        node_id=request.node_id,
        indicator_hash=indicator_hash,
        category=request.category,
        severity=request.severity,
        risk_score=request.risk_score,
        details=request.details,
        timestamp=datetime.utcnow()
    )
    db.add(alert)

    node = db.query(FogNodeModel).filter(FogNodeModel.node_id == request.node_id).first()
    if node:
        node.alert_count += 1
        node.last_heartbeat = datetime.utcnow()

    db.commit()
    db.refresh(alert)
    return alert
