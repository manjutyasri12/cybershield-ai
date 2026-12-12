from sqlalchemy.orm import Session
from datetime import datetime, timedelta
from app.models import FogNodeModel
from app.schemas import NodeRegisterRequest

def register_node(db: Session, request: NodeRegisterRequest) -> FogNodeModel:
    node = db.query(FogNodeModel).filter(FogNodeModel.node_id == request.node_id).first()
    if not node:
        node = FogNodeModel(
            node_id=request.node_id,
            name=request.name,
            ip_address=request.ip_address,
            status="ONLINE",
            last_heartbeat=datetime.utcnow()
        )
        db.add(node)
    else:
        node.name = request.name
        node.ip_address = request.ip_address
        node.status = "ONLINE"
        node.last_heartbeat = datetime.utcnow()
    db.commit()
    db.refresh(node)
    return node

def update_heartbeat(db: Session, node_id: str) -> bool:
    node = db.query(FogNodeModel).filter(FogNodeModel.node_id == node_id).first()
    if node:
        node.last_heartbeat = datetime.utcnow()
        node.status = "ONLINE"
        db.commit()
        return True
    return False

def get_all_nodes(db: Session):
    cutoff = datetime.utcnow() - timedelta(minutes=2)
    nodes = db.query(FogNodeModel).all()
    for n in nodes:
        if n.last_heartbeat < cutoff:
            n.status = "OFFLINE"
    db.commit()
    return nodes
