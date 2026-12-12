from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from typing import List
from app.database import get_db
from app.schemas import NodeRegisterRequest, NodeStatusResponse
from app import node_manager

router = APIRouter(prefix="/api/v1/nodes", tags=["Node Management"])

@router.post("/register", response_model=NodeStatusResponse)
def register_fog_node(request: NodeRegisterRequest, db: Session = Depends(get_db)):
    return node_manager.register_node(db, request)

@router.post("/{node_id}/heartbeat")
def node_heartbeat(node_id: str, db: Session = Depends(get_db)):
    success = node_manager.update_heartbeat(db, node_id)
    if not success:
        raise HTTPException(status_code=404, detail="Fog Node not found")
    return {"status": "SUCCESS", "node_id": node_id, "message": "Heartbeat updated"}

@router.get("", response_model=List[NodeStatusResponse])
def list_fog_nodes(db: Session = Depends(get_db)):
    return node_manager.get_all_nodes(db)
