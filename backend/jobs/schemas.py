"""
Jobs schemas — Pydantic models for job CRUD requests and responses.
"""

from pydantic import BaseModel, Field
from typing import List


class CreateJobRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=500)
    description: str = Field(..., min_length=1)
    required_skills: List[str] = Field(..., min_length=1)
    min_experience: int = Field(..., ge=0)
    required_degree: str = Field(..., min_length=1)
    w_skill: float = Field(default=0.5, ge=0.0, le=1.0)
    w_experience: float = Field(default=0.3, ge=0.0, le=1.0)
    w_education: float = Field(default=0.2, ge=0.0, le=1.0)


class JobResponse(BaseModel):
    id: str
    recruiter_id: str
    title: str
    description: str
    required_skills: List[str]
    min_experience: int
    required_degree: str
    created_at: str


class JobFullResponse(JobResponse):
    """Full job response including weights — only for job owner."""
    w_skill: float
    w_experience: float
    w_education: float
