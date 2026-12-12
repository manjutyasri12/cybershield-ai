from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from typing import List
from app.database import get_db
from app.schemas import AlertCreateRequest, AlertResponse
from app import alert_processor, threat_correlator, recommendation_engine
from app.models import AlertModel

router = APIRouter(prefix="/api/v1/alerts", tags=["Alert Processing & Ingestion"])

@router.post("", response_model=AlertResponse)
def create_security_alert(request: AlertCreateRequest, db: Session = Depends(get_db)):
    # 1. Store Alert
    alert = alert_processor.process_and_store_alert(db, request)

    # 2. Correlate across multi-node reports
    correlated = threat_correlator.correlate_threats(db, alert.indicator_hash)

    # 3. Generate Collaborative Recommendation if threshold met
    if correlated and correlated.node_count >= 2:
        recommendation_engine.generate_recommendation_for_threat(db, correlated)

    return alert

@router.get("", response_model=List[AlertResponse])
def list_security_alerts(limit: int = 50, db: Session = Depends(get_db)):
    return db.query(AlertModel).order_by(AlertModel.timestamp.desc()).limit(limit).all()
