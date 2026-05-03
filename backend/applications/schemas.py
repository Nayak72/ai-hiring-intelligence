"""
Applications schemas — Pydantic models for job application requests and responses.
"""

from pydantic import BaseModel
from typing import Optional


class ApplicationResponse(BaseModel):
    id: str
    job_id: str
    resume_id: str
    status: str
    created_at: str


class ApplicationDetailResponse(BaseModel):
    id: str
    job_id: str
    resume_id: str
    status: str
    created_at: str
    screening_result: Optional[dict] = None


class ApplicationSummary(BaseModel):
    id: str
    job_id: str
    job_title: str
    status: str
    final_score: Optional[float] = None
    explanation_text: Optional[str] = None
    skill_gap_text: Optional[str] = None
    created_at: str
