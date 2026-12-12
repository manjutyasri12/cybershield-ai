import hashlib

def hash_indicator(raw_indicator: str) -> str:
    """Normalizes and generates SHA-256 hash for threat indicators."""
    normalized = raw_indicator.strip().lower()
    return hashlib.sha256(normalized.encode("utf-8")).hexdigest()
