import uuid
from sqlalchemy.orm import Session
from datetime import datetime
from app.models import RecommendationModel, CorrelatedThreatModel

def generate_recommendation_for_threat(db: Session, threat: CorrelatedThreatModel) -> RecommendationModel:
    existing = db.query(RecommendationModel).filter(RecommendationModel.threat_id == threat.correlation_id).first()
    if existing:
        return existing

    rec_id = f"rec-{uuid.uuid4().hex[:8]}"
    priority = "CRITICAL" if threat.status == "VERIFIED" else "HIGH"

    desc = f"Collaborative Threat Advisory: {threat.category} pattern reported by {threat.node_count} independent Fog Node(s)."
    reason = f"Correlated indicator hash [{threat.indicator_hash[:12]}...] reached confidence level {threat.confidence_score*100:.0f}% across distributed nodes."

    rec = RecommendationModel(
        recommendation_id=rec_id,
        threat_id=threat.correlation_id,
        priority=priority,
        description=desc,
        reason=reason,
        created_at=datetime.utcnow(),
        target_nodes="ALL",
        status="ACTIVE"
    )
    db.add(rec)
    db.commit()
    db.refresh(rec)
    return rec
