from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from typing import List
import json
from app.database import get_db
from app.schemas import CorrelatedThreatResponse
from app.models import CorrelatedThreatModel

router = APIRouter(tags=["Threat Intelligence & Correlation"])

@router.get("/api/v1/threats/correlated", response_model=List[CorrelatedThreatResponse])
def get_correlated_threats(db: Session = Depends(get_db)):
    threats = db.query(CorrelatedThreatModel).order_by(CorrelatedThreatModel.last_seen.desc()).all()
    results = []
    for t in threats:
        node_list = json.loads(t.reporting_nodes_json) if t.reporting_nodes_json else []
        results.append(CorrelatedThreatResponse(
            correlation_id=t.correlation_id,
            indicator_hash=t.indicator_hash,
            category=t.category,
            severity=t.severity,
            node_count=t.node_count,
            reporting_nodes=node_list,
            first_seen=t.first_seen,
            last_seen=t.last_seen,
            confidence_score=t.confidence_score,
            status=t.status
        ))
    return results

@router.get("/api/v1/intelligence", response_model=List[CorrelatedThreatResponse])
def get_shared_threat_intelligence(db: Session = Depends(get_db)):
    # Returns verified or correlated threat intelligence shared with all Fog nodes & Edge clients
    return get_correlated_threats(db)
