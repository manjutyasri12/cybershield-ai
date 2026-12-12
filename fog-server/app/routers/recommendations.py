from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from typing import List
from app.database import get_db
from app.schemas import RecommendationResponse
from app.models import RecommendationModel

router = APIRouter(prefix="/api/v1/recommendations", tags=["Collaborative Security Recommendations"])

@router.get("", response_model=List[RecommendationResponse])
def get_security_recommendations(db: Session = Depends(get_db)):
    return db.query(RecommendationModel).order_by(RecommendationModel.created_at.desc()).all()
