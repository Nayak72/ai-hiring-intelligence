"""
FastAPI Application — main entry point.
Sets up CORS, lifespan events (embedding model loading), and router includes.
"""

from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from slowapi import Limiter
from slowapi.util import get_remote_address
from slowapi.middleware import SlowAPIMiddleware

from config import settings

from auth.router import router as auth_router
from jobs.router import router as jobs_router
from resumes.router import router as resumes_router
from applications.router import router as applications_router
from screening.router import router as screening_router
from analytics.router import router as analytics_router
# ─────────────────────────────────────────────────────────────
# Embedding model global reference (loaded at startup)
# ─────────────────────────────────────────────────────────────
embedding_model = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Load the sentence-transformer model once at startup."""
    global embedding_model
    from sentence_transformers import SentenceTransformer
    print(f"Loading embedding model: {settings.embedding_model}...")
    embedding_model = SentenceTransformer(settings.embedding_model)
    print("Embedding model loaded successfully.")
    yield
    print("Shutting down...")


# ─────────────────────────────────────────────────────────────
# Application instance
# ─────────────────────────────────────────────────────────────
app = FastAPI(
    title="AI-Powered Hiring Intelligence Platform",
    description="Automates resume screening and candidate ranking for software engineering roles.",
    version="1.0.0",
    lifespan=lifespan,
)

# ─────────────────────────────────────────────────────────────
# Rate limiter
# ─────────────────────────────────────────────────────────────
limiter = Limiter(key_func=get_remote_address)
app.state.limiter = limiter
app.add_middleware(SlowAPIMiddleware)

# ─────────────────────────────────────────────────────────────
# CORS
# ─────────────────────────────────────────────────────────────
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# ─────────────────────────────────────────────────────────────
# Router includes
# ─────────────────────────────────────────────────────────────

app.include_router(auth_router, prefix="/auth", tags=["Auth"])
app.include_router(jobs_router, prefix="/jobs", tags=["Jobs"])
app.include_router(resumes_router, prefix="/resumes", tags=["Resumes"])
app.include_router(applications_router, tags=["Applications"])
app.include_router(screening_router, tags=["Screening"])
app.include_router(analytics_router, prefix="/analytics", tags=["Analytics"])


@app.get("/", tags=["Root"])
async def root():
    return {"message": "AI-Powered Hiring Intelligence Platform API", "version": "1.0.0"}
