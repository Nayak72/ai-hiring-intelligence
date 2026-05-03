"""
Embedding service — SentenceTransformer operations, cosine similarity, and caching.
"""

import numpy as np
from database import supabase


def get_model():
    """Get the loaded embedding model from the FastAPI app state."""
    from main import embedding_model
    if embedding_model is None:
        raise RuntimeError("Embedding model not loaded. Ensure the app has started properly.")
    return embedding_model


def embed(text: str) -> list[float]:
    """Generate an embedding vector for the given text."""
    model = get_model()
    vector = model.encode(text, convert_to_tensor=False)
    return vector.tolist()


def cosine_similarity(v1: list[float], v2: list[float]) -> float:
    """Compute cosine similarity between two vectors, clamped to [0.0, 1.0]."""
    a = np.array(v1, dtype=np.float64)
    b = np.array(v2, dtype=np.float64)

    dot_product = np.dot(a, b)
    norm_a = np.linalg.norm(a)
    norm_b = np.linalg.norm(b)

    if norm_a == 0 or norm_b == 0:
        return 0.0

    similarity = dot_product / (norm_a * norm_b)
    return float(max(0.0, min(1.0, similarity)))


def store_embedding(owner_type: str, owner_id: str, vector: list[float]) -> None:
    """Store an embedding vector in the embeddings table."""
    supabase.table("embeddings").insert({
        "owner_type": owner_type,
        "owner_id": owner_id,
        "vector": vector,
    }).execute()


def get_cached_embedding(owner_type: str, owner_id: str) -> list[float] | None:
    """Retrieve a cached embedding vector from the database. Returns None if not found."""
    result = (
        supabase.table("embeddings")
        .select("vector")
        .eq("owner_type", owner_type)
        .eq("owner_id", owner_id)
        .limit(1)
        .execute()
    )
    if result.data:
        return result.data[0]["vector"]
    return None


def get_or_compute_embedding(owner_type: str, owner_id: str, text: str) -> list[float]:
    """Get a cached embedding or compute and store a new one."""
    cached = get_cached_embedding(owner_type, owner_id)
    if cached is not None:
        return cached

    vector = embed(text)
    store_embedding(owner_type, owner_id, vector)
    return vector
