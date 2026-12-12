from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from app.database import get_db
from app.models import FogNodeModel, AlertModel, CorrelatedThreatModel, RecommendationModel
from app.schemas import FogOverviewResponse

router = APIRouter(tags=["Health & Overview"])

@router.get("/health")
def get_health():
    return {
        "status": "ONLINE",
        "service": "CyberShield AI Central Fog Coordinator",
        "layer": "Fog Computing Node Manager"
    }

@router.get("/api/v1/overview", response_model=FogOverviewResponse)
def get_fog_overview(db: Session = Depends(get_db)):
    total_nodes = db.query(FogNodeModel).count()
    online_nodes = db.query(FogNodeModel).filter(FogNodeModel.status == "ONLINE").count()
    total_alerts = db.query(AlertModel).count()
    correlated_threats = db.query(CorrelatedThreatModel).count()
    verified_threats = db.query(CorrelatedThreatModel).filter(CorrelatedThreatModel.status == "VERIFIED").count()
    active_recommendations = db.query(RecommendationModel).filter(RecommendationModel.status == "ACTIVE").count()

    return FogOverviewResponse(
        status="ONLINE",
        total_nodes=total_nodes,
        online_nodes=online_nodes,
        total_alerts=total_alerts,
        correlated_threats=correlated_threats,
        verified_threats=verified_threats,
        active_recommendations=active_recommendations
    )
