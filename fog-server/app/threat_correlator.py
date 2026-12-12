import json
import uuid
from sqlalchemy.orm import Session
from datetime import datetime
from app.models import AlertModel, CorrelatedThreatModel
from app.config import settings

def correlate_threats(db: Session, indicator_hash: str) -> CorrelatedThreatModel:
    alerts = db.query(AlertModel).filter(AlertModel.indicator_hash == indicator_hash).all()
    if not alerts:
        return None

    distinct_nodes = list(set([a.node_id for a in alerts]))
    node_count = len(distinct_nodes)

    category = alerts[0].category
    max_risk = max([a.risk_score for a in alerts])
    severity = "CRITICAL" if max_risk >= 0.8 else "HIGH"

    if node_count >= 3:
        status = "VERIFIED"
        confidence = 0.95
    elif node_count >= settings.CORRELATION_THRESHOLD_NODES:
        status = "CORRELATED"
        confidence = 0.75
    else:
        status = "OBSERVED"
        confidence = 0.45

    correlated = db.query(CorrelatedThreatModel).filter(CorrelatedThreatModel.indicator_hash == indicator_hash).first()
    if not correlated:
        correlation_id = f"corr-{uuid.uuid4().hex[:8]}"
        correlated = CorrelatedThreatModel(
            correlation_id=correlation_id,
            indicator_hash=indicator_hash,
            category=category,
            severity=severity,
            node_count=node_count,
            reporting_nodes_json=json.dumps(distinct_nodes),
            first_seen=datetime.utcnow(),
            last_seen=datetime.utcnow(),
            confidence_score=confidence,
            status=status
        )
        db.add(correlated)
    else:
        correlated.node_count = node_count
        correlated.reporting_nodes_json = json.dumps(distinct_nodes)
        correlated.last_seen = datetime.utcnow()
        correlated.confidence_score = confidence
        correlated.status = status

    db.commit()
    db.refresh(correlated)
    return correlated
