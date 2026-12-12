import os

class Settings:
    PROJECT_NAME: str = "CyberShield AI Central Fog Coordinator"
    VERSION: str = "1.0.0"
    API_V1_STR: str = "/api/v1"

    # SQLite Database Path
    DATABASE_URL: str = os.getenv("DATABASE_URL", "sqlite:///./fog_coordinator.db")

    # Correlation Threshold (Minimum independent reporting nodes to escalate)
    CORRELATION_THRESHOLD_NODES: int = 2
    MIN_CONFIDENCE_THRESHOLD: float = 0.65

settings = Settings()
